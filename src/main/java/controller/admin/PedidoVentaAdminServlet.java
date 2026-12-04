/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/JSP_Servlet/Servlet.java to edit this template
 */
package controller.admin;

import Dao.LaptopDAO;
import Dao.PedidoDAO;
import Dao.VentaDAO;
import entities.DetallePedido;
import entities.Laptop;
import entities.Pedido;
import entities.Usuario;
import entities.Venta;
import interfaces.ILaptopDAO;
import interfaces.IPedidoDAO;
import interfaces.IVentaDAO;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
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
@WebServlet(name = "PedidoVentaAdminServlet", urlPatterns = {"/admin/ventas-pedidos", "/admin/pedidos"})
public class PedidoVentaAdminServlet extends HttpServlet {

    private static final String VISTA_VENTAS_PEDIDOS = "/WEB-INF/admin/ventas-pedidos.jsp";
    private static final BigDecimal FACTOR_IVA = new BigDecimal("1.16");
    private static final DateTimeFormatter FORMATO_FECHA_FOLIO = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final IPedidoDAO pedidoDAO = new PedidoDAO();
    private final IVentaDAO ventaDAO = new VentaDAO();
    private final ILaptopDAO laptopDAO = new LaptopDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {

        req.setCharacterEncoding("UTF-8");
        transferirMensajesFlash(req);

        String estadoFiltro = normalizarEstado(obtenerParametro(req, "estado"));
        int detalleId = parsearEntero(req.getParameter("detalleId"));

        try {
            List<Pedido> todosLosPedidos = pedidoDAO.listarTodos();
            List<Venta> ventas = ventaDAO.listarTodas();

            //Calcula indicadores resumen para las tarjetas superiores del panel
            BigDecimal totalIngresos = BigDecimal.ZERO;
            for (Venta v : ventas) {
                if (v.getTotal() != null) {
                    totalIngresos = totalIngresos.add(v.getTotal());
                }
            }

            int pendientes = 0;
            int pagados = 0;
            int enviados = 0;
            List<Pedido> pedidosFiltrados = new ArrayList<>();

            for (Pedido p : todosLosPedidos) {
                if ("Pendiente".equalsIgnoreCase(p.getEstado())) {
                    pendientes++;
                } else if ("Pagado".equalsIgnoreCase(p.getEstado())) {
                    pagados++;
                } else if ("Enviado".equalsIgnoreCase(p.getEstado())) {
                    enviados++;
                }

                if (estadoFiltro == null || estadoFiltro.equalsIgnoreCase(p.getEstado())) {
                    pedidosFiltrados.add(p);
                }
            }

            // Si el admin solicitó ver el detalle de un pedido específico (?detalleId=X)
            if (detalleId > 0) {
                Pedido pedidoDetalle = pedidoDAO.buscarPorIdConDetalles(detalleId);
                if (pedidoDetalle != null) {
                    Map<Integer, Laptop> laptopsMap = new HashMap<>();
                    if (pedidoDetalle.getDetalles() != null) {
                        for (DetallePedido det : pedidoDetalle.getDetalles()) {
                            Laptop lap = laptopDAO.buscarPorId(det.getLaptopId());
                            if (lap != null) {
                                laptopsMap.put(lap.getId(), lap);
                            }
                        }
                    }
                    req.setAttribute("pedidoDetalle", pedidoDetalle);
                    req.setAttribute("laptopsMap", laptopsMap);
                } else {
                    req.setAttribute("mensajeError", "No se encontro el pedido con ID #" + detalleId + ".");
                }
            }

            req.setAttribute("pedidos", pedidosFiltrados);
            req.setAttribute("ventas", ventas);
            req.setAttribute("estadoFiltro", estadoFiltro != null ? estadoFiltro : "");
            req.setAttribute("totalIngresos", totalIngresos.setScale(2, RoundingMode.HALF_UP));
            req.setAttribute("totalVentas", ventas.size());
            req.setAttribute("totalPedidos", todosLosPedidos.size());
            req.setAttribute("pedidosPendientes", pendientes);
            req.setAttribute("pedidosPagados", pagados);
            req.setAttribute("pedidosEnviados", enviados);

        } catch (SQLException e) {
            req.setAttribute("mensajeError", "Error al cargar los pedidos y ventas desde la base de datos");
        }

        req.getRequestDispatcher(VISTA_VENTAS_PEDIDOS).forward(req, res);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {

        req.setCharacterEncoding("UTF-8");
        String accion = obtenerParametro(req, "accion");
        int pedidoId = parsearEntero(req.getParameter("pedidoId"));

        try {
            switch (accion.toLowerCase(Locale.ROOT)) {
                case "actualizarestado":
                case "cambiarestado":
                    procesarCambioEstado(req, pedidoId);
                    break;

                case "registrarpago":
                    procesarRegistroPagoManual(req, pedidoId);
                    break;

                default:
                    guardarFlash(req, "mensajeError", "Acción no reconocida.");
                    break;
            }
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                guardarFlash(req, "mensajeError", "Este pedido ya cuenta con una venta registrada.");
            } else {
                guardarFlash(req, "mensajeError", "Error de base de datos al procesar la operación.");
            }
        }

        String volverADetalle = obtenerParametro(req, "volverDetalle");
        if ("1".equals(volverADetalle) && pedidoId > 0) {
            res.sendRedirect(req.getContextPath() + "/admin/ventas-pedidos?detalleId=" + pedidoId);
        } else {
            res.sendRedirect(req.getContextPath() + "/admin/ventas-pedidos");
        }
    }

