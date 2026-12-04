/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package Dao;

import db.Conexion;
import entities.DetallePedido;
import entities.HistorialPedido;
import entities.Pedido;
import entities.Usuario;
import entities.Venta;
import interfaces.IPedidoDAO;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
/**
 *
 * @author torre
 */
public class PedidoDAO implements IPedidoDAO {
    
    @Override
    public int crearPedidoTransaccional(Pedido pedido) throws SQLException {
        String sqlPedido = "INSERT INTO pedidos (usuario_id, direccion_envio, total, estado) VALUES (?, ?, ?, ?)";
        String sqlDetalle = "INSERT INTO detalle_pedidos (pedido_id, laptop_id, cantidad, precio_unitario, subtotal) VALUES (?, ?, ?, ?, ?)";
        String sqlStock = "UPDATE laptops SET stock = stock - ? WHERE id = ? AND stock >= ? AND disponible = 1";
        String sqlAgotado = "UPDATE laptops SET disponible = 0 WHERE id = ? AND stock = 0";
        String sqlHistorial = "INSERT INTO historial_pedidos (pedido_id, estado_anterior, estado_nuevo, comentario) VALUES (?, ?, ?, ?)";

        Connection conn = null;
        try {
            conn = Conexion.getConnection();
            conn.setAutoCommit(false);

            //Insertar encabezado del pedido
            int pedidoId;
            try (PreparedStatement psPedido = conn.prepareStatement(sqlPedido, Statement.RETURN_GENERATED_KEYS)) {
                psPedido.setInt(1, pedido.getUsuarioId());
                psPedido.setString(2, pedido.getDireccionEnvio());
                psPedido.setBigDecimal(3, pedido.getTotal());
                psPedido.setString(4, pedido.getEstado() != null ? pedido.getEstado() : "PENDIENTE");
                psPedido.executeUpdate();

                try (ResultSet rsKeys = psPedido.getGeneratedKeys()) {
                    if (!rsKeys.next()) {
                        throw new SQLException("No se pudo obtener el ID generado para el pedido.");
                    }
                    pedidoId = rsKeys.getInt(1);
                }
            }

            //Insertar detalles y descontar stock de cada laptop
            try (PreparedStatement psDetalle = conn.prepareStatement(sqlDetalle);
                 PreparedStatement psStock = conn.prepareStatement(sqlStock);
                 PreparedStatement psAgotado = conn.prepareStatement(sqlAgotado)) {

                for (DetallePedido det : pedido.getDetalles()) {
                    psStock.setInt(1, det.getCantidad());
                    psStock.setInt(2, det.getLaptopId());
                    psStock.setInt(3, det.getCantidad());
                    if (psStock.executeUpdate() == 0) {
                        throw new SQLException("Stock insuficiente o equipo no disponible (ID: " + det.getLaptopId() + ")");
                    }

                    psAgotado.setInt(1, det.getLaptopId());
                    psAgotado.executeUpdate();

                    psDetalle.setInt(1, pedidoId);
                    psDetalle.setInt(2, det.getLaptopId());
                    psDetalle.setInt(3, det.getCantidad());
                    psDetalle.setBigDecimal(4, det.getPrecioUnitario());
                    psDetalle.setBigDecimal(5, det.getSubtotal());
                    psDetalle.executeUpdate();
                }
            }

            //Registrar movimiento inicial en historial_pedidos
            try (PreparedStatement psHist = conn.prepareStatement(sqlHistorial)) {
                psHist.setInt(1, pedidoId);
                psHist.setNull(2, java.sql.Types.VARCHAR);
                psHist.setString(3, pedido.getEstado() != null ? pedido.getEstado() : "PENDIENTE");
                psHist.setString(4, "Pedido generado desde la tienda en línea");
                psHist.executeUpdate();
            }

            conn.commit();
            return pedidoId;

        } catch (SQLException e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ex) {
                    e.addSuppressed(ex);
                }
            }
            throw e;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException ignored) {
                }
            }
        }
    }
    
    @Override
    public List<Pedido> listarTodos() throws SQLException {
        List<Pedido> lista = new ArrayList<>();
        String sql = "SELECT p.*, u.nombre_completo, u.correo, u.telefono, "
                   + "v.id AS venta_id, v.folio, v.metodo_pago, v.subtotal AS v_subtotal, v.iva AS v_iva, v.total AS v_total, v.fecha_venta "
                   + "FROM pedidos p "
                   + "INNER JOIN usuarios u ON p.usuario_id = u.id "
                   + "LEFT JOIN ventas v ON p.id = v.pedido_id "
                   + "ORDER BY p.fecha_pedido DESC";

        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Pedido p = mapearPedidoBase(rs);

                Usuario u = new Usuario();
                u.setId(rs.getInt("usuario_id"));
                u.setNombreCompleto(rs.getString("nombre_completo"));
                u.setCorreo(rs.getString("correo"));
                u.setTelefono(rs.getString("telefono"));
                p.setUsuario(u);

                mapearVentaSiExiste(rs, p);
                lista.add(p);
            }
        }
        return lista;
    }
    
    @Override
    public List<Pedido> listarPorUsuario(int usuarioId) throws SQLException {
        List<Pedido> lista = new ArrayList<>();
        String sql = "SELECT p.*, "
                   + "v.id AS venta_id, v.folio, v.metodo_pago, v.subtotal AS v_subtotal, v.iva AS v_iva, v.total AS v_total, v.fecha_venta "
                   + "FROM pedidos p "
                   + "LEFT JOIN ventas v ON p.id = v.pedido_id "
                   + "WHERE p.usuario_id = ? "
                   + "ORDER BY p.fecha_pedido DESC";

        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, usuarioId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Pedido p = mapearPedidoBase(rs);
                    mapearVentaSiExiste(rs, p);
                    p.setDetalles(obtenerDetallesPorPedido(conn, p.getId()));
                    p.setHistorial(obtenerHistorialPorPedido(conn, p.getId()));
                    lista.add(p);
                }
            }
        }
        return lista;
    }
    
    @Override
    public Pedido buscarPorIdConDetalles(int pedidoId) throws SQLException {
        String sql = "SELECT p.*, u.nombre_completo, u.correo, u.telefono, "
                   + "v.id AS venta_id, v.folio, v.metodo_pago, v.subtotal AS v_subtotal, v.iva AS v_iva, v.total AS v_total, v.fecha_venta "
                   + "FROM pedidos p "
                   + "INNER JOIN usuarios u ON p.usuario_id = u.id "
                   + "LEFT JOIN ventas v ON p.id = v.pedido_id "
                   + "WHERE p.id = ?";

        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, pedidoId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Pedido p = mapearPedidoBase(rs);

                    Usuario u = new Usuario();
                    u.setId(rs.getInt("usuario_id"));
                    u.setNombreCompleto(rs.getString("nombre_completo"));
                    u.setCorreo(rs.getString("correo"));
                    u.setTelefono(rs.getString("telefono"));
                    p.setUsuario(u);

                    mapearVentaSiExiste(rs, p);
                    p.setDetalles(obtenerDetallesPorPedido(conn, pedidoId));
                    p.setHistorial(obtenerHistorialPorPedido(conn, pedidoId));
                    return p;
                }
            }
        }
        return null;
    }
    
    @Override
    public boolean actualizarEstado(int pedidoId, String estadoNuevo, String comentario) throws SQLException {
        String sqlActual = "SELECT estado FROM pedidos WHERE id = ? FOR UPDATE";
        String sqlUpdate = "UPDATE pedidos SET estado = ? WHERE id = ?";
        String sqlHistorial = "INSERT INTO historial_pedidos (pedido_id, estado_anterior, estado_nuevo, comentario) VALUES (?, ?, ?, ?)";

        Connection conn = null;
        try {
            conn = Conexion.getConnection();
            conn.setAutoCommit(false);

            String estadoAnterior;
            try (PreparedStatement psActual = conn.prepareStatement(sqlActual)) {
                psActual.setInt(1, pedidoId);
                try (ResultSet rs = psActual.executeQuery()) {
                    if (!rs.next()) {
                        conn.rollback();
                        return false;
                    }
                    estadoAnterior = rs.getString("estado");
                }
            }

            try (PreparedStatement psUpdate = conn.prepareStatement(sqlUpdate)) {
                psUpdate.setString(1, estadoNuevo);
                psUpdate.setInt(2, pedidoId);
                psUpdate.executeUpdate();
            }

            try (PreparedStatement psHist = conn.prepareStatement(sqlHistorial)) {
                psHist.setInt(1, pedidoId);
                psHist.setString(2, estadoAnterior);
                psHist.setString(3, estadoNuevo);
                psHist.setString(4, comentario);
                psHist.executeUpdate();
            }

            conn.commit();
            return true;

        } catch (SQLException e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ex) {
                    e.addSuppressed(ex);
                }
            }
            throw e;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException ignored) {
                }
            }
        }
    }
    //metodo auxiliar
    private List<DetallePedido> obtenerDetallesPorPedido(Connection conn, int pedidoId) throws SQLException {
        List<DetallePedido> detalles = new ArrayList<>();
        String sql = "SELECT * FROM detalle_pedidos WHERE pedido_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, pedidoId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DetallePedido d = new DetallePedido();
                    d.setId(rs.getInt("id"));
                    d.setPedidoId(rs.getInt("pedido_id"));
                    d.setLaptopId(rs.getInt("laptop_id"));
                    d.setCantidad(rs.getInt("cantidad"));
                    d.setPrecioUnitario(rs.getBigDecimal("precio_unitario"));
                    d.setSubtotal(rs.getBigDecimal("subtotal"));
                    detalles.add(d);
                }
            }
        }
        return detalles;
    }
    //metodo auxiliar
    private List<HistorialPedido> obtenerHistorialPorPedido(Connection conn, int pedidoId) throws SQLException {
        List<HistorialPedido> historial = new ArrayList<>();
        String sql = "SELECT * FROM historial_pedidos WHERE pedido_id = ? ORDER BY fecha_cambio ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, pedidoId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    HistorialPedido h = new HistorialPedido();
                    h.setId(rs.getInt("id"));
                    h.setPedidoId(rs.getInt("pedido_id"));
                    h.setEstadoAnterior(rs.getString("estado_anterior"));
                    h.setEstadoNuevo(rs.getString("estado_nuevo"));
                    h.setComentario(rs.getString("comentario"));
                    h.setFechaCambio(rs.getTimestamp("fecha_cambio"));
                    historial.add(h);
                }
            }
        }
        return historial;
    }
    //metodo auxiliar
    private Pedido mapearPedidoBase(ResultSet rs) throws SQLException {
        Pedido p = new Pedido();
        p.setId(rs.getInt("id"));
        p.setUsuarioId(rs.getInt("usuario_id"));
        p.setFechaPedido(rs.getTimestamp("fecha_pedido"));
        p.setDireccionEnvio(rs.getString("direccion_envio"));
        p.setTotal(rs.getBigDecimal("total"));
        p.setEstado(rs.getString("estado"));
        return p;
    }
    //metodo auxiliar
    private void mapearVentaSiExiste(ResultSet rs, Pedido p) throws SQLException {
        int ventaId = rs.getInt("venta_id");
        if (ventaId > 0) {
            Venta v = new Venta();
            v.setId(ventaId);
            v.setPedidoId(p.getId());
            v.setFolio(rs.getString("folio"));
            v.setMetodoPago(rs.getString("metodo_pago"));
            v.setSubtotal(rs.getBigDecimal("v_subtotal"));
            v.setIva(rs.getBigDecimal("v_iva"));
            v.setTotal(rs.getBigDecimal("v_total"));
            v.setFechaVenta(rs.getTimestamp("fecha_venta"));
            p.setVenta(v);
        }
    }
    
}
