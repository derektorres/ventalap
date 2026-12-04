/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/JSP_Servlet/Servlet.java to edit this template
 */
package controller.api;

import Dao.PedidoDAO;
import Dao.VentaDAO;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import com.google.gson.JsonSyntaxException;
import entities.Pedido;
import entities.Venta;
import interfaces.IPedidoDAO;
import interfaces.IVentaDAO;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.UUID;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 *
 * @author torre
 */
@WebServlet(name = "VentaApiServlet", urlPatterns = {"/api/ventas", "/api/ventas/*"})
public class VentaApiServlet extends HttpServlet {

    private static final BigDecimal FACTOR_IVA = new BigDecimal("1.16");
    private static final DateTimeFormatter FORMATO_FECHA_FOLIO = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final IVentaDAO ventaDAO = new VentaDAO();
    private final IPedidoDAO pedidoDAO = new PedidoDAO();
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
            //Permite consultar el comprobante de un pedido por:
            //GET/api/ventas?pedidoId=5  o  GET /api/ventas/pedido/5
            String pedidoIdTexto = null;

            if (pathInfo == null || "/".equals(pathInfo)) {
                pedidoIdTexto = req.getParameter("pedidoId");
                if (pedidoIdTexto == null || pedidoIdTexto.trim().isEmpty()) {
                    enviarJson(res, HttpServletResponse.SC_BAD_REQUEST,
                            crearRespuestaError("Debes indicar el parámetro 'pedidoId' o usar /api/ventas/pedido/{pedidoId}"));
                    return;
                }
            } else if (pathInfo.startsWith("/pedido/")) {
                pedidoIdTexto = pathInfo.substring("/pedido/".length()).trim();
            } else {
                enviarJson(res, HttpServletResponse.SC_NOT_FOUND,
                        crearRespuestaError("Ruta no valida. Usa /api/ventas/pedido/{pedidoId}"));
                return;
            }

