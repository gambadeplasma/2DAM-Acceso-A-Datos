import java.sql.Connection;
import java.util.Objects;

/**
 * Estado compartido de la ejecución: la conexión JDBC abierta y la gasolinera
 * seleccionada en este momento. No cierra la conexión; Main gestiona su ciclo de vida.
 */
public class ConexionActiva {

    private final Connection conexion;

    // null hasta que el usuario elige una gasolinera en el menú.
    private Gasolinera gasolineraActiva;

    public ConexionActiva(Connection conexion) {
        // Toda operación posterior depende de una conexión JDBC válida.
        this.conexion = Objects.requireNonNull(conexion, "La conexión JDBC es obligatoria");
    }

    /** Devuelve la conexión compartida por el repositorio. */
    public Connection getConexion() {
        return conexion;
    }

    public Gasolinera getGasolineraActiva() {
        return gasolineraActiva;
    }

    /** Cambia la gasolinera activa; basta para trabajar con otra estación. */
    public void setGasolineraActiva(Gasolinera gasolineraActiva) {
        this.gasolineraActiva = Objects.requireNonNull(gasolineraActiva, "La gasolinera es obligatoria");
    }

    public boolean hayGasolineraActiva() {
        return gasolineraActiva != null;
    }

    /**
     * Devuelve el código de la gasolinera activa o falla si no se ha seleccionado.
     * Así se impide escribir clientes o pagos sin una gasolinera elegida.
     */
    public String requerirCodigoGasolinera() {
        if (gasolineraActiva == null) {
            throw new IllegalStateException("Debe seleccionar una gasolinera antes de operar");
        }
        return gasolineraActiva.getCodigoInterno();
    }
}
