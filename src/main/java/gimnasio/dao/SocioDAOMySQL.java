/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package gimnasio.dao;

import com.mysql.cj.protocol.Resultset;
import gimnasio.modelo.ResultadoRecarga;
import gimnasio.modelo.Socio;
import gimnasio.util.ConexionBD;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Savepoint;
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
        String sql = "INSERT into socio(dni, nombre, email, fecha_alta, saldo)"
                + "values(?,?,?,?,?)";
        try (Connection con = ConexionBD.getConnection(); PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            for (Socio t : socios) {
                ps.setString(1, t.getDni());
                ps.setString(2, t.getNombre());
                ps.setString(3, t.getEmail());
                ps.setObject(4, LocalDate.now());
                ps.setBigDecimal(5, t.getSaldo());
                ps.addBatch();
            }
            ps.executeBatch();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                int i = 0;
                while (rs.next()) {
                    socios.get(i++).setId(rs.getInt(1));
                }
            }
        }
    }

    @Override
    public void darDeBaja(int idSocio, String motivo) throws SQLException {
        String sqlCopiar = "insert into socio_baja(id, dni, nombre, email, fecha_alta, saldo,fecha_baja, motivo)"
                + "select id, dni, nombre, email, fecha_alta,saldo,?,? from socio where id = ?";

        String sqlBorrar = "delete from socio where id = ?";

        try (Connection con = ConexionBD.getConnection()) {
            con.setAutoCommit(false);

            try (PreparedStatement copiar = con.prepareStatement(sqlCopiar);
                    PreparedStatement borrar = con.prepareStatement(sqlBorrar)) {
                
                //1. Copiar el socio a socio_baja
                copiar.setObject(1, LocalDate.now());
                copiar.setString(2, motivo);
                copiar.setInt(3, idSocio);

                if (copiar.executeUpdate() != 1) {
                    throw new SQLException("El socio " + idSocio + " no existe");
                }
                //2. Borrar al socio
                borrar.setInt(1, idSocio);
                if (borrar.executeUpdate() != 1) {
                    throw new SQLException("Descartada inserción del socio por no poder borrar");
                }
                
            //3. realizar el commit solo si todo fue bien
            con.commit();
            
            }catch(SQLException ex){
                // Deshace tanto el INSERT como cualquier cambio parcial ante cualquier fallo
                con.rollback();
                throw ex;
            }
            finally {
                con.setAutoCommit(true);
            }
        }
    }

    @Override
    public List<Integer> darDeBajaListado(List<Integer> ids, String motivo) throws SQLException {
        String sqlCopiar = "insert into socio_baja( id, dni, nombre, email, fecha_alta, saldo,fecha_baja, motivo) "
                + "select id, dni, nombre, email, fecha_alta,saldo,?,? from socio where id = ?";

        String sqlBorrar = "delete from socio where id = ?";

        List<Integer> idsFallidos = new ArrayList<>();

        try (Connection con = ConexionBD.getConnection()) {
            con.setAutoCommit(false);

            try (PreparedStatement copiar = con.prepareStatement(sqlCopiar); PreparedStatement borrar = con.prepareStatement(sqlBorrar)) {

                for (Integer idSocio : ids) {
                    Savepoint sv = con.setSavepoint();
                    try{
                     //1. Copiar el socio a socio_baja
                    copiar.setObject(1, LocalDate.now());
                    copiar.setString(2, motivo);
                    copiar.setInt(3, idSocio);

                    if (copiar.executeUpdate() != 1) {
                        throw new SQLException("El socio " + idSocio + " no existe");
                    }
                    //2. Borrar al socio
                    borrar.setInt(1, idSocio);
                    if (borrar.executeUpdate() != 1) {
                        throw new SQLException("Descartada inserción del socio por no poder borrar");
                    }                   
                    }catch(SQLException ex){
                        con.rollback(sv);
                        idsFallidos.add(idSocio);
                    }

                }

                //3. realizar el commit solo si todo fue bien
                con.commit();

            } catch (SQLException ex) {
                // Deshace tanto el INSERT como cualquier cambio parcial ante cualquier fallo
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(true);
            }
        }

        return idsFallidos;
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
        String sql = "delete from socio where id = ?";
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
        String sql = "Select * from socio";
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

    @Override
    public String inscribirConPago(int idSocio, int idActividad, boolean conTaquilla) throws SQLException {
        String respuesta = "";
        /* CONSULTAS SQL PARA LOS PREPAREDSTATEMENT */
        
        // 1. Fase de inscripción (obligatoria)
        String sqlBuscarActividad = "SELECT cuota, plazas_libres, requiere_taquilla FROM actividad WHERE id = ?";
        String sqlInscripcion = "INSERT INTO inscripcion (id_socio, id_actividad, fecha, estado) VALUES (?, ?, ?, ?)";
        String sqlActividades = "UPDATE actividad SET plazas_libres = plazas_libres - 1 WHERE id = ?";

        // 2. Fase de cobro de cuota
        String sqlRestarSaldo = "UPDATE socio SET saldo = saldo - ? WHERE id = ?";
        String sqlRecibo = "INSERT INTO recibo (id_socio, id_actividad, concepto, importe, fecha) VALUES (?, ?, ?, ?, ?)";
        String sqlInscripcionPagada = "UPDATE inscripcion SET estado = 'PAGADA' WHERE id_socio = ? AND id_actividad = ?";

        // 3. Fase de taquilla
        String sqlTaquillaNum = "SELECT numero FROM taquilla WHERE id_socio IS NULL ORDER BY numero ASC LIMIT 1";
        String sqlSocioTaquilla = "UPDATE taquilla SET id_socio = ? WHERE numero = ?";
        
        //Variables de ResultSet buscarActividad
        BigDecimal cuotaActividad;
        Integer plazasLibres;
        boolean requiereTaquilla;
        
        
        try (Connection con = ConexionBD.getConnection()) {
            con.setAutoCommit(false);

            try (PreparedStatement psBuscarActividad = con.prepareStatement(sqlBuscarActividad);
                    PreparedStatement psInscripcion = con.prepareStatement(sqlInscripcion);
                    PreparedStatement psActividades = con.prepareStatement(sqlActividades);
                    PreparedStatement psRestarSaldo = con.prepareStatement(sqlRestarSaldo);
                    PreparedStatement psRecibo = con.prepareStatement(sqlRecibo);
                    PreparedStatement psInscripcionPagada = con.prepareStatement(sqlInscripcionPagada);
                    PreparedStatement psTaquillaNum = con.prepareStatement(sqlTaquillaNum);
                    PreparedStatement psSocioTaquilla = con.prepareStatement(sqlSocioTaquilla)) {

                //1 INSCRIPCION
                //Verificar que existe la actividad
                //SELECT cuota, plazas_libres, requiere_taquilla FROM actividad WHERE id = ?
                psBuscarActividad.setInt(1, idActividad);
                //Si la actividad no existe
                try (ResultSet rs = psBuscarActividad.executeQuery()) {
                    if (!rs.next()) {
                        throw new SQLException("La actividad "+idActividad+" no existe");
                    } else {
                        cuotaActividad = rs.getBigDecimal("cuota");
                        plazasLibres = rs.getInt("plazas_libres");
                        requiereTaquilla = rs.getBoolean("requiere_taquilla");

                        if (plazasLibres <= 0) {
                            //Si no tiene plazas
                            throw new SQLException("La actividad " + idActividad + " no tiene plazas libres");
                        }

                    }
                }

                //INSERT INTO inscripcion (id_socio, id_actividad, fecha, estado) VALUES (?, ?, ?, ?)
                psInscripcion.setInt(1, idSocio);
                psInscripcion.setInt(2, idActividad);
                psInscripcion.setObject(3, LocalDate.now());
                psInscripcion.setString(4, "PENDIENTE_PAGO");

                //Si no se puede inscribir si el socio ya estaba inscrito
                if (psInscripcion.executeUpdate() != 1) {
                    throw new SQLException("No se pudo realizar la inscripcion");
                }

                //if(plazas)
                //Restar actividad
                //UPDATE actividad SET plazas_libres = plazas_libres - 1 WHERE id = ?
                psActividades.setInt(1, idActividad);

                //Si no se puede descontar la actividad
                if (psActividades.executeUpdate() != 1) {
                    throw new SQLException("No se puede descontar la actividad");
                }

                //Creas SavePoint Cuota
                Savepoint svCuota = con.setSavepoint();
                //------

                //Cobro de cuota + Taquilla
                try {
                    //2. cobro de la cuota
                    //modificacion cuota
                    //String sqlRestarSaldo = "UPDATE socio SET saldo = saldo - ? WHERE id = ?";
                    psRestarSaldo.setBigDecimal(1, cuotaActividad);
                    psRestarSaldo.setInt(2, idSocio);
                    
                    if(psRestarSaldo.executeUpdate()!= 1){
                        con.rollback(svCuota);
                        throw new SQLException("No se pudo restar la cuota");
                    }
                    
                    
                    //generacion de recibo
                    //String sqlRecibo = "INSERT INTO recibo (id_socio, id_actividad, concepto, importe, fecha) VALUES (?, ?, ?, ?, ?)";
                    psRecibo.setInt(1, idSocio);
                    psRecibo.setInt(2, idActividad);
                    psRecibo.setString(3, "CUOTA");
                    psRecibo.setBigDecimal(4, cuotaActividad);
                    psRecibo.setObject(5, LocalDate.now());
                    
                    if(psRecibo.executeUpdate() !=1){
                        throw new SQLException("No se pudo insertar el recibo");
                    }
                    
                    //cambio de inscripcion
                    //String sqlInscripcionPagada = "UPDATE inscripcion SET estado = 'PAGADA' WHERE id_socio = ? AND id_actividad = ?";
                    
                    
                    
                    //Crea el savepoint antes de taquilla
                    Savepoint svTaquilla = con.setSavepoint();
                    try {
                        //3.Taquilla
                        //Taquilla (si hay que hacerla)
                        //Crear SP de taquilla

                    } catch (Exception ee) {
                        //rollback de taquilla
                    }

                } catch (Exception exc) {
                    //roback sp
                }

            } catch (SQLException ex) {
                con.rollback();
                throw ex;

            } finally {
                con.setAutoCommit(true);
            }
        }
        return respuesta;
    }

    @Override
    public List<Socio> sociosDeActividad(int idActividad) throws SQLException {
        throw new UnsupportedOperationException("Not supported yet."); // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/GeneratedMethodBody
    }

    @Override
    public ResultadoRecarga recargarSaldo(int idSocio, BigDecimal importe) throws SQLException {
        throw new UnsupportedOperationException("Not supported yet."); // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/GeneratedMethodBody
    }
    
}
