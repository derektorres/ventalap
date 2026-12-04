/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/JSP_Servlet/Servlet.java to edit this template
 */
package controller.admin;

import Dao.CategoriaDAO;
import Dao.LaptopDAO;
import entities.Categoria;
import entities.Laptop;
import interfaces.ICategoriaDAO;
import interfaces.ILaptopDAO;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.sql.Date;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import javax.servlet.http.Part;

/**
 *
 * @author torre
 */
@WebServlet(name = "LaptopAdminServlet", urlPatterns = {"/admin/laptops"})
@MultipartConfig(
        fileSizeThreshold = 1024 * 1024,      //1 MB en memoria antes de escribir a disco temporal
        maxFileSize = 1024 * 1024 * 5,        //5 MB maximo por imagen
        maxRequestSize = 1024 * 1024 * 10     //10 MB máximo por petición
)
public class LaptopAdminServlet extends HttpServlet {

    private static final String VISTA_LISTA = "/WEB-INF/admin/laptops-lista.jsp";
    private static final String VISTA_FORM = "/WEB-INF/admin/laptop-form.jsp";
    private static final String CARPETA_UPLOADS_RELATIVA = "uploads/laptops";
    private static final String PREFIJO_ARCHIVO = "lap_";
    private static final Set<String> EXTENSIONES_PERMITIDAS = new HashSet<>(
            Arrays.asList(".jpg", ".jpeg", ".png", ".webp")
    );