    private void procesarCambioEstado(HttpServletRequest req, int pedidoId) throws SQLException {
        if (pedidoId <= 0) {
            guardarFlash(req, "mensajeError", "ID de pedido inválido.");
            return;
        }

        String estadoNuevo = normalizarEstado(obtenerParametro(req, "estadoNuevo"));
        if (estadoNuevo == null) {
            guardarFlash(req, "mensajeError",
                    "Estado inválido. Valores permitidos: Pendiente, Pagado, Enviado, Entregado, Cancelado.");
            return;
        }

        Pedido pedidoActual = pedidoDAO.buscarPorIdConDetalles(pedidoId);
        if (pedidoActual == null) {
            guardarFlash(req, "mensajeError", "No se encontró el pedido #" + pedidoId + ".");
            return;
        }

        String estadoAnterior = pedidoActual.getEstado();
        if (estadoAnterior != null && estadoAnterior.equalsIgnoreCase(estadoNuevo)) {
            guardarFlash(req, "mensajeError", "El pedido #" + pedidoId + " ya se encuentra en estado " + estadoNuevo + ".");
            return;
        }

        if ("Cancelado".equalsIgnoreCase(estadoAnterior)) {
            guardarFlash(req, "mensajeError", "No se puede modificar un pedido que ya fue cancelado");
            return;
        }

        if ("Entregado".equalsIgnoreCase(estadoAnterior) && !"Entregado".equalsIgnoreCase(estadoNuevo)) {
            guardarFlash(req, "mensajeError", "Un pedido ya entregado no puede regresar a un estado anterior");
            return;
        }

        String comentario = obtenerParametro(req, "comentario");
        if (comentario.length() > 255) {
            guardarFlash(req, "mensajeError", "El comentario no puede superar los 255 caracteres");
            return;
        }
        if (comentario.isEmpty()) {
            comentario = "Estado actualizado a " + estadoNuevo + " por " + obtenerNombreAdmin(req);
        }

        boolean actualizado = pedidoDAO.actualizarEstado(pedidoId, estadoNuevo, comentario);
        if (!actualizado) {
            guardarFlash(req, "mensajeError", "No se pudo actualizar el estado del pedido #" + pedidoId + ".");
            return;
        }

        //Si el pedido se cancela, reintegra al inventario las unidades descontadas al crearlo
        if ("Cancelado".equalsIgnoreCase(estadoNuevo) && pedidoActual.getDetalles() != null) {
            restaurarStockPedido(pedidoActual.getDetalles());
        }

        guardarFlash(req, "mensajeExito",
                "Pedido #" + pedidoId + " actualizado de " + estadoAnterior + " a " + estadoNuevo + ".");
    }

