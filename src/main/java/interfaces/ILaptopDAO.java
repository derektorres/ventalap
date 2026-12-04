/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package interfaces;

import entities.Laptop;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

/**
 *
 * @author torre
 */
public interface ILaptopDAO {
    
    List<Laptop> listarTodas() throws SQLException;

    List<Laptop> listarDisponibles() throws SQLException;

    List<Laptop> buscarConFiltros(Integer categoriaId, String marca, String condicion,
                                  BigDecimal precioMax, String busqueda) throws SQLException;

    Laptop buscarPorId(int id) throws SQLException;

    boolean insertar(Laptop laptop) throws SQLException;

    boolean actualizar(Laptop laptop) throws SQLException;

    boolean eliminar(int id) throws SQLException;
}
