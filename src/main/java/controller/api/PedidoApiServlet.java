/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/JSP_Servlet/Servlet.java to edit this template
 */
package controller.api;

import Dao.LaptopDAO;
import Dao.PedidoDAO;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import com.google.gson.JsonSyntaxException;
import entities.DetallePedido;
import entities.Laptop;
import entities.Pedido;
import interfaces.ILaptopDAO;
import interfaces.IPedidoDAO;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 *
 * @author torre
 */
@WebServlet(name = "PedidoApiServlet", urlPatterns = {"/api/pedidos", "/api/pedidos/*"})
public class PedidoApiServlet extends HttpServlet {

    private final IPedidoDAO pedidoDAO = new PedidoDAO();
    private final ILaptopDAO laptopDAO = new LaptopDAO();
    private final Gson gson = new GsonBuilder()
            .setDateFormat("yyyy-MM-dd'T'HH:mm:ss")
            .registerTypeAdapter(LocalDateTime.class,
                    (JsonSerializer<LocalDateTime>) (src, typeOfSrc, context) -> new JsonPrimitive(src.toString())).create();
    

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {

        req.setCharacterEncoding("UTF-8");
        res.setContentType("application/json;charset=UTF-8");

        Integer usuarioId = (Integer) req.getAttribute("usuarioId");
        Integer rolId = (Integer) req.getAttribute("rolId");

        if (usuarioId == null) {
            enviarJson(res, HttpServletResponse.SC_UNAUTHORIZED,
                    crearRespuestaError("Usuario no autenticado."));
            return;
        }

        String pathInfo = req.getPathInfo();

        try {
            //GET/api/pedidos -> historial de pedidos del cliente autenticado
            if (pathInfo == null || "/".equals(pathInfo)) {
                List<Pedido> pedidos = pedidoDAO.listarPorUsuario(usuarioId);

                JsonObject respuesta = new JsonObject();
                respuesta.addProperty("ok", true);
                respuesta.addProperty("total", pedidos.size());
                respuesta.add("data", gson.toJsonTree(pedidos));

                enviarJson(res, HttpServletResponse.SC_OK, respuesta);
                return;
            }

            //GET/api/pedidos/{id} -> detalle de un pedido específico
            obtenerPedidoPorId(pathInfo, usuarioId, rolId, res);

        } catch (Exception e) {
            enviarJson(res, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    crearRespuestaError("Error interno al consultar los pedidos."));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {

        req.setCharacterEncoding("UTF-8");
        res.setContentType("application/json;charset=UTF-8");

        Integer usuarioId = (Integer) req.getAttribute("usuarioId");
        if (usuarioId == null) {
            enviarJson(res, HttpServletResponse.SC_UNAUTHORIZED,
                    crearRespuestaError("Usuario no autenticado"));
            return;
        }

        String pathInfo = req.getPathInfo();
        if (pathInfo != null && !"/".equals(pathInfo)) {
            enviarJson(res, HttpServletResponse.SC_NOT_FOUND,
                    crearRespuestaError("Ruta no válida para crear pedidos"));
            return;
        }

        try {
            JsonObject body = leerCuerpoJson(req);
            procesarCreacionPedido(body, usuarioId, res);

        } catch (JsonSyntaxException | IllegalStateException e) {
            enviarJson(res, HttpServletResponse.SC_BAD_REQUEST,
                    crearRespuestaError("El formato JSON enviado no es valido"));
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().contains("Stock insuficiente")) {
                enviarJson(res, HttpServletResponse.SC_CONFLICT,
                        crearRespuestaError(e.getMessage()));
            } else {
                enviarJson(res, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                        crearRespuestaError("Error de base de datos al registrar el pedido"));
            }
        } catch (Exception e) {
            enviarJson(res, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    crearRespuestaError("Error interno al procesar el pedido"));
        }
    }
    
    private void obtenerPedidoPorId(String pathInfo, Integer usuarioId, Integer rolId, HttpServletResponse res)
            throws Exception {

        String idTexto = pathInfo.substring(1).trim();
        int pedidoId;

        try {
            pedidoId = Integer.parseInt(idTexto);
            if (pedidoId <= 0) {
                enviarJson(res, HttpServletResponse.SC_BAD_REQUEST,
                        crearRespuestaError("El ID del pedido debe ser mayor a 0"));
                return;
            }
        } catch (NumberFormatException e) {
            enviarJson(res, HttpServletResponse.SC_BAD_REQUEST,
                    crearRespuestaError("El ID del pedido no es válido"));
            return;
        }

        Pedido pedido = pedidoDAO.buscarPorIdConDetalles(pedidoId);
        if (pedido == null) {
            enviarJson(res, HttpServletResponse.SC_NOT_FOUND,
                    crearRespuestaError("No se encontro el pedido con ID " + pedidoId + "."));
            return;
        }

        boolean esDueno = pedido.getUsuarioId() == usuarioId;
        boolean esAdmin = rolId != null && rolId == 1;

        if (!esDueno && !esAdmin) {
            enviarJson(res, HttpServletResponse.SC_FORBIDDEN,
                    crearRespuestaError("No tienes permiso para consultar este pedido"));
            return;
        }

        JsonObject respuesta = new JsonObject();
        respuesta.addProperty("ok", true);
        respuesta.add("data", gson.toJsonTree(pedido));

        enviarJson(res, HttpServletResponse.SC_OK, respuesta);
    }

    private void procesarCreacionPedido(JsonObject body, int usuarioId, HttpServletResponse res)
            throws Exception {

        String direccionEnvio = obtenerTexto(body, "direccionEnvio");
        if (direccionEnvio.isEmpty()) {
            enviarJson(res, HttpServletResponse.SC_BAD_REQUEST,
                    crearRespuestaError("La direccion de envío es obligatoria"));
            return;
        }

        if (!body.has("detalles") || !body.get("detalles").isJsonArray()) {
            enviarJson(res, HttpServletResponse.SC_BAD_REQUEST,
                    crearRespuestaError("Debes incluir un arreglo 'detalles' con las laptops a comprar"));
            return;
        }

        JsonArray detallesJson = body.getAsJsonArray("detalles");
        if (detallesJson.size() == 0) {
            enviarJson(res, HttpServletResponse.SC_BAD_REQUEST,
                    crearRespuestaError("El carrito no puede estar vacío"));
            return;
        }

        //Agrupa cantidades por laptopId por si el cliente envía un mismo equipo repetido
        Map<Integer, Integer> cantidadesPorLaptop = new LinkedHashMap<>();

        for (JsonElement elem : detallesJson) {
            if (!elem.isJsonObject()) {
                enviarJson(res, HttpServletResponse.SC_BAD_REQUEST,
                        crearRespuestaError("Cada elemento en 'detalles' debe ser un objeto JSON"));
                return;
            }

            JsonObject item = elem.getAsJsonObject();
            int laptopId = obtenerEntero(item, "laptopId");
            int cantidad = obtenerEntero(item, "cantidad");

            if (laptopId <= 0 || cantidad <= 0) {
                enviarJson(res, HttpServletResponse.SC_BAD_REQUEST,
                        crearRespuestaError("Cada detalle requiere un 'laptopId' y una 'cantidad' mayores a 0"));
                return;
            }

            cantidadesPorLaptop.merge(laptopId, cantidad, Integer::sum);
        }

        //Calcula precios, subtotales y total desde MySQL (nunca confía en precios del frontend)
        List<DetallePedido> detalles = new ArrayList<>();
        BigDecimal totalPedido = BigDecimal.ZERO;

        for (Map.Entry<Integer, Integer> entry : cantidadesPorLaptop.entrySet()) {
            int laptopId = entry.getKey();
            int cantidad = entry.getValue();

            Laptop laptop = laptopDAO.buscarPorId(laptopId);
            if (laptop == null) {
                enviarJson(res, HttpServletResponse.SC_NOT_FOUND,
                        crearRespuestaError("No existe ninguna laptop con el ID " + laptopId + "."));
                return;
            }

            if (!laptop.isDisponible() || laptop.getStock() < cantidad) {
                enviarJson(res, HttpServletResponse.SC_CONFLICT,
                        crearRespuestaError("Stock insuficiente para " + laptop.getMarca() + " "
                                + laptop.getModelo() + " (disponible: " + laptop.getStock() + ")."));
                return;
            }

            BigDecimal precioUnitario = laptop.getPrecio().setScale(2, RoundingMode.HALF_UP);
            BigDecimal subtotal = precioUnitario.multiply(BigDecimal.valueOf(cantidad))
                    .setScale(2, RoundingMode.HALF_UP);

            DetallePedido det = new DetallePedido();
            det.setLaptopId(laptopId);
            det.setCantidad(cantidad);
            det.setPrecioUnitario(precioUnitario);
            det.setSubtotal(subtotal);

            detalles.add(det);
            totalPedido = totalPedido.add(subtotal);
        }

        Pedido nuevoPedido = new Pedido();
        nuevoPedido.setUsuarioId(usuarioId);
        nuevoPedido.setDireccionEnvio(direccionEnvio);
        nuevoPedido.setTotal(totalPedido.setScale(2, RoundingMode.HALF_UP));
        nuevoPedido.setEstado("PENDIENTE");
        nuevoPedido.setDetalles(detalles);

        int pedidoId = pedidoDAO.crearPedidoTransaccional(nuevoPedido);
        Pedido pedidoCreado = pedidoDAO.buscarPorIdConDetalles(pedidoId);

        JsonObject respuesta = new JsonObject();
        respuesta.addProperty("ok", true);
        respuesta.addProperty("mensaje", "Pedido creado correctamente");
        respuesta.add("data", gson.toJsonTree(pedidoCreado));

        enviarJson(res, HttpServletResponse.SC_CREATED, respuesta);
    }
    
    private JsonObject leerCuerpoJson(HttpServletRequest req) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = req.getReader()) {
            String linea;
            while ((linea = reader.readLine()) != null) {
                sb.append(linea);
            }
        }
        String contenido = sb.toString().trim();
        if (contenido.isEmpty()) {
            return new JsonObject();
        }
        return JsonParser.parseString(contenido).getAsJsonObject();
    }

    private String obtenerTexto(JsonObject json, String clave) {
        if (json == null || !json.has(clave) || json.get(clave).isJsonNull()) {
            return "";
        }
        return json.get(clave).getAsString().trim();
    }

    private int obtenerEntero(JsonObject json, String clave) {
        if (json == null || !json.has(clave) || json.get(clave).isJsonNull()) {
            return -1;
        }
        try {
            return json.get(clave).getAsInt();
        } catch (Exception e) {
            return -1;
        }
    }

    private JsonObject crearRespuestaError(String mensaje) {
        JsonObject error = new JsonObject();
        error.addProperty("ok", false);
        error.addProperty("mensaje", mensaje);
        return error;
    }

    private void enviarJson(HttpServletResponse res, int statusCode, JsonObject json) throws IOException {
        res.setStatus(statusCode);
        try (PrintWriter out = res.getWriter()) {
            out.print(gson.toJson(json));
            out.flush();
        }
    }


}