            consultarVentaPorPedido(pedidoIdTexto, usuarioId, rolId, res);

        } catch (Exception e) {
            enviarJson(res, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    crearRespuestaError("Error interno al consultar la venta"));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {

        req.setCharacterEncoding("UTF-8");
        res.setContentType("application/json;charset=UTF-8");

        Integer usuarioId = (Integer) req.getAttribute("usuarioId");
        Integer rolId = (Integer) req.getAttribute("rolId");

        if (usuarioId == null) {
            enviarJson(res, HttpServletResponse.SC_UNAUTHORIZED,
                    crearRespuestaError("Usuario no autenticado"));
            return;
        }

        String pathInfo = req.getPathInfo();
        if (pathInfo != null && !"/".equals(pathInfo)) {
            enviarJson(res, HttpServletResponse.SC_NOT_FOUND,
                    crearRespuestaError("Ruta no válida para registrar ventas"));
            return;
        }

        try {
            JsonObject body = leerCuerpoJson(req);
            registrarPagoVenta(body, usuarioId, rolId, res);

        } catch (JsonSyntaxException | IllegalStateException e) {
            enviarJson(res, HttpServletResponse.SC_BAD_REQUEST,
                    crearRespuestaError("El formato JSON enviado no es válido"));
        } catch (SQLException e) {
            //1062 = Duplicate entry en MySQL protege contra doble clic simultáneo en ventas.pedido_id UNIQUE
            if (e.getErrorCode() == 1062) {
                enviarJson(res, HttpServletResponse.SC_CONFLICT,
                        crearRespuestaError("Este pedido ya tiene una venta registrada."));
            } else {
                enviarJson(res, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                        crearRespuestaError("Error de base de datos al registrar la venta."));
            }
        } catch (Exception e) {
            enviarJson(res, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    crearRespuestaError("Error interno al procesar la venta."));
        }
    }

    private void consultarVentaPorPedido(String pedidoIdTexto, Integer usuarioId, Integer rolId, HttpServletResponse res)
            throws Exception {

        int pedidoId;
        try {
            pedidoId = Integer.parseInt(pedidoIdTexto);
            if (pedidoId <= 0) {
                enviarJson(res, HttpServletResponse.SC_BAD_REQUEST,
                        crearRespuestaError("El ID del pedido debe ser mayor a 0"));
                return;
            }
        } catch (NumberFormatException e) {
            enviarJson(res, HttpServletResponse.SC_BAD_REQUEST,
                    crearRespuestaError("El ID del pedido no es valido"));
            return;
        }

        Pedido pedido = pedidoDAO.buscarPorIdConDetalles(pedidoId);
        if (pedido == null) {
            enviarJson(res, HttpServletResponse.SC_NOT_FOUND,
                    crearRespuestaError("No se encontró el pedido con ID " + pedidoId + "."));
            return;
        }

        boolean esDueno = pedido.getUsuarioId() == usuarioId;
        boolean esAdmin = rolId != null && rolId == 1;

        if (!esDueno && !esAdmin) {
            enviarJson(res, HttpServletResponse.SC_FORBIDDEN,
                    crearRespuestaError("No tienes permiso para consultar la venta de este pedido"));
            return;
        }

        Venta venta = ventaDAO.buscarPorPedidoId(pedidoId);
        if (venta == null) {
            enviarJson(res, HttpServletResponse.SC_NOT_FOUND,
                    crearRespuestaError("El pedido " + pedidoId + " aun no tiene un pago registrado"));
            return;
        }

        JsonObject respuesta = new JsonObject();
        respuesta.addProperty("ok", true);
        respuesta.add("data", gson.toJsonTree(venta));

        enviarJson(res, HttpServletResponse.SC_OK, respuesta);
    }

    private void registrarPagoVenta(JsonObject body, Integer usuarioId, Integer rolId, HttpServletResponse res)
            throws Exception {

        int pedidoId = obtenerEntero(body, "pedidoId");
        if (pedidoId <= 0) {
            enviarJson(res, HttpServletResponse.SC_BAD_REQUEST,
                    crearRespuestaError("El campo 'pedidoId' es obligatorio y debe ser mayor a 0"));
            return;
        }

        String metodoPagoEntrada = obtenerTexto(body, "metodoPago");
        String metodoPagoValido = normalizarMetodoPago(metodoPagoEntrada);
        if (metodoPagoValido == null) {
            enviarJson(res, HttpServletResponse.SC_BAD_REQUEST,
                    crearRespuestaError("Método de pago invalido. Valores permitidos: Tarjeta, Transferencia, PayPal, Efectivo"));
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
                    crearRespuestaError("No tienes permiso para pagar este pedido"));
            return;
        }

        if ("Cancelado".equalsIgnoreCase(pedido.getEstado())) {
            enviarJson(res, HttpServletResponse.SC_CONFLICT,
                    crearRespuestaError("No se puede registrar un pago para un pedido cancelado"));
            return;
        }

        if (!"Pendiente".equalsIgnoreCase(pedido.getEstado())) {
            enviarJson(res, HttpServletResponse.SC_CONFLICT,
                    crearRespuestaError("El pedido no se encuentra en estado Pendiente (estado actual: " + pedido.getEstado() + ")."));
            return;
        }

        if (ventaDAO.buscarPorPedidoId(pedidoId) != null) {
            enviarJson(res, HttpServletResponse.SC_CONFLICT,
                    crearRespuestaError("Este pedido ya cuenta con una venta registrada"));
            return;
        }

        //Desglose de IVA 16%
        BigDecimal total = pedido.getTotal().setScale(2, RoundingMode.HALF_UP);
        BigDecimal subtotal = total.divide(FACTOR_IVA, 2, RoundingMode.HALF_UP);
        BigDecimal iva = total.subtract(subtotal).setScale(2, RoundingMode.HALF_UP);

        String folio = generarFolio(pedidoId);

        Venta nuevaVenta = new Venta();
        nuevaVenta.setPedidoId(pedidoId);
        nuevaVenta.setFolio(folio);
        nuevaVenta.setMetodoPago(metodoPagoValido);
        nuevaVenta.setSubtotal(subtotal);
        nuevaVenta.setIva(iva);
        nuevaVenta.setTotal(total);

        ventaDAO.registrarVenta(nuevaVenta);

        //Actualiza el estado del pedido a 'Pagado' y deja registro en historial_pedidos
        pedidoDAO.actualizarEstado(
                pedidoId,
                "Pagado",
                "Pago confirmado vía " + metodoPagoValido + " (Folio: " + folio + ")"
        );

        Venta ventaRegistrada = ventaDAO.buscarPorPedidoId(pedidoId);

        JsonObject respuesta = new JsonObject();
        respuesta.addProperty("ok", true);
        respuesta.addProperty("mensaje", "Venta registrada y pedido marcado como Pagado");
        respuesta.add("data", gson.toJsonTree(ventaRegistrada != null ? ventaRegistrada : nuevaVenta));

        enviarJson(res, HttpServletResponse.SC_CREATED, respuesta);
    }

    private String normalizarMetodoPago(String metodo) {
        if (metodo == null || metodo.isEmpty()) {
            return null;
        }
        switch (metodo.trim().toLowerCase(Locale.ROOT)) {
            case "tarjeta":
                return "Tarjeta";
            case "transferencia":
                return "Transferencia";
            case "paypal":
                return "PayPal";
            case "efectivo":
                return "Efectivo";
            default:
                return null;
        }
    }

    //Genera un folio unico de 23 caracteres 
    private String generarFolio(int pedidoId) {
        String fecha = LocalDateTime.now().format(FORMATO_FECHA_FOLIO);
        String sufijo = UUID.randomUUID().toString().substring(0, 4).toUpperCase(Locale.ROOT);
        return String.format("VTA-%s-%05d-%s", fecha, pedidoId, sufijo);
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
