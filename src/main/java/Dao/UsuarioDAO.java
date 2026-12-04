/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package Dao;

import db.Conexion;
import entities.Rol;
import entities.Usuario;
import interfaces.IUsuarioDAO;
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
public class UsuarioDAO implements IUsuarioDAO {
    
    @Override
    public boolean registrar(Usuario usuario) throws SQLException {
        String sql = "INSERT INTO usuarios (rol_id, nombre_completo, correo, password_hash, telefono, fecha_nacimiento, activo) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, usuario.getRolId() > 0 ? usuario.getRolId() : 2);
            ps.setString(2, usuario.getNombreCompleto());
            ps.setString(3, usuario.getCorreo());
            ps.setString(4, usuario.getPasswordHash());
            ps.setString(5, usuario.getTelefono());

            if (usuario.getFechaNacimiento() != null) {
                ps.setDate(6, new java.sql.Date(usuario.getFechaNacimiento().getTime()));
            } else {
                ps.setNull(6, java.sql.Types.DATE);
            }

            ps.setBoolean(7, usuario.isActivo());
            return ps.executeUpdate() > 0;
        }
    }
    
    @Override
    public Usuario buscarPorCorreo(String correo) throws SQLException {
        String sql = "SELECT u.*, r.nombre AS rol_nombre, r.descripcion AS rol_descripcion "
                   + "FROM usuarios u INNER JOIN roles r ON u.rol_id = r.id "
                   + "WHERE u.correo = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, correo);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapearUsuario(rs);
                }
            }
        }
        return null;
    }
    
    @Override
    public Usuario buscarPorId(int id) throws SQLException {
        String sql = "SELECT u.*, r.nombre AS rol_nombre, r.descripcion AS rol_descripcion "
                   + "FROM usuarios u INNER JOIN roles r ON u.rol_id = r.id "
                   + "WHERE u.id = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapearUsuario(rs);
                }
            }
        }
        return null;
    }
    
    @Override
    public boolean existeCorreo(String correo) throws SQLException {
        String sql = "SELECT 1 FROM usuarios WHERE correo = ? LIMIT 1";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, correo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }
    
    @Override
    public List<Usuario> listarTodos() throws SQLException {
        List<Usuario> lista = new ArrayList<>();
        String sql = "SELECT u.*, r.nombre AS rol_nombre, r.descripcion AS rol_descripcion "
                   + "FROM usuarios u INNER JOIN roles r ON u.rol_id = r.id "
                   + "ORDER BY u.id DESC";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                lista.add(mapearUsuario(rs));
            }
        }
        return lista;
    }
    
    //metodo auxiliar
    private Usuario mapearUsuario(ResultSet rs) throws SQLException {
        Usuario u = new Usuario();
        u.setId(rs.getInt("id"));
        u.setRolId(rs.getInt("rol_id"));
        u.setNombreCompleto(rs.getString("nombre_completo"));
        u.setCorreo(rs.getString("correo"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setTelefono(rs.getString("telefono"));
        u.setFechaNacimiento(rs.getDate("fecha_nacimiento"));
        u.setActivo(rs.getBoolean("activo"));
        u.setFechaRegistro(rs.getTimestamp("fecha_registro"));

        Rol rol = new Rol();
        rol.setId(rs.getInt("rol_id"));
        rol.setNombre(rs.getString("rol_nombre"));
        rol.setDescripcion(rs.getString("rol_descripcion"));
        u.setRol(rol);

        return u;
    }
}
