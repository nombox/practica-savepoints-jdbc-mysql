/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package gimnasio.dao;

import gimnasio.modelo.ResultadoRecarga;
import gimnasio.modelo.Socio;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

/**
 *
 * @author sebastian.eduardo.va
 */
public interface SocioDAO extends DAO<Socio,Integer> {
    
    public void insertarListado(List<Socio> socios) throws SQLException;
    public void darDeBaja(int idSocio, String motivo) throws SQLException;
    public List<Integer> darDeBajaListado(List<Integer> ids, String motivo ) throws SQLException;
    public String inscribirConPago(int idSocio, int idActividad, boolean conTaquilla) throws SQLException;
    public List<Socio> sociosDeActividad(int idActividad) throws SQLException;
    public ResultadoRecarga recargarSaldo(int idSocio, BigDecimal importe) throws SQLException;
    
    
}
