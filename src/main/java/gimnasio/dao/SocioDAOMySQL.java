/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package gimnasio.dao;

import com.mysql.cj.protocol.Resultset;
import gimnasio.modelo.Socio;
import gimnasio.util.ConexionBD;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 *
 * @author sebastian.eduardo.va
 */
public class SocioDAOMySQL implements SocioDAO{

    @Override
    public void insertarListado(List<Socio> socios) throws SQLException {
        
        
        throw new UnsupportedOperationException("Not supported yet."); // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/GeneratedMethodBody
    }

    @Override
    public void darDeBaja(int idSocio, String motivo) throws SQLException {
        throw new UnsupportedOperationException("Not supported yet."); // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/GeneratedMethodBody
    }

    @Override
    public void darDeBajaListado(List<Integer> ids, String motivo) throws SQLException {
        throw new UnsupportedOperationException("Not supported yet."); // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/GeneratedMethodBody
    }

    @Override
    public void inscribirConPago(int idSocio, int idActividad, boolean conTaquilla) throws SQLException {
        throw new UnsupportedOperationException("Not supported yet."); // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/GeneratedMethodBody
    }

    @Override
    public void sociosDeActividad(int idActividad) throws SQLException {
        throw new UnsupportedOperationException("Not supported yet."); // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/GeneratedMethodBody
    }

    @Override
    public void recargarSaldo(int idSocio, BigDecimal importe) throws SQLException {
        throw new UnsupportedOperationException("Not supported yet."); // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/GeneratedMethodBody
    }

    @Override
    public void insertar(Socio t) throws SQLException {
        String sql ="INSERT into socio(dni, nombre, email, fecha_alta, saldo)"
                + "values(?,?,?,?,?)";
        
        try(Connection con = ConexionBD.getConnection();
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)){
            
            ps.setString(1, t.getDni());
            ps.setString(2, t.getNombre());
            ps.setString(3,t.getEmail());
            ps.setObject(4, LocalDate.now());
            ps.setBigDecimal(5, t.getSaldo());
            
            ps.executeUpdate();
            try(ResultSet rs = ps.getGeneratedKeys()){
                rs.next();
                t.setId(rs.getInt(1));
            }
        }
        
        throw new UnsupportedOperationException("Not supported yet."); // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/GeneratedMethodBody
    }

    @Override
    public void actualizar(Socio t) throws SQLException {
        String sql = "Update Socio set dni = ?, nombre =?, email =?,fecha_alta, saldo =? where id=?";
        try(Connection con = ConexionBD.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)){
            ps.setString(1, t.getDni());
            ps.setString(2, t.getNombre());
            ps.setString(3,t.getEmail());
            ps.setObject(4, LocalDate.now());
            ps.setBigDecimal(5, t.getSaldo());
            ps.setInt(6, t.getId());
            
            ps.executeUpdate();
            
        }
    }

    @Override
    public void eliminar(Integer id) throws SQLException {
        String sql = "delete from socio where id =  ?";
        try(Connection con = ConexionBD.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)){

            ps.setInt(1, id);
            
            ps.executeUpdate();
            
        }        
    }

    @Override
    public Optional<Socio> buscarPorId(Integer id) throws SQLException {
        String sql = "Select * from socio where id = ?";
        
        try(Connection con = ConexionBD.getConnection();
            PreparedStatement ps = con.prepareStatement(sql)){
            ps.setInt(1, id);
           
            try(ResultSet rs = ps.executeQuery()){
                return rs.next() ? Optional.of(mapear(rs)): Optional.empty();
                    
            }
        }
    }

    @Override
    public List<Socio> listarTodos() throws SQLException {
        String sql = "Select * from socio where id = ?";
        List<Socio> socios = new ArrayList<>();
        try(Connection con = ConexionBD.getConnection();
            PreparedStatement ps = con.prepareStatement(sql)){
 
            try(ResultSet rs = ps.executeQuery()){
                while (rs.next()){
                socios.add(mapear(rs));
                }
            } 
        }
      return socios;
    }
    
    private Socio mapear(ResultSet rs) throws SQLException {
    return new Socio(rs.getInt("id"),
            rs.getString("dni"),
            rs.getString("nombre"),
            rs.getString("email"),
            rs.getObject("fecha_alta", LocalDate.class),
            rs.getBigDecimal("saldo"));
    }
    
}
