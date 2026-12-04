/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/JSP_Servlet/Servlet.java to edit this template
 */
package controller.admin;

import Dao.UsuarioDAO;
import entities.Usuario;
import interfaces.IUsuarioDAO;
import java.io.IOException;
import java.sql.SQLException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import util.HashUtil;
/**
 *
 * @author torre
 */
@WebServlet(name = "AdminLoginServlet", urlPatterns = {"/admin/login", "/admin/logout"})
public class AdminLoginServlet extends HttpServlet {

    private final IUsuarioDAO usuarioDAO = new UsuarioDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {

        String servletPath = req.getServletPath();
        String accion = req.getParameter("accion");

        //Cierre de sesion: GET/admin/logout o /admin/login?accion=logout
        if ("/admin/logout".equals(servletPath) || "logout".equalsIgnoreCase(accion)) {
            cerrarSesion(req, res);
            return;
        }

        //Si ya tiene sesion activa como administrador, entra directo al panel
        HttpSession session = req.getSession(false);
        Usuario usuarioActual = (session != null) ? (Usuario) session.getAttribute("usuario") : null;
        if (esAdministradorValido(usuarioActual)) {
            res.sendRedirect(req.getContextPath() + "/admin/laptops");
            return;
        }

        //Redirige al formulario de acceso
        res.sendRedirect(req.getContextPath() + "/login.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {

        req.setCharacterEncoding("UTF-8");

        if ("/admin/logout".equals(req.getServletPath())) {
            cerrarSesion(req, res);
            return;
        }

        String correo = obtenerParametro(req, "correo");
        String password = obtenerParametro(req, "password");

        if (correo.isEmpty() || password.isEmpty()) {
            volverConError(req, res, correo, "Ingresa tu correo y contraseña de administrador");
            return;
        }

        try {
            Usuario usuario = usuarioDAO.buscarPorCorreo(correo);

            if (usuario == null || !usuario.isActivo()
                    || !HashUtil.verificarPassword(password, usuario.getPasswordHash())) {
                volverConError(req, res, correo, "Credenciales incorrectas o cuenta inactiva");
                return;
            }

            if (!esAdministradorValido(usuario)) {
                volverConError(req, res, correo, "Acceso denegado: tu cuenta no tiene permisos de administrador");
                return;
            }

            //Renueva la sesion para evitar fijacion de sesion
            HttpSession sesionAnterior = req.getSession(false);
            if (sesionAnterior != null) {
                sesionAnterior.invalidate();
            }

            HttpSession nuevaSesion = req.getSession(true);
            nuevaSesion.setAttribute("usuario", usuario);

            res.sendRedirect(req.getContextPath() + "/admin/laptops");

        } catch (SQLException e) {
            volverConError(req, res, correo, "Error de conexion con la base de datos intenta nuevamente");
        }
    }

    private boolean esAdministradorValido(Usuario usuario) {
        return usuario != null
                && usuario.isActivo()
                && (usuario.getRolId() == 1
                    || (usuario.getRol() != null && "ADMINISTRADOR".equalsIgnoreCase(usuario.getRol().getNombre())));
    }

    private void cerrarSesion(HttpServletRequest req, HttpServletResponse res) throws IOException {
        HttpSession session = req.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        res.sendRedirect(req.getContextPath() + "/login.jsp?logout=1");
    }

    private void volverConError(HttpServletRequest req, HttpServletResponse res, String correo, String mensaje)
            throws ServletException, IOException {
        req.setAttribute("error", mensaje);
        req.setAttribute("correo", correo);
        req.getRequestDispatcher("/login.jsp").forward(req, res);
    }

    private String obtenerParametro(HttpServletRequest req, String nombre) {
        String valor = req.getParameter(nombre);
        return (valor == null) ? "" : valor.trim();
    }
}
