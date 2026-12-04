/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/JSP_Servlet/Servlet.java to edit this template
 */
package controller.api;

import Dao.UsuarioDAO;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import entities.Usuario;
import interfaces.IUsuarioDAO;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import util.HashUtil;
import util.JwtUtil;

/**
 *
 * @author torre
 */
@WebServlet(name = "AuthApiServlet", urlPatterns = {"/api/auth/*"})
public class AuthApiServlet extends HttpServlet {

    private final IUsuarioDAO usuarioDAO = new UsuarioDAO();
    private final Gson gson = new Gson();
    
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {

        req.setCharacterEncoding("UTF-8");
        res.setContentType("application/json;charset=UTF-8");

        String pathInfo = req.getPathInfo(); 

        if (pathInfo == null) {
            enviarJson(res, HttpServletResponse.SC_NOT_FOUND, crearRespuestaError("Endpoint no especificado."));
            return;
        }

        try {
            JsonObject body = leerCuerpoJson(req);

            switch (pathInfo) {
                case "/login":
                    procesarLogin(body, res);
                    break;
                case "/register":
                    procesarRegistro(body, res);
                    break;
                default:
                    enviarJson(res, HttpServletResponse.SC_NOT_FOUND, crearRespuestaError("Ruta de autenticacion no valida"));
                    break;
            }
        } catch (JsonSyntaxException e) {
            enviarJson(res, HttpServletResponse.SC_BAD_REQUEST, crearRespuestaError("El formato JSON enviado no es válido"));
        } catch (Throwable e) {
            // Antes el error se tragaba sin registrarse; ahora queda en el log de Tomcat/NetBeans
            log("Error en /api/auth" + pathInfo, e);
            enviarJson(res, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, crearRespuestaError("Error interno en el servidor"));
        }
    }
    
    private void procesarLogin(JsonObject body, HttpServletResponse res) throws Exception {
        String correo = obtenerTexto(body, "correo");
        String password = obtenerTexto(body, "password");

        if (correo.isEmpty() || password.isEmpty()) {
            enviarJson(res, HttpServletResponse.SC_BAD_REQUEST, crearRespuestaError("Debes ingresar correo y contraseña"));
            return;
        }

        Usuario usuario = usuarioDAO.buscarPorCorreo(correo);

        boolean valido = usuario != null
                && usuario.isActivo()
                && HashUtil.verificarPassword(password, usuario.getPasswordHash());

        if (!valido) {
            enviarJson(res, HttpServletResponse.SC_UNAUTHORIZED, crearRespuestaError("Correo o contraseña incorrectos"));
            return;
        }

        String token = JwtUtil.generarToken(usuario);
        JsonObject respuesta = construirRespuestaAuth(usuario, token, "Inicio de sesion exitoso");
        enviarJson(res, HttpServletResponse.SC_OK, respuesta);
    }
    
    private void procesarRegistro(JsonObject body, HttpServletResponse res) throws Exception {
        String nombreCompleto = obtenerTexto(body, "nombreCompleto");
        String correo = obtenerTexto(body, "correo");
        String password = obtenerTexto(body, "password");

        if (nombreCompleto.isEmpty() || correo.isEmpty() || password.isEmpty()) {
            enviarJson(res, HttpServletResponse.SC_BAD_REQUEST, crearRespuestaError("Todos los campos obligatorios deben completarse"));
            return;
        }

        if (!password.matches("^(?=.*\\d)(?=.*[A-Za-z]).{8,}$")) {
            enviarJson(res, HttpServletResponse.SC_BAD_REQUEST, crearRespuestaError("La contraseña debe tener al menos 8 caracteres, con letras y números"));
            return;
        }

        String telefono = obtenerTexto(body, "telefono");
        if (!telefono.isEmpty() && !telefono.matches("^[0-9]{10}$")) {
            enviarJson(res, HttpServletResponse.SC_BAD_REQUEST, crearRespuestaError("El teléfono debe tener 10 dígitos"));
            return;
        }

        java.util.Date fechaNacimiento = null;
        String fechaTxt = obtenerTexto(body, "fechaNacimiento");
        if (!fechaTxt.isEmpty()) {
            try {
                fechaNacimiento = java.sql.Date.valueOf(fechaTxt); // formato yyyy-MM-dd
            } catch (IllegalArgumentException ex) {
                enviarJson(res, HttpServletResponse.SC_BAD_REQUEST, crearRespuestaError("Fecha de nacimiento no válida"));
                return;
            }
        }

        if (usuarioDAO.existeCorreo(correo)) {
            enviarJson(res, HttpServletResponse.SC_BAD_REQUEST, crearRespuestaError("El correo ya se encuentra registrado"));
            return;
        }

        Usuario nuevo = new Usuario();
        nuevo.setNombreCompleto(nombreCompleto);
        nuevo.setCorreo(correo);
        nuevo.setPasswordHash(HashUtil.generarHash(password));
        nuevo.setTelefono(telefono.isEmpty() ? null : telefono);
        nuevo.setFechaNacimiento(fechaNacimiento);
        nuevo.setRolId(2); // Rol 2 = CLIENTE
        nuevo.setActivo(true);

        boolean creado = usuarioDAO.registrar(nuevo);
        if (!creado) {
            enviarJson(res, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, crearRespuestaError("No se pudo completar el registro"));
            return;
        }

        // Recuperamos el usuario recién guardado para obtener su ID autogenerado
        Usuario usuarioRegistrado = usuarioDAO.buscarPorCorreo(correo);
        String token = JwtUtil.generarToken(usuarioRegistrado);

        JsonObject respuesta = construirRespuestaAuth(usuarioRegistrado, token, "Cuenta creada correctamente");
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
    
    private JsonObject construirRespuestaAuth(Usuario usuario, String token, String mensaje) {
        JsonObject userJson = new JsonObject();
        userJson.addProperty("id", usuario.getId());
        userJson.addProperty("nombreCompleto", usuario.getNombreCompleto());
        userJson.addProperty("correo", usuario.getCorreo());
        userJson.addProperty("rolId", usuario.getRolId());

        JsonObject respuesta = new JsonObject();
        respuesta.addProperty("ok", true);
        respuesta.addProperty("mensaje", mensaje);
        respuesta.addProperty("token", token);
        respuesta.add("usuario", userJson);
        return respuesta;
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
