/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package interfaces;

import entities.Venta;
import java.sql.SQLException;
import java.util.List;

/**
 *
 * @author torre
 */
public interface IVentaDAO {
    
    boolean registrarVenta(Venta venta) throws SQLException;

    Venta buscarPorPedidoId(int pedidoId) throws SQLException;

    Venta buscarPorFolio(String folio) throws SQLException;

    List<Venta> listarTodas() throws SQLException;
}