    private final ILaptopDAO laptopDAO = new LaptopDAO();
    private final ICategoriaDAO categoriaDAO = new CategoriaDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {

        req.setCharacterEncoding("UTF-8");
        transferirMensajesFlash(req);

        String accion = obtenerParametro(req, "accion");

        try {
            switch (accion.toLowerCase(Locale.ROOT)) {
                case "nuevo":
                    mostrarFormularioNuevo(req, res);
                    break;

                case "editar":
                    mostrarFormularioEditar(req, res);
                    break;

                default:
                    mostrarLista(req, res);
                    break;
            }
        } catch (SQLException e) {
            req.setAttribute("mensajeError", "Error al consultar el catálogo de laptops.");
            req.getRequestDispatcher(VISTA_LISTA).forward(req, res);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {

        req.setCharacterEncoding("UTF-8");

        try {
            String accion = obtenerParametro(req, "accion");

            if ("eliminar".equalsIgnoreCase(accion)) {
                eliminarLaptop(req, res);
                return;
            }

            if ("guardar".equalsIgnoreCase(accion)
                    || "crear".equalsIgnoreCase(accion)
                    || "actualizar".equalsIgnoreCase(accion)) {
                guardarLaptop(req, res);
                return;
            }

            guardarFlash(req, "mensajeError", "Acción no reconocida.");
            res.sendRedirect(req.getContextPath() + "/admin/laptops");

        } catch (IllegalStateException e) {
            //Se dispara si la imagen supera maxFileSize (5 MB) o maxRequestSize (10 MB)
            guardarFlash(req, "mensajeError", "La imagen supera el tamaño maximo permitido (5 MB).");
            res.sendRedirect(req.getContextPath() + "/admin/laptops");
        } catch (SQLException e) {
            manejarErrorSql(req, e);
            res.sendRedirect(req.getContextPath() + "/admin/laptops");
        }
    }

    private void mostrarLista(HttpServletRequest req, HttpServletResponse res)
            throws SQLException, ServletException, IOException {

        List<Laptop> laptops = laptopDAO.listarTodas();
        List<Categoria> categorias = categoriaDAO.listarTodas();

        Map<Integer, String> categoriasMap = new HashMap<>();
        for (Categoria c : categorias) {
            categoriasMap.put(c.getId(), c.getNombre());
        }

        req.setAttribute("laptops", laptops);
        req.setAttribute("categorias", categorias);
        req.setAttribute("categoriasMap", categoriasMap);

        req.getRequestDispatcher(VISTA_LISTA).forward(req, res);
    }

    private void mostrarFormularioNuevo(HttpServletRequest req, HttpServletResponse res)
            throws SQLException, ServletException, IOException {

        req.setAttribute("categorias", categoriaDAO.listarActivas());
        req.getRequestDispatcher(VISTA_FORM).forward(req, res);
    }

    private void mostrarFormularioEditar(HttpServletRequest req, HttpServletResponse res)
            throws SQLException, ServletException, IOException {

        int id = parsearEntero(req.getParameter("id"));
        if (id <= 0) {
            guardarFlash(req, "mensajeError", "ID de laptop inválido.");
            res.sendRedirect(req.getContextPath() + "/admin/laptops");
            return;
        }

        Laptop laptop = laptopDAO.buscarPorId(id);
        if (laptop == null) {
            guardarFlash(req, "mensajeError", "No se encontró la laptop solicitada.");
            res.sendRedirect(req.getContextPath() + "/admin/laptops");
            return;
        }

        req.setAttribute("laptop", laptop);
        req.setAttribute("categorias", categoriaDAO.listarTodas());
        req.getRequestDispatcher(VISTA_FORM).forward(req, res);
    }

    private void guardarLaptop(HttpServletRequest req, HttpServletResponse res)
            throws SQLException, IOException, ServletException {

        int id = parsearEntero(req.getParameter("id"));
        boolean esEdicion = id > 0;

        Laptop existente = null;
        if (esEdicion) {
            existente = laptopDAO.buscarPorId(id);
            if (existente == null) {
                guardarFlash(req, "mensajeError", "La laptop que intentas editar ya no existe.");
                res.sendRedirect(req.getContextPath() + "/admin/laptops");
                return;
            }
        }

        //Construye el objeto con los datos recibidos para poder devolverlo al formulario si hay error
        Laptop laptop = new Laptop();
        if (esEdicion) {
            laptop.setId(id);
            laptop.setImagenUrl(existente.getImagenUrl());
        }

        int categoriaId = parsearEntero(req.getParameter("categoriaId"));
        String marca = obtenerParametro(req, "marca");
        String modelo = obtenerParametro(req, "modelo");
        String procesador = obtenerParametro(req, "procesador");
        int ramGb = parsearEntero(req.getParameter("ramGb"));
        int almacenamientoGb = parsearEntero(req.getParameter("almacenamientoGb"));
        double pantallaPulgadas = parsearDouble(req.getParameter("pantallaPulgadas"));
        String condicion = normalizarCondicion(obtenerParametro(req, "condicion"));
        boolean incluyeMochila = req.getParameter("incluyeMochila") != null;
        String descripcion = obtenerParametro(req, "descripcion");
        BigDecimal precio = parsearBigDecimal(req.getParameter("precio"));
        int stock = parsearEntero(req.getParameter("stock"));
        boolean disponibleMarcado = req.getParameter("disponible") != null;

        laptop.setCategoriaId(categoriaId);
        laptop.setMarca(marca);
        laptop.setModelo(modelo);
        laptop.setProcesador(procesador);
        laptop.setRamGb(ramGb > 0 ? ramGb : 0);
        laptop.setAlmacenamientoGb(almacenamientoGb > 0 ? almacenamientoGb : 0);
        laptop.setPantallaPulgadas(pantallaPulgadas > 0 ? pantallaPulgadas : 0);
        laptop.setCondicion(condicion != null ? condicion : "Nueva");
        laptop.setIncluyeMochila(incluyeMochila);
        laptop.setDescripcion(descripcion);
        laptop.setPrecio(precio);
        laptop.setStock(Math.max(stock, 0));
        laptop.setDisponible(disponibleMarcado && stock > 0);

        String errorValidacion = validarDatos(
                categoriaId, marca, modelo, procesador, ramGb,
                almacenamientoGb, pantallaPulgadas, condicion,
                descripcion, precio, stock
        );

        if (errorValidacion != null) {
            volverAlFormularioConError(req, res, laptop, esEdicion, errorValidacion);
            return;
        }

        //Procesamiento de la imagen subida (<input type="file" name="imagen">)
        Part imagenPart = obtenerPartImagen(req);
        boolean vieneImagenNueva = imagenPart != null && imagenPart.getSize() > 0;
        String nuevaImagenGuardada = null;

        if (vieneImagenNueva) {
            String errorImagen = validarArchivoImagen(imagenPart);
            if (errorImagen != null) {
                volverAlFormularioConError(req, res, laptop, esEdicion, errorImagen);
                return;
            }
            nuevaImagenGuardada = guardarArchivoImagen(imagenPart);
            laptop.setImagenUrl(nuevaImagenGuardada);
        } else if (!esEdicion) {
            volverAlFormularioConError(req, res, laptop, false,
                    "Debes subir una imagen para registrar una nueva laptop.");
            return;
        }

        boolean ok;
        try {
            if (esEdicion) {
                ok = laptopDAO.actualizar(laptop);
            } else {
                laptop.setFechaIngreso(new Date(System.currentTimeMillis()));
                ok = laptopDAO.insertar(laptop);
            }
        } catch (SQLException e) {
            // Si falló el INSERT/UPDATE, elimina la imagen recién subida para no dejar archivos huérfanos
            if (nuevaImagenGuardada != null) {
                eliminarArchivoSiEsPropio(nuevaImagenGuardada);
            }
            throw e;
        }

        if (ok) {
            //Si se reemplazo la imagen al editar, borra la imagen anterior subida por el admin
            if (esEdicion && nuevaImagenGuardada != null && existente != null) {
                eliminarArchivoSiEsPropio(existente.getImagenUrl());
            }
            guardarFlash(req, "mensajeExito",
                    esEdicion ? "Laptop actualizada correctamente." : "Laptop registrada correctamente.");
        } else {
            if (nuevaImagenGuardada != null) {
                eliminarArchivoSiEsPropio(nuevaImagenGuardada);
            }
            guardarFlash(req, "mensajeError", "No se pudieron guardar los cambios de la laptop.");
        }

        res.sendRedirect(req.getContextPath() + "/admin/laptops");
    }

    private void eliminarLaptop(HttpServletRequest req, HttpServletResponse res)
            throws SQLException, IOException {

        int id = parsearEntero(req.getParameter("id"));
        if (id <= 0) {
            guardarFlash(req, "mensajeError", "ID de laptop inválido.");
            res.sendRedirect(req.getContextPath() + "/admin/laptops");
            return;
        }

        Laptop existente = laptopDAO.buscarPorId(id);
        if (existente == null) {
            guardarFlash(req, "mensajeError", "No se encontró la laptop a eliminar.");
            res.sendRedirect(req.getContextPath() + "/admin/laptops");
            return;
        }

        boolean eliminada = laptopDAO.eliminar(id);
        if (eliminada) {
            eliminarArchivoSiEsPropio(existente.getImagenUrl());
            guardarFlash(req, "mensajeExito", "Laptop eliminada correctamente.");
        } else {
            guardarFlash(req, "mensajeError", "No se pudo eliminar la laptop.");
        }

        res.sendRedirect(req.getContextPath() + "/admin/laptops");
    }

    private String validarDatos(int categoriaId, String marca, String modelo, String procesador,
            int ramGb, int almacenamientoGb, double pantallaPulgadas, String condicion,
            String descripcion, BigDecimal precio, int stock) {

        if (categoriaId <= 0) {
            return "Debes seleccionar una categoría válida.";
        }
        if (marca.isEmpty() || marca.length() > 50) {
            return "La marca es obligatoria y no debe exceder 50 caracteres.";
        }
        if (modelo.isEmpty() || modelo.length() > 100) {
            return "El modelo es obligatorio y no debe exceder 100 caracteres.";
        }
        if (procesador.isEmpty() || procesador.length() > 80) {
            return "El procesador es obligatorio y no debe exceder 80 caracteres.";
        }
        if (ramGb <= 0) {
            return "La memoria RAM debe ser mayor a 0 GB.";
        }
        if (almacenamientoGb <= 0) {
            return "El almacenamiento debe ser mayor a 0 GB.";
        }
        if (pantallaPulgadas <= 0 || pantallaPulgadas > 99.9) {
            return "El tamaño de pantalla debe estar entre 1 y 99.9 pulgadas.";
        }
        if (condicion == null) {
            return "La condición debe ser 'Nueva' o 'Reacondicionada'.";
        }
        if (descripcion.isEmpty()) {
            return "La descripción es obligatoria.";
        }
        if (precio == null || precio.compareTo(BigDecimal.ZERO) <= 0) {
            return "El precio debe ser un monto mayor a 0.";
        }
        if (stock < 0) {
            return "El stock no puede ser negativo.";
        }
        return null;
    }

    private Part obtenerPartImagen(HttpServletRequest req) throws IOException, ServletException {
        String contentType = req.getContentType();
        if (contentType == null || !contentType.toLowerCase(Locale.ROOT).startsWith("multipart/")) {
            return null;
        }
        return req.getPart("imagen");
    }

    private String validarArchivoImagen(Part imagenPart) {
        String nombreOriginal = extraerNombreArchivo(imagenPart.getSubmittedFileName());
        String extension = obtenerExtension(nombreOriginal);

        if (!EXTENSIONES_PERMITIDAS.contains(extension)) {
            return "Formato de imagen no permitido. Usa JPG, JPEG, PNG o WEBP.";
        }

        String mimeType = imagenPart.getContentType();
        if (mimeType == null || !mimeType.toLowerCase(Locale.ROOT).startsWith("image/")) {
            return "El archivo subido no corresponde a una imagen válida.";
        }

        return null;
    }

    private String guardarArchivoImagen(Part imagenPart) throws IOException {
        String nombreOriginal = extraerNombreArchivo(imagenPart.getSubmittedFileName());
        String extension = obtenerExtension(nombreOriginal);
        String nombreUnico = PREFIJO_ARCHIVO + UUID.randomUUID().toString().replace("-", "") + extension;

        String rutaRealCarpeta = getServletContext().getRealPath("/" + CARPETA_UPLOADS_RELATIVA);
        File carpeta = new File(rutaRealCarpeta);
        if (!carpeta.exists()) {
            carpeta.mkdirs();
        }

        Path destino = Paths.get(rutaRealCarpeta, nombreUnico);
        try (InputStream input = imagenPart.getInputStream()) {
            Files.copy(input, destino, StandardCopyOption.REPLACE_EXISTING);
        }

        return CARPETA_UPLOADS_RELATIVA + "/" + nombreUnico;
    }

    private void eliminarArchivoSiEsPropio(String imagenUrl) {
        if (imagenUrl == null || !imagenUrl.startsWith(CARPETA_UPLOADS_RELATIVA + "/" + PREFIJO_ARCHIVO)) {
            return;
        }
        String rutaReal = getServletContext().getRealPath("/" + imagenUrl);
        if (rutaReal != null) {
            File archivo = new File(rutaReal);
            if (archivo.exists() && archivo.isFile()) {
                archivo.delete();
            }
        }
    }

    private void volverAlFormularioConError(HttpServletRequest req, HttpServletResponse res,
            Laptop laptop, boolean esEdicion, String mensajeError)
            throws SQLException, ServletException, IOException {

        req.setAttribute("laptop", laptop);
        req.setAttribute("categorias", esEdicion ? categoriaDAO.listarTodas() : categoriaDAO.listarActivas());
        req.setAttribute("mensajeError", mensajeError);
        req.getRequestDispatcher(VISTA_FORM).forward(req, res);
    }

    private void manejarErrorSql(HttpServletRequest req, SQLException e) {
        if (e.getErrorCode() == 1451) {
            guardarFlash(req, "mensajeError",
                    "No se puede eliminar esta laptop porque ya forma parte de pedidos registrados. Puedes desactivarla editando su disponibilidad.");
        } else {
            guardarFlash(req, "mensajeError", "Error de base de datos al procesar la laptop.");
        }
    }

    private String normalizarCondicion(String valor) {
        if ("nueva".equalsIgnoreCase(valor)) {
            return "Nueva";
        }
        if ("reacondicionada".equalsIgnoreCase(valor)) {
            return "Reacondicionada";
        }
        return null;
    }

    private String extraerNombreArchivo(String ruta) {
        if (ruta == null) {
            return "";
        }
        return Paths.get(ruta).getFileName().toString();
    }

    private String obtenerExtension(String nombreArchivo) {
        int punto = nombreArchivo.lastIndexOf('.');
        if (punto == -1) {
            return "";
        }
        return nombreArchivo.substring(punto).toLowerCase(Locale.ROOT);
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

    private double parsearDouble(String valor) {
        if (valor == null || valor.trim().isEmpty()) {
            return -1;
        }
        try {
            return Double.parseDouble(valor.trim().replace(",", "."));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private BigDecimal parsearBigDecimal(String valor) {
        if (valor == null || valor.trim().isEmpty()) {
            return null;
        }
        try {
            return new BigDecimal(valor.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}