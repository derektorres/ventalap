/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package interfaces;

import entities.Usuario;
import java.sql.SQLException;
import java.util.List;

/**
 *
 * @author torre
 */
public interface IUsuarioDAO {
    
    boolean registrar(Usuario usuario) throws SQLException;

    Usuario buscarPorCorreo(String correo) throws SQLException;

    Usuario buscarPorId(int id) throws SQLException;

    boolean existeCorreo(String correo) throws SQLException;

    List<Usuario> listarTodos() throws SQLException;
}
