package gimnasio;

import gimnasio.dao.SocioDAO;
import gimnasio.dao.SocioDAOMySQL;
import gimnasio.modelo.ResultadoRecarga;
import gimnasio.modelo.Socio;
import gimnasio.util.Visor;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class App {

    private static final SocioDAO dao = new SocioDAOMySQL();

    public static void main(String[] args) {
        apartadoCrud();
        apartadoInsertarListado();
        apartadoDarDeBaja();
        apartadoDarDeBajaListado();
        apartadoInscribirConPago();
        apartadoSociosDeActividad();
        apartadoRecargarSaldo();

        Visor.mostrar("socio");
        Visor.mostrar("socio_baja");
        Visor.mostrar("inscripcion");
        Visor.mostrar("recibo");
        Visor.mostrar("taquilla");
        Visor.mostrar("actividad");
    }

    private static void titulo(String texto) {
        System.out.println("\n===== " + texto + " =====");
    }

    private static void apartadoCrud() {
        titulo("CRUD");
        try {
            Socio nuevo = new Socio("66666666F", "Fernando Iglesias", "fernando@gym.gal",
                    LocalDate.of(2026, 11, 1), new BigDecimal("0.00"));
            dao.insertar(nuevo);
            System.out.println("Insertado: " + nuevo);

            dao.buscarPorId(6).ifPresentOrElse(
                    s -> System.out.println("Encontrado: " + s),
                    () -> System.out.println("No existe el socio 6"));
            dao.buscarPorId(99).ifPresentOrElse(
                    s -> System.out.println("Encontrado: " + s),
                    () -> System.out.println("No existe el socio 99"));

            nuevo.setEmail("fer@gym.gal");
            nuevo.setSaldo(new BigDecimal("10.00"));
            dao.actualizar(nuevo);
            System.out.println("Actualizado: " + dao.buscarPorId(6).orElseThrow());

            dao.eliminar(6);
            System.out.println("Eliminado el socio 6");
        } catch (SQLException ex) {
            System.out.println("Error en el CRUD: " + ex.getMessage());
        }

        try {
            dao.eliminar(1);
            System.out.println("Eliminado el socio 1");
        } catch (SQLException ex) {
            System.out.println("No se pudo eliminar el socio 1: " + ex.getMessage());
        }

        try {
            System.out.println("Listado:");
            for (Socio s : dao.listarTodos()) {
                System.out.println("  " + s);
            }
        } catch (SQLException ex) {
            System.out.println("Error al listar: " + ex.getMessage());
        }
    }

    private static void apartadoInsertarListado() {
        titulo("insertarListado");
        List<Socio> correctos = List.of(
                new Socio("77777777G", "Gael Martínez", "gael@gym.gal",
                        LocalDate.of(2026, 11, 2), new BigDecimal("0.00")),
                new Socio("88888888H", "Hugo Novoa", "hugo@gym.gal",
                        LocalDate.of(2026, 11, 2), new BigDecimal("15.00")));
        try {
            dao.insertarListado(correctos);
            System.out.println("Insertados: " + correctos.get(0).getId() + ", " + correctos.get(1).getId());
        } catch (SQLException ex) {
            System.out.println("insertarListado cancelado: " + ex.getMessage());
        }

        List<Socio> conError = List.of(
                new Socio("99999999I", "Iria Otero", "iria@gym.gal",
                        LocalDate.of(2026, 11, 3), new BigDecimal("0.00")),
                new Socio("11111111A", "Juan Rey", "juan@gym.gal",
                        LocalDate.of(2026, 11, 3), new BigDecimal("0.00")));
        try {
            dao.insertarListado(conError);
            System.out.println("Insertados: " + conError.get(0).getId() + ", " + conError.get(1).getId());
        } catch (SQLException ex) {
            System.out.println("insertarListado cancelado: " + ex.getMessage());
        }

        try {
            System.out.println("Socios en la tabla: " + dao.listarTodos().size());
        } catch (SQLException ex) {
            System.out.println("Error al listar: " + ex.getMessage());
        }
    }

    private static void apartadoDarDeBaja() {
        titulo("darDeBaja");
        int[] ids = {7, 1, 99};
        for (int id : ids) {
            try {
                dao.darDeBaja(id, "Baja voluntaria");
                System.out.println("Socio " + id + " dado de baja");
            } catch (SQLException ex) {
                System.out.println("Socio " + id + " NO dado de baja: " + ex.getMessage());
            }
        }
    }

    private static void apartadoDarDeBajaListado() {
        titulo("darDeBajaListado");
        try {
            List<Integer> fallidos = dao.darDeBajaListado(List.of(8, 2, 99, 3), "Fin de temporada");
            System.out.println("Bajas fallidas: " + fallidos);
        } catch (SQLException ex) {
            System.out.println("darDeBajaListado cancelado: " + ex.getMessage());
        }
    }

    private static void apartadoInscribirConPago() {
        titulo("inscribirConPago");
        probarInscripcion(5, 4, true);
        probarInscripcion(4, 2, false);
        probarInscripcion(4, 1, true);
        probarInscripcion(2, 1, false);
        probarInscripcion(1, 3, false);
    }

    private static void probarInscripcion(int idSocio, int idActividad, boolean conTaquilla) {
        try {
            String resultado = dao.inscribirConPago(idSocio, idActividad, conTaquilla);
            System.out.println("Socio " + idSocio + " en actividad " + idActividad + ": " + resultado);
        } catch (SQLException ex) {
            System.out.println("Socio " + idSocio + " en actividad " + idActividad
                    + ": inscripción cancelada (" + ex.getMessage() + ")");
        }
    }

    private static void apartadoSociosDeActividad() {
        titulo("sociosDeActividad");
        for (int idActividad : new int[]{1, 3}) {
            try {
                List<Socio> socios = dao.sociosDeActividad(idActividad);
                System.out.println("Actividad " + idActividad + ": " + socios.size() + " socio(s)");
                for (Socio s : socios) {
                    System.out.println("  " + s);
                }
            } catch (SQLException ex) {
                System.out.println("Error en la actividad " + idActividad + ": " + ex.getMessage());
            }
        }
    }

    private static void apartadoRecargarSaldo() {
        titulo("recargarSaldo");
        probarRecarga(2, "20.00");
        probarRecarga(4, "100.00");
        probarRecarga(5, "250.00");
        probarRecarga(99, "50.00");
    }

    private static void probarRecarga(int idSocio, String importe) {
        try {
            ResultadoRecarga r = dao.recargarSaldo(idSocio, new BigDecimal(importe));
            if (r.saldoFinal() == null) {
                System.out.println("Socio " + idSocio + ": no existe");
            } else {
                System.out.println("Socio " + idSocio + ": pedidos " + importe + " · abonados "
                        + r.importeAbonado() + " · saldo final " + r.saldoFinal());
            }
        } catch (SQLException ex) {
            System.out.println("Error al recargar al socio " + idSocio + ": " + ex.getMessage());
        }
    }
}
