import java.util.Objects;

/**
 * Surtidor perteneciente a una estación.
 * El código de equipo es único en toda la empresa; el número visible solo
 * tiene que ser único dentro de la estación a la que pertenece el surtidor.
 */
public class Surtidor {

    private final String codigoEquipo;
    private final String codigoGasolinera;
    private int numeroVisible;
    private Combustible tipoCombustible;
    private EstadoSurtidor estadoServicio;

    /**
     * Crea un surtidor ya asignado a una estación.
     *
     * @param codigoEquipo     código único de equipo en la empresa
     * @param codigoGasolinera estación a la que pertenece
     * @param numeroVisible    número mostrado al cliente dentro de la estación
     * @param tipoCombustible  combustible dispensado
     * @param estadoServicio   estado inicial del equipo
     */
    public Surtidor(String codigoEquipo, String codigoGasolinera, int numeroVisible,
                    Combustible tipoCombustible, EstadoSurtidor estadoServicio) {

        // La pertenencia a la estación es obligatoria desde el momento del alta.
        this.codigoEquipo = Objects.requireNonNull(codigoEquipo, "El código de equipo es obligatorio");
        if (codigoEquipo.isBlank()) {
            throw new IllegalArgumentException("El código de equipo no puede estar vacío");
        }
        this.codigoGasolinera = Objects.requireNonNull(codigoGasolinera, "El código de gasolinera es obligatorio");
        if (codigoGasolinera.isBlank()) {
            throw new IllegalArgumentException("El código de gasolinera no puede estar vacío");
        }

        setNumeroVisible(numeroVisible);
        this.tipoCombustible = Objects.requireNonNull(tipoCombustible, "El tipo de combustible es obligatorio");
        this.estadoServicio = Objects.requireNonNull(estadoServicio, "El estado de servicio es obligatorio");
    }

    /** Devuelve el código único de equipo; no tiene setter. */
    public String getCodigoEquipo() {
        return codigoEquipo;
    }

    public String getCodigoGasolinera() {
        return codigoGasolinera;
    }

    public int getNumeroVisible() {
        return numeroVisible;
    }

    /** El número visible debe ser positivo y no repetirse dentro de la estación. */
    public void setNumeroVisible(int numeroVisible) {
        if (numeroVisible <= 0) {
            throw new IllegalArgumentException("El número visible debe ser mayor que 0");
        }
        this.numeroVisible = numeroVisible;
    }

    public Combustible getTipoCombustible() {
        return tipoCombustible;
    }

    public void setTipoCombustible(Combustible tipoCombustible) {
        this.tipoCombustible = tipoCombustible;
    }

    public EstadoSurtidor getEstadoServicio() {
        return estadoServicio;
    }

    public void setEstadoServicio(EstadoSurtidor estadoServicio) {
        this.estadoServicio = estadoServicio;
    }

    /** Dos surtidores son iguales si coinciden en el código de equipo. */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Surtidor that)) {
            return false;
        }
        return codigoEquipo.equals(that.codigoEquipo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(codigoEquipo);
    }

    @Override
    public String toString() {
        return "{\"codigoEquipo\": \"" + codigoEquipo + "\"" +
                ",\"codigoGasolinera\": \"" + codigoGasolinera + "\"" +
                ",\"numeroVisible\": " + numeroVisible +
                ",\"tipoCombustible\": " + tipoCombustible +
                ",\"estadoServicio\": " + estadoServicio + "}";
    }
}
