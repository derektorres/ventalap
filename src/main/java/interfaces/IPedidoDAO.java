/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package interfaces;

import entities.Pedido;
import java.sql.SQLException;
import java.util.List;

/**
 *
 * @author torre
 */
public interface IPedidoDAO {
    
    int crearPedidoTransaccional(Pedido pedido) throws SQLException;

    List<Pedido> listarTodos() throws SQLException;

    List<Pedido> listarPorUsuario(int usuarioId) throws SQLException;

    Pedido buscarPorIdConDetalles(int pedidoId) throws SQLException;

    boolean actualizarEstado(int pedidoId, String estadoNuevo, String comentario) throws SQLException;
}
