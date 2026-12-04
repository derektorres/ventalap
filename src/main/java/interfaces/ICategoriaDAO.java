/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package interfaces;

import entities.Categoria;
import java.sql.SQLException;
import java.util.List;

/**
 *
 * @author torre
 */
public interface ICategoriaDAO {
    
    List<Categoria> listarTodas() throws SQLException;

    List<Categoria> listarActivas() throws SQLException;

    Categoria buscarPorId(int id) throws SQLException;

    boolean insertar(Categoria categoria) throws SQLException;

    boolean actualizar(Categoria categoria) throws SQLException;

    boolean cambiarEstado(int id, boolean activa) throws SQLException;

    boolean eliminar(int id) throws SQLException;
}
