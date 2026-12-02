import java.time.LocalDate;
import java.util.Objects;

/**
 * Entidad que representa una gasolinera.
 * Se identifica de forma única por su código interno, que se usa como clave
 * primaria en la tabla gasolinera y como clave foránea en cliente y pago.
 */
public class Gasolinera {

    private final String codigoInterno;
    private String nombre;
    private String direccion;
    private String telefono;
    private LocalDate fechaApertura;
    // Código de los datos fiscales compartidos; es opcional porque no todas
    // las estaciones tienen por qué estar asociadas a unos datos fiscales.
    private String codigoDatosFiscales;

    /**
     * Crea una gasolinera validando los datos obligatorios.
     *
     * @param codigoInterno       código único e inmutable de la gasolinera
     * @param nombre              nombre comercial
     * @param direccion           dirección postal
     * @param telefono            teléfono de contacto
     * @param fechaApertura       fecha de apertura, sin hora
     * @param codigoDatosFiscales código de datos fiscales compartidos, o null
     */
    public Gasolinera(String codigoInterno, String nombre, String direccion,
                      String telefono, LocalDate fechaApertura, String codigoDatosFiscales) {

        // El código es la clave de la entidad: nunca puede ser nulo ni estar vacío.
        this.codigoInterno = Objects.requireNonNull(codigoInterno, "El código interno es obligatorio");
        if (codigoInterno.isBlank()) {
            throw new IllegalArgumentException("El código interno no puede estar vacío");
        }

        this.nombre = Objects.requireNonNull(nombre, "El nombre es obligatorio");
        this.direccion = Objects.requireNonNull(direccion, "La dirección es obligatoria");
        this.telefono = Objects.requireNonNull(telefono, "El teléfono es obligatorio");
        this.fechaApertura = Objects.requireNonNull(fechaApertura, "La fecha de apertura es obligatoria");
        this.codigoDatosFiscales = codigoDatosFiscales;
    }

    /**
     * Constructor de compatibilidad sin datos fiscales.
     * Mantiene las llamadas existentes que aún no conocen ese campo opcional.
     */
    public Gasolinera(String codigoInterno, String nombre, String direccion,
                      String telefono, LocalDate fechaApertura) {
        this(codigoInterno, nombre, direccion, telefono, fechaApertura, null);
    }

    /** Devuelve el código interno; no existe setter porque es inmutable. */
    public String getCodigoInterno() {
        return codigoInterno;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public LocalDate getFechaApertura() {
        return fechaApertura;
    }

    public void setFechaApertura(LocalDate fechaApertura) {
        this.fechaApertura = fechaApertura;
    }

    /** Devuelve el código de datos fiscales compartidos, o null si no tiene. */
    public String getCodigoDatosFiscales() {
        return codigoDatosFiscales;
    }

    public void setCodigoDatosFiscales(String codigoDatosFiscales) {
        this.codigoDatosFiscales = codigoDatosFiscales;
    }

    /** Dos gasolineras son iguales si coinciden en el código interno. */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Gasolinera that)) {
            return false;
        }
        return codigoInterno.equals(that.codigoInterno);
    }

    @Override
    public int hashCode() {
        return Objects.hash(codigoInterno);
    }

    @Override
    public String toString() {
        return "{\"codigoInterno\": \"" + codigoInterno + "\"" +
                ",\"nombre\": \"" + nombre + "\"" +
                ",\"direccion\": \"" + direccion + "\"" +
                ",\"telefono\": \"" + telefono + "\"" +
                ",\"fechaApertura\": \"" + fechaApertura + "\"" +
                ",\"codigoDatosFiscales\": " + (codigoDatosFiscales == null ? "null" : "\"" + codigoDatosFiscales + "\"") + "}";
    }
}
