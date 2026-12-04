/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/JSP_Servlet/Servlet.java to edit this template
 */
package controller.admin;

import Dao.CategoriaDAO;
import entities.Categoria;
import interfaces.ICategoriaDAO;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/**
 *
 * @author torre
 */
@WebServlet(name = "CategoriaAdminServlet", urlPatterns = {"/admin/categorias"})
public class CategoriaAdminServlet extends HttpServlet {

    private static final String VISTA_CATEGORIAS = "/WEB-INF/admin/categorias.jsp";
    private final ICategoriaDAO categoriaDAO = new CategoriaDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {

        req.setCharacterEncoding("UTF-8");
        transferirMensajesFlash(req);

        String accion = obtenerParametro(req, "accion");

        try {
            //Si el admin hizo clic en "Editar", precarga la categoría en el formulario
            if ("editar".equalsIgnoreCase(accion)) {
                int id = parsearEntero(req.getParameter("id"));
                if (id > 0) {
                    Categoria categoriaEditar = categoriaDAO.buscarPorId(id);
                    if (categoriaEditar != null) {
                        req.setAttribute("categoriaEditar", categoriaEditar);
                    } else {
                        req.setAttribute("mensajeError", "No se encontro la categoria solicitada");
                    }
                } else {
                    req.setAttribute("mensajeError", "El ID de la categoria no es valid");
                }
            }

            List<Categoria> categorias = categoriaDAO.listarTodas();
            req.setAttribute("categorias", categorias);

        } catch (SQLException e) {
            req.setAttribute("mensajeError", "Error al cargar las categorías desde la base de datos");
        }

        req.getRequestDispatcher(VISTA_CATEGORIAS).forward(req, res);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {

        req.setCharacterEncoding("UTF-8");
        String accion = obtenerParametro(req, "accion");

        try {
            switch (accion.toLowerCase()) {
                case "crear":
                case "actualizar":
                case "guardar":
                    guardarCategoria(req);
                    break;

                case "cambiarestado":
                    cambiarEstadoCategoria(req);
                    break;

                case "eliminar":
                    eliminarCategoria(req);
                    break;

                default:
                    guardarFlash(req, "mensajeError", "Accion no reconocida");
                    break;
            }
        } catch (SQLException e) {
            manejarErrorSql(req, e);
        }

        res.sendRedirect(req.getContextPath() + "/admin/categorias");
    }

    private void guardarCategoria(HttpServletRequest req) throws SQLException {
        int id = parsearEntero(req.getParameter("id"));
        String nombre = obtenerParametro(req, "nombre");
        String descripcion = obtenerParametro(req, "descripcion");
        boolean activa = req.getParameter("activa") != null;

        if (nombre.isEmpty()) {
            guardarFlash(req, "mensajeError", "El nombre de la categoria es obligatorio");
            return;
        }
        if (nombre.length() > 50) {
            guardarFlash(req, "mensajeError", "El nombre no puede superar los 50 caracteres");
            return;
        }
        if (descripcion.length() > 200) {
            guardarFlash(req, "mensajeError", "La descripción no puede superar los 200 caracteres");
            return;
        }

        Categoria categoria = new Categoria();
        categoria.setNombre(nombre);
        categoria.setDescripcion(descripcion);

        if (id > 0) {
            categoria.setId(id);
            categoria.setActiva(activa);
            boolean actualizada = categoriaDAO.actualizar(categoria);
            if (actualizada) {
                guardarFlash(req, "mensajeExito", "Categoria actualizada correctamente");
            } else {
                guardarFlash(req, "mensajeError", "No se pudo actualizar la categoria");
            }
        } else {
            // Al crear una nueva categoría, si no viene checkbox o viene marcado, entra activa por defecto
            categoria.setActiva(req.getParameter("activa") != null || "crear".equalsIgnoreCase(obtenerParametro(req, "accion")));
            boolean insertada = categoriaDAO.insertar(categoria);
            if (insertada) {
                guardarFlash(req, "mensajeExito", "Categoría registrada correctamente.");
            } else {
                guardarFlash(req, "mensajeError", "No se pudo registrar la categoría.");
            }
        }
    }

    private void cambiarEstadoCategoria(HttpServletRequest req) throws SQLException {
        int id = parsearEntero(req.getParameter("id"));
        if (id <= 0) {
            guardarFlash(req, "mensajeError", "ID de categoría inválido.");
            return;
        }

        String activaParam = obtenerParametro(req, "activa");
        boolean nuevoEstado = "true".equalsIgnoreCase(activaParam) || "1".equals(activaParam);

        boolean ok = categoriaDAO.cambiarEstado(id, nuevoEstado);
        if (ok) {
            guardarFlash(req, "mensajeExito",
                    nuevoEstado ? "Categoría activada." : "Categoría desactivada.");
        } else {
            guardarFlash(req, "mensajeError", "No se encontró la categoría para cambiar su estado.");
        }
    }

    private void eliminarCategoria(HttpServletRequest req) throws SQLException {
        int id = parsearEntero(req.getParameter("id"));
        if (id <= 0) {
            guardarFlash(req, "mensajeError", "ID de categoría inválido.");
            return;
        }

        boolean eliminada = categoriaDAO.eliminar(id);
        if (eliminada) {
            guardarFlash(req, "mensajeExito", "Categoría eliminada correctamente.");
        } else {
            guardarFlash(req, "mensajeError", "No se encontró la categoría a eliminar.");
        }
    }

    private void manejarErrorSql(HttpServletRequest req, SQLException e) {
        int code = e.getErrorCode();
        if (code == 1062) {
            guardarFlash(req, "mensajeError", "Ya existe una categoría con ese nombre.");
        } else if (code == 1451) {
            guardarFlash(req, "mensajeError",
                    "No se puede eliminar esta categoría porque tiene laptops asociadas. Puedes desactivarla en su lugar.");
        } else {
            guardarFlash(req, "mensajeError", "Error de base de datos al procesar la categoría.");
        }
    }

    private void guardarFlash(HttpServletRequest req, String clave, String mensaje) {
        HttpSession session = req.getSession(false);
        if (session != null) {
            session.setAttribute(clave, mensaje);
        }
    }

    private void transferirMensajesFlash(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session == null) {
            return;
        }
        Object exito = session.getAttribute("mensajeExito");
        if (exito != null) {
            req.setAttribute("mensajeExito", exito);
            session.removeAttribute("mensajeExito");
        }
        Object error = session.getAttribute("mensajeError");
        if (error != null) {
            req.setAttribute("mensajeError", error);
            session.removeAttribute("mensajeError");
        }
    }

    private String obtenerParametro(HttpServletRequest req, String nombre) {
        String valor = req.getParameter(nombre);
        return (valor == null) ? "" : valor.trim();
    }

    private int parsearEntero(String valor) {
        if (valor == null || valor.trim().isEmpty()) {
            return -1;
        }
        try {
            return Integer.parseInt(valor.trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
