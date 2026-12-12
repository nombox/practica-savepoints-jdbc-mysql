package gimnasio.modelo;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Socio {
    private int id;
    private String dni;
    private String nombre;
    private String email; 
    private LocalDate fechaAlta;
    private BigDecimal saldo;

    public Socio(String dni, String nombre, String email, LocalDate fechaAlta, BigDecimal saldo) {
        this.dni = dni;
        this.nombre = nombre;
        this.email = email;
        this.fechaAlta = fechaAlta;
        this.saldo = saldo;
    }

    public Socio(int id, String dni, String nombre, String email, LocalDate fechaAlta, BigDecimal saldo) {
        this(dni, nombre, email, fechaAlta, saldo);
        this.id = id;
    }
    

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getDni() { return dni; }
    public void setDni(String dni) { this.dni = dni; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public LocalDate getFechaAlta() { return fechaAlta; }
    public void setFechaAlta(LocalDate fechaAlta) { this.fechaAlta = fechaAlta; }
    public BigDecimal getSaldo() { return saldo; }
    public void setSaldo(BigDecimal saldo) { this.saldo = saldo; }

    @Override
    public String toString() {
        return id + " · " + dni + " · " + nombre + " · " + email
                + " · alta " + fechaAlta + " · saldo " + saldo;
    }
}
