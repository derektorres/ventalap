/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package Dao;

import db.Conexion;
import entities.Venta;
import interfaces.IVentaDAO;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
/**
 *
 * @author torre
 */
public class VentaDAO implements IVentaDAO {
    
    @Override
    public boolean registrarVenta(Venta venta) throws SQLException {
        String sql = "INSERT INTO ventas (pedido_id, folio, metodo_pago, subtotal, iva, total) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, venta.getPedidoId());
            ps.setString(2, venta.getFolio());
            ps.setString(3, venta.getMetodoPago());
            ps.setBigDecimal(4, venta.getSubtotal());
            ps.setBigDecimal(5, venta.getIva());
            ps.setBigDecimal(6, venta.getTotal());
            return ps.executeUpdate() > 0;
        }
    }
    
    @Override
    public Venta buscarPorPedidoId(int pedidoId) throws SQLException {
        String sql = "SELECT * FROM ventas WHERE pedido_id = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, pedidoId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapearVenta(rs);
                }
            }
        }
        return null;
    }
    
    @Override
    public Venta buscarPorFolio(String folio) throws SQLException {
        String sql = "SELECT * FROM ventas WHERE folio = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, folio);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapearVenta(rs);
                }
            }
        }
        return null;
    }
    
    @Override
    public List<Venta> listarTodas() throws SQLException {
        List<Venta> lista = new ArrayList<>();
        String sql = "SELECT * FROM ventas ORDER BY fecha_venta DESC";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                lista.add(mapearVenta(rs));
            }
        }
        return lista;
    }
    
    //metodo auxiliar
    private Venta mapearVenta(ResultSet rs) throws SQLException {
        Venta v = new Venta();
        v.setId(rs.getInt("id"));
        v.setPedidoId(rs.getInt("pedido_id"));
        v.setFolio(rs.getString("folio"));
        v.setMetodoPago(rs.getString("metodo_pago"));
        v.setSubtotal(rs.getBigDecimal("subtotal"));
        v.setIva(rs.getBigDecimal("iva"));
        v.setTotal(rs.getBigDecimal("total"));
        v.setFechaVenta(rs.getTimestamp("fecha_venta"));
        return v;
    }
    
}