    private void procesarRegistroPagoManual(HttpServletRequest req, int pedidoId) throws SQLException {
        if (pedidoId <= 0) {
            guardarFlash(req, "mensajeError", "ID de pedido inválido.");
            return;
        }

        String metodoPago = normalizarMetodoPago(obtenerParametro(req, "metodoPago"));
        if (metodoPago == null) {
            guardarFlash(req, "mensajeError",
                    "Método de pago inválido. Valores permitidos: Tarjeta, Transferencia, PayPal, Efectivo.");
            return;
        }

        Pedido pedido = pedidoDAO.buscarPorIdConDetalles(pedidoId);
        if (pedido == null) {
            guardarFlash(req, "mensajeError", "No se encontró el pedido #" + pedidoId + ".");
            return;
        }

        if (!"Pendiente".equalsIgnoreCase(pedido.getEstado())) {
            guardarFlash(req, "mensajeError",
                    "Solo se puede registrar pago a pedidos en estado Pendiente (actual: " + pedido.getEstado() + ").");
            return;
        }

        if (ventaDAO.buscarPorPedidoId(pedidoId) != null) {
            guardarFlash(req, "mensajeError", "El pedido #" + pedidoId + " ya tiene una venta registrada");
            return;
        }

        BigDecimal total = pedido.getTotal().setScale(2, RoundingMode.HALF_UP);
        BigDecimal subtotal = total.divide(FACTOR_IVA, 2, RoundingMode.HALF_UP);
        BigDecimal iva = total.subtract(subtotal).setScale(2, RoundingMode.HALF_UP);
        String folio = generarFolio(pedidoId);

        Venta venta = new Venta();
        venta.setPedidoId(pedidoId);
        venta.setFolio(folio);
        venta.setMetodoPago(metodoPago);
        venta.setSubtotal(subtotal);
        venta.setIva(iva);
        venta.setTotal(total);

        ventaDAO.registrarVenta(venta);
        pedidoDAO.actualizarEstado(
                pedidoId,
                "Pagado",
                "Pago registrado en panel admin via " + metodoPago + " (Folio: " + folio + ") por " + obtenerNombreAdmin(req)
        );

        guardarFlash(req, "mensajeExito",
                "Pago registrado para el pedido #" + pedidoId + " (Folio: " + folio + ").");
    }

    private void restaurarStockPedido(List<DetallePedido> detalles) throws SQLException {
        for (DetallePedido det : detalles) {
            Laptop laptop = laptopDAO.buscarPorId(det.getLaptopId());
            if (laptop != null) {
                int nuevoStock = laptop.getStock() + det.getCantidad();
                laptop.setStock(nuevoStock);
                if (nuevoStock > 0) {
                    laptop.setDisponible(true);
                }
                laptopDAO.actualizar(laptop);
            }
        }
    }

    private String generarFolio(int pedidoId) {
        String fecha = LocalDateTime.now().format(FORMATO_FECHA_FOLIO);
        String sufijo = UUID.randomUUID().toString().substring(0, 4).toUpperCase(Locale.ROOT);
        return String.format("VTA-%s-%05d-%s", fecha, pedidoId, sufijo);
    }

    private String normalizarEstado(String valor) {
        if (valor == null || valor.isEmpty()) {
            return null;
        }
        switch (valor.trim().toLowerCase(Locale.ROOT)) {
            case "pendiente":
                return "Pendiente";
            case "pagado":
                return "Pagado";
            case "enviado":
                return "Enviado";
            case "entregado":
                return "Entregado";
            case "cancelado":
                return "Cancelado";
            default:
                return null;
        }
    }

    private String normalizarMetodoPago(String valor) {
        if (valor == null || valor.isEmpty()) {
            return null;
        }
        switch (valor.trim().toLowerCase(Locale.ROOT)) {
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

    private String obtenerNombreAdmin(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session != null) {
            Object u = session.getAttribute("usuario");
            if (u instanceof Usuario) {
                return ((Usuario) u).getNombreCompleto();
            }
        }
        return "Administrador";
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
