import java.util.List;

/**
 * Contrato de persistencia JDBC del proyecto.
 * Todos los métodos se implementan con java.sql contra el driver SQLite;
 * clientes, pagos, fichas y surtidores se gestionan en el contexto de una gasolinera.
 */
public interface RepositorioJDBC {

    /** Crea las tablas si aún no existen y adapta el esquema previo si hace falta. */
    void crearEsquema();

    /** Devuelve todas las gasolineras del catálogo. */
    List<Gasolinera> leerGasolineras();

    /**
     * Da de alta una estación completa en una sola transacción JDBC:
     * gasolinera, ficha de facturación y al menos un surtidor.
     * Si algún paso falla, se deshace toda la operación.
     */
    void guardarAltaEstacion(AltaEstacion alta);

    /** Busca una gasolinera por código, o devuelve null si no existe. */
    Gasolinera buscarGasolinera(String codigoInterno);

    /** Devuelve todos los datos fiscales registrados, para poder reutilizarlos. */
    List<DatosFiscales> leerDatosFiscales();

    /** Busca unos datos fiscales por código, o devuelve null si no existen. */
    DatosFiscales buscarDatosFiscales(String codigoFiscal);

    /** Devuelve la ficha de facturación de una gasolinera, o null si no existe. */
    FichaFacturacion buscarFichaPorGasolinera(String codigoGasolinera);

    /** Devuelve los surtidores registrados en una gasolinera. */
    List<Surtidor> leerSurtidores(String codigoGasolinera);

    /** Inserta un surtidor en una estación existente. */
    void guardarSurtidor(Surtidor surtidor);

    /** Cambia el estado de un surtidor sin eliminarlo de su estación. */
    void actualizarEstadoSurtidor(String codigoEquipo, EstadoSurtidor estado);

    /**
     * Elimina un surtidor solo si la estación conserva al menos otro surtidor.
     * Devuelve true si se eliminó y false si se rechazó por ser el último.
     */
    boolean eliminarSurtidor(String codigoEquipo);

    /** Devuelve los clientes pertenecientes a una gasolinera. */
    List<Cliente> leerClientes(String codigoGasolinera);

    /** Inserta un cliente y asigna al objeto el ID autogenerado por la BD. */
    void guardarCliente(String codigoGasolinera, Cliente cliente);

    /** Devuelve los pagos pertenecientes a una gasolinera. */
    List<Pago> leerPagos(String codigoGasolinera);

    /** Inserta un pago y asigna al objeto el ID autogenerado por la BD. */
    void guardarPago(String codigoGasolinera, Pago pago);
}
