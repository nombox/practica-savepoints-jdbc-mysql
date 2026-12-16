/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package gimnasio.dao;

import gimnasio.modelo.ResultadoRecarga;
import gimnasio.modelo.Socio;
import gimnasio.util.ConexionBD;
import java.math.BigDecimal;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Savepoint;
import java.sql.Statement;
import java.sql.Types;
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
        try (Connection con = ConexionBD.getConnection();) {
            con.setAutoCommit(false);
            try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                for (Socio t : socios) {
                    ps.setString(1, t.getDni());
                    ps.setString(2, t.getNombre());
                    ps.setString(3, t.getEmail());
                    ps.setObject(4, t.getFechaAlta());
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
                
                con.commit();
            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(true);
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
            ps.setObject(4, t.getFechaAlta());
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
        String sql = "Update socio set dni = ?, nombre =?, email =?,fecha_alta=?, saldo =? where id=?";
        try(Connection con = ConexionBD.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)){
            ps.setString(1, t.getDni());
            ps.setString(2, t.getNombre());
            ps.setString(3,t.getEmail());
            ps.setObject(4, t.getFechaAlta());
            ps.setBigDecimal(5, t.getSaldo());
            ps.setInt(6, t.getId());
            
            if(ps.executeUpdate()!=1){
                throw new SQLException("El socio "+ t.getId()+ " no existe");
            }
            
        }
    }

    @Override
    public void eliminar(Integer id) throws SQLException {
        String sql = "delete from socio where id = ?";
        try(Connection con = ConexionBD.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)){

            ps.setInt(1, id);
            
            if(ps.executeUpdate()!=1){
                throw new SQLException("El socio "+ id + " no existe");
            }
            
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
        String sql = "Select * from socio ORDER BY id";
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
        final BigDecimal CUOTA_TAQUILLA = new BigDecimal("5");
        Integer plazasLibres;
        boolean requiereTaquilla;
        Integer numTaquilla;
        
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
                        throw new SQLException("La actividad " + idActividad + " no existe");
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
                //Restar plaza a actividad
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

                    if (psRestarSaldo.executeUpdate() != 1) {
                        throw new SQLException("No se pudo restar la cuota");
                    }

                    //generacion de recibo
                    //String sqlRecibo = "INSERT INTO recibo (id_socio, id_actividad, concepto, importe, fecha) VALUES (?, ?, ?, ?, ?)";
                    psRecibo.setInt(1, idSocio);
                    psRecibo.setInt(2, idActividad);
                    psRecibo.setString(3, "CUOTA");
                    psRecibo.setBigDecimal(4, cuotaActividad);
                    psRecibo.setObject(5, LocalDate.now());

                    if (psRecibo.executeUpdate() != 1) {
                        throw new SQLException("No se pudo insertar el recibo");
                    }

                    //cambio de inscripcion
                    //String sqlInscripcionPagada = "UPDATE inscripcion SET estado = 'PAGADA' WHERE id_socio = ? AND id_actividad = ?";
                    psInscripcionPagada.setInt(1, idSocio);
                    psInscripcionPagada.setInt(2, idActividad);

                    if (psInscripcionPagada.executeUpdate() != 1) {
                        throw new SQLException("No se pudo cambiar el estado de la inscripcion");
                    }
                    
                    respuesta = "PAGADA sin taquilla";
                    //Crea el savepoint antes de taquilla
                    Savepoint svTaquilla = con.setSavepoint();

                    //Solo si conTaquilla es true y requiereTaquilla también ejecuta este bloque
                    if (conTaquilla || requiereTaquilla) {
                        try {
                            //3.Taquilla
                            // 3. Fase de taquilla
                            //"SELECT numero FROM taquilla WHERE id_socio IS NULL ORDER BY numero ASC LIMIT 1";
                            try (ResultSet rs = psTaquillaNum.executeQuery()) {
                                if (!rs.next()) {
                                    throw new SQLException("no hay taquilla disponible");
                                } else {
                                    numTaquilla = rs.getInt("numero");
                                }

                            }

                            //"UPDATE taquilla SET id_socio = ? WHERE numero = ?";
                            psSocioTaquilla.setInt(1, idSocio);
                            psSocioTaquilla.setInt(2, numTaquilla);

                            if (psSocioTaquilla.executeUpdate() != 1) {
                                throw new SQLException("La taquilla no puede asignarse a ese cliente");
                            }

                            //Taquilla (si hay que hacerla)
                            //sqlRestarSaldo = "UPDATE socio SET saldo = saldo - ? WHERE id = ?";
                            psRestarSaldo.setBigDecimal(1, CUOTA_TAQUILLA); // para restar 5 euros por el uso de la taquilla
                            if (psRestarSaldo.executeUpdate() != 1) {
                                throw new SQLException("Saldo insuficiente");
                            }
                            
                            //Para facturar la taquilla
                            // sqlRecibo = "INSERT INTO recibo (id_socio, id_actividad, concepto, importe, fecha) VALUES (?, ?, ?, ?, ?)";
                            psRecibo.setInt(1, idSocio);
                            psRecibo.setInt(2, idActividad);
                            psRecibo.setString(3, "TAQUILLA");
                            psRecibo.setBigDecimal(4, CUOTA_TAQUILLA);
                            psRecibo.setObject(5, LocalDate.now());
                            
                            if(psRecibo.executeUpdate()!=1){
                                throw new SQLException("No se pudo facturar la taquilla");
                            }
                            
                            respuesta = "PAGADA con taquilla "+numTaquilla;

                        } catch (SQLException ee) {
                            
                            if(!requiereTaquilla){
                            //Si no requiere taquilla se hace un rollback solo al cobro de la taquilla
                            con.rollback(svTaquilla);
                            
                            
                            }else{
                            //Si la actividad requiere taquilla se hace envía al catch superior que hace rollback en svCuota
                            throw new SQLException("No se pudo cobrar la taquilla");
                            }
                            

                        }
                    }

                } catch (SQLException exc) {
                    con.rollback(svCuota);
                    respuesta = "PENDIENTE_PAGO";
                }
                
                con.commit();
                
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
        String sql = "{call socios_de_actividad(?)}";
        List<Socio> socios = new ArrayList<>();
        
        try(Connection con = ConexionBD.getConnection();
            CallableStatement cs = con.prepareCall(sql)){
            cs.setInt(1, idActividad);
            
            try(ResultSet rs = cs.executeQuery()){
                while(rs.next()){
                    socios.add(mapear(rs));
                }
            }
        }
        return socios;
    }

    @Override
    public ResultadoRecarga recargarSaldo(int idSocio, BigDecimal importe) throws SQLException {
        String sql = "{call recargar_saldo(?,?,?)}";
        ResultadoRecarga resultado = null;
        try(Connection con = ConexionBD.getConnection();
            CallableStatement cs = con.prepareCall(sql)){
            
            cs.setInt(1, idSocio);
            cs.setBigDecimal(2, importe);
            cs.registerOutParameter(2, Types.DECIMAL);
            cs.registerOutParameter(3, Types.DECIMAL);
            
            cs.execute();
            
            BigDecimal importeAbonado = cs.getBigDecimal(2);
            BigDecimal saldoFinal = cs.getBigDecimal(3);
            
            resultado = new ResultadoRecarga(importeAbonado, saldoFinal);
            
        }
        
        return resultado;
    }
    
}
