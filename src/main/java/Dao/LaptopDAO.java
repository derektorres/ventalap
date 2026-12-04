/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package Dao;

import db.Conexion;
import entities.Laptop;
import interfaces.ILaptopDAO;
import java.math.BigDecimal;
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
public class LaptopDAO implements ILaptopDAO {
    
    @Override
    public List<Laptop> listarTodas() throws SQLException {
        List<Laptop> lista = new ArrayList<>();
        String sql = "SELECT * FROM laptops ORDER BY id DESC";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                lista.add(mapearLaptop(rs));
            }
        }
        return lista;
    }
    
    @Override
    public List<Laptop> listarDisponibles() throws SQLException {
        List<Laptop> lista = new ArrayList<>();
        String sql = "SELECT * FROM laptops WHERE disponible = 1 AND stock > 0 ORDER BY id DESC";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                lista.add(mapearLaptop(rs));
            }
        }
        return lista;
    }
    
    @Override
    public List<Laptop> buscarConFiltros(Integer categoriaId, String marca, String condicion,
                                         BigDecimal precioMax, String busqueda) throws SQLException {
        List<Laptop> lista = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT * FROM laptops WHERE disponible = 1");
        List<Object> parametros = new ArrayList<>();

        if (categoriaId != null && categoriaId > 0) {
            sql.append(" AND categoria_id = ?");
            parametros.add(categoriaId);
        }
        if (marca != null && !marca.trim().isEmpty()) {
            sql.append(" AND marca LIKE ?");
            parametros.add("%" + marca.trim() + "%");
        }
        if (condicion != null && !condicion.trim().isEmpty()) {
            sql.append(" AND condicion = ?");
            parametros.add(condicion.trim());
        }
        if (precioMax != null) {
            sql.append(" AND precio <= ?");
            parametros.add(precioMax);
        }
        if (busqueda != null && !busqueda.trim().isEmpty()) {
            sql.append(" AND (marca LIKE ? OR modelo LIKE ? OR procesador LIKE ? OR descripcion LIKE ?)");
            String patron = "%" + busqueda.trim() + "%";
            parametros.add(patron);
            parametros.add(patron);
            parametros.add(patron);
            parametros.add(patron);
        }

        sql.append(" ORDER BY id DESC");

        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            for (int i = 0; i < parametros.size(); i++) {
                ps.setObject(i + 1, parametros.get(i));
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapearLaptop(rs));
                }
            }
        }
        return lista;
    }
    
    @Override
    public Laptop buscarPorId(int id) throws SQLException {
        String sql = "SELECT * FROM laptops WHERE id = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapearLaptop(rs);
                }
            }
        }
        return null;
    }
    
    @Override
    public boolean insertar(Laptop laptop) throws SQLException {
        String sql = "INSERT INTO laptops (categoria_id, marca, modelo, procesador, ram_gb, almacenamiento_gb, "
                   + "pantalla_pulgadas, condicion, incluye_mochila, descripcion, precio, stock, imagen_url, fecha_ingreso, disponible) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, laptop.getCategoriaId());
            ps.setString(2, laptop.getMarca());
            ps.setString(3, laptop.getModelo());
            ps.setString(4, laptop.getProcesador());
            ps.setInt(5, laptop.getRamGb());
            ps.setInt(6, laptop.getAlmacenamientoGb());
            ps.setDouble(7, laptop.getPantallaPulgadas());
            ps.setString(8, laptop.getCondicion());
            ps.setBoolean(9, laptop.isIncluyeMochila());
            ps.setString(10, laptop.getDescripcion());
            ps.setBigDecimal(11, laptop.getPrecio());
            ps.setInt(12, laptop.getStock());
            ps.setString(13, laptop.getImagenUrl());

            long tiempo = (laptop.getFechaIngreso() != null)
                    ? laptop.getFechaIngreso().getTime()
                    : System.currentTimeMillis();
            ps.setDate(14, new java.sql.Date(tiempo));
            ps.setBoolean(15, laptop.isDisponible());

            return ps.executeUpdate() > 0;
        }
    }
    
    @Override
    public boolean actualizar(Laptop laptop) throws SQLException {
        String sql = "UPDATE laptops SET categoria_id = ?, marca = ?, modelo = ?, procesador = ?, ram_gb = ?, "
                   + "almacenamiento_gb = ?, pantalla_pulgadas = ?, condicion = ?, incluye_mochila = ?, "
                   + "descripcion = ?, precio = ?, stock = ?, imagen_url = ?, disponible = ? WHERE id = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, laptop.getCategoriaId());
            ps.setString(2, laptop.getMarca());
            ps.setString(3, laptop.getModelo());
            ps.setString(4, laptop.getProcesador());
            ps.setInt(5, laptop.getRamGb());
            ps.setInt(6, laptop.getAlmacenamientoGb());
            ps.setDouble(7, laptop.getPantallaPulgadas());
            ps.setString(8, laptop.getCondicion());
            ps.setBoolean(9, laptop.isIncluyeMochila());
            ps.setString(10, laptop.getDescripcion());
            ps.setBigDecimal(11, laptop.getPrecio());
            ps.setInt(12, laptop.getStock());
            ps.setString(13, laptop.getImagenUrl());
            ps.setBoolean(14, laptop.isDisponible());
            ps.setInt(15, laptop.getId());

            return ps.executeUpdate() > 0;
        }
    }
    
    @Override
    public boolean eliminar(int id) throws SQLException {
        String sql = "DELETE FROM laptops WHERE id = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }
    //metodo auxiliar
    private Laptop mapearLaptop(ResultSet rs) throws SQLException {
        Laptop l = new Laptop();
        l.setId(rs.getInt("id"));
        l.setCategoriaId(rs.getInt("categoria_id"));
        l.setMarca(rs.getString("marca"));
        l.setModelo(rs.getString("modelo"));
        l.setProcesador(rs.getString("procesador"));
        l.setRamGb(rs.getInt("ram_gb"));
        l.setAlmacenamientoGb(rs.getInt("almacenamiento_gb"));
        l.setPantallaPulgadas(rs.getDouble("pantalla_pulgadas"));
        l.setCondicion(rs.getString("condicion"));
        l.setIncluyeMochila(rs.getBoolean("incluye_mochila"));
        l.setDescripcion(rs.getString("descripcion"));
        l.setPrecio(rs.getBigDecimal("precio"));
        l.setStock(rs.getInt("stock"));
        l.setImagenUrl(rs.getString("imagen_url"));
        l.setFechaIngreso(rs.getDate("fecha_ingreso"));
        l.setDisponible(rs.getBoolean("disponible"));
        return l;
    }
    
    
}
