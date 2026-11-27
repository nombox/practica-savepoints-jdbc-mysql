/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package gimnasio.dao;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 *
 * @author sebastian.eduardo.va
 */
public interface DAO <T,K> {
    public void insertar(T t) throws SQLException;
    public void actualizar(T t) throws SQLException;
    public void eliminar(K id) throws SQLException;
    public Optional<T> buscarPorId(K id) throws SQLException;
    public List<T> listarTodos() throws SQLException;
}
