/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/JSP_Servlet/Servlet.java to edit this template
 */
package controller.api;

import Dao.LaptopDAO;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import entities.Laptop;
import interfaces.ILaptopDAO;
import java.io.IOException;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 *
 * @author torre
 */
@WebServlet(name = "LaptopApiServlet", urlPatterns = {"/api/laptops", "/api/laptops/*"})
public class LaptopApiServlet extends HttpServlet {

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

        String pathInfo = req.getPathInfo();

        try {
            //GET/api/laptops (catalogo completo con filtros)
            if (pathInfo == null || "/".equals(pathInfo)) {
                listarOFiltrarLaptops(req, res);
                return;
            }

            //GET/api/laptops/{id} (detalles de una laptop en especifico)
            obtenerLaptopPorId(pathInfo, res);

        } catch (Exception e) {
            enviarJson(res, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    crearRespuestaError("Error interno al consultar el catalogo de laptops"));
        }
    }
    
    private void listarOFiltrarLaptops(HttpServletRequest req, HttpServletResponse res) throws Exception {
        String categoriaParam = obtenerParametroTexto(req, "categoriaId");
        String marca = obtenerParametroTexto(req, "marca");
        String condicion = obtenerParametroTexto(req, "condicion");
        String precioMaxParam = obtenerParametroTexto(req, "precioMax");
        String busqueda = obtenerParametroTexto(req, "busqueda");

        Integer categoriaId = null;
        if (categoriaParam != null) {
            try {
                categoriaId = Integer.valueOf(categoriaParam);
                if (categoriaId <= 0) {
                    enviarJson(res, HttpServletResponse.SC_BAD_REQUEST,
                            crearRespuestaError("El parametro categoriaId debe ser mayor a 0"));
                    return;
                }
            } catch (NumberFormatException e) {
                enviarJson(res, HttpServletResponse.SC_BAD_REQUEST,
                        crearRespuestaError("El parametro categoriaId debe ser un numero entero valido"));
                return;
            }
        }

        BigDecimal precioMax = null;
        if (precioMaxParam != null) {
            try {
                precioMax = new BigDecimal(precioMaxParam);
                if (precioMax.compareTo(BigDecimal.ZERO) < 0) {
                    enviarJson(res, HttpServletResponse.SC_BAD_REQUEST,
                            crearRespuestaError("El parametro precioMax no puede ser negativo"));
                    return;
                }
            } catch (NumberFormatException e) {
                enviarJson(res, HttpServletResponse.SC_BAD_REQUEST,
                        crearRespuestaError("El parametro precioMax debe ser un numero válido"));
                return;
            }
        }

        boolean hayFiltros = categoriaId != null
                || marca != null
                || condicion != null
                || precioMax != null
                || busqueda != null;

        List<Laptop> laptops = hayFiltros
                ? laptopDAO.buscarConFiltros(categoriaId, marca, condicion, precioMax, busqueda)
                : laptopDAO.listarDisponibles();

        JsonObject respuesta = new JsonObject();
        respuesta.addProperty("ok", true);
        respuesta.addProperty("total", laptops.size());
        respuesta.add("data", gson.toJsonTree(laptops));

        enviarJson(res, HttpServletResponse.SC_OK, respuesta);
    }
    
    private void obtenerLaptopPorId(String pathInfo, HttpServletResponse res) throws Exception {
        String idTexto = pathInfo.substring(1).trim();

        int id;
        try {
            id = Integer.parseInt(idTexto);
            if (id <= 0) {
                enviarJson(res, HttpServletResponse.SC_BAD_REQUEST,
                        crearRespuestaError("El ID de la laptop debe ser mayor a 0"));
                return;
            }
        } catch (NumberFormatException e) {
            enviarJson(res, HttpServletResponse.SC_BAD_REQUEST,
                    crearRespuestaError("El ID proporcionado no es válido"));
            return;
        }

        Laptop laptop = laptopDAO.buscarPorId(id);
        if (laptop == null) {
            enviarJson(res, HttpServletResponse.SC_NOT_FOUND,
                    crearRespuestaError("No se encontro ninguna laptop con el ID " + id + "."));
            return;
        }

        JsonObject respuesta = new JsonObject();
        respuesta.addProperty("ok", true);
        respuesta.add("data", gson.toJsonTree(laptop));

        enviarJson(res, HttpServletResponse.SC_OK, respuesta);
    }
    
    private String obtenerParametroTexto(HttpServletRequest req, String nombre) {
        String valor = req.getParameter(nombre);
        if (valor == null) {
            return null;
        }
        String limpio = valor.trim();
        return limpio.isEmpty() ? null : limpio;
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
