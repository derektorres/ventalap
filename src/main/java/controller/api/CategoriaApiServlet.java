/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/JSP_Servlet/Servlet.java to edit this template
 */
package controller.api;

import Dao.CategoriaDAO;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import entities.Categoria;
import interfaces.ICategoriaDAO;
import java.io.IOException;
import java.io.PrintWriter;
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
@WebServlet(name = "CategoriaApiServlet", urlPatterns = {"/api/categorias", "/api/categorias/*"})
public class CategoriaApiServlet extends HttpServlet {
    
    
    private final ICategoriaDAO categoriaDAO = new CategoriaDAO();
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
            //GET/api/categorias (lista de categorías activas para los filtros del catalogo)
            if (pathInfo == null || "/".equals(pathInfo)) {
                listarCategoriasActivas(res);
                return;
            }

            //GET/api/categorias/{id} (detalle de una categoría especifico)
            obtenerCategoriaPorId(pathInfo, res);

        } catch (Exception e) {
            enviarJson(res, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    crearRespuestaError("Error interno al consultar las categorías."));
        }
    }
    
    private void listarCategoriasActivas(HttpServletResponse res) throws Exception {
        List<Categoria> categorias = categoriaDAO.listarActivas();

        JsonObject respuesta = new JsonObject();
        respuesta.addProperty("ok", true);
        respuesta.addProperty("total", categorias.size());
        respuesta.add("data", gson.toJsonTree(categorias));

        enviarJson(res, HttpServletResponse.SC_OK, respuesta);
    }
    
    private void obtenerCategoriaPorId(String pathInfo, HttpServletResponse res) throws Exception {
        String idTexto = pathInfo.substring(1).trim();

        int id;
        try {
            id = Integer.parseInt(idTexto);
            if (id <= 0) {
                enviarJson(res, HttpServletResponse.SC_BAD_REQUEST,
                        crearRespuestaError("El ID de la categoría debe ser mayor a 0"));
                return;
            }
        } catch (NumberFormatException e) {
            enviarJson(res, HttpServletResponse.SC_BAD_REQUEST,
                    crearRespuestaError("El ID proporcionado no es valido"));
            return;
        }

        Categoria categoria = categoriaDAO.buscarPorId(id);
        if (categoria == null) {
            enviarJson(res, HttpServletResponse.SC_NOT_FOUND,
                    crearRespuestaError("No se encontro ninguna categoría con el ID " + id + "."));
            return;
        }

        JsonObject respuesta = new JsonObject();
        respuesta.addProperty("ok", true);
        respuesta.add("data", gson.toJsonTree(categoria));

        enviarJson(res, HttpServletResponse.SC_OK, respuesta);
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
