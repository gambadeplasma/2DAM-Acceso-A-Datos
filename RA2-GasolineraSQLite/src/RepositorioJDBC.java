import java.util.List;

/**
 * Contrato de persistencia JDBC del proyecto.
 * Todos los métodos se implementan con java.sql contra el driver SQLite;
 * clientes y pagos siempre se leen y se escriben para una gasolinera concreta.
 */
public interface RepositorioJDBC {

    /** Crea las tablas si aún no existen. */
    void crearEsquema();

    /** Devuelve todas las gasolineras del catálogo. */
    List<Gasolinera> leerGasolineras();

    /** Inserta una gasolinera; el código interno es su clave primaria. */
    void guardarGasolinera(Gasolinera gasolinera);

    /** Busca una gasolinera por código, o devuelve null si no existe. */
    Gasolinera buscarGasolinera(String codigoInterno);

    /** Devuelve los clientes pertenecientes a una gasolinera. */
    List<Cliente> leerClientes(String codigoGasolinera);

    /** Inserta un cliente y asigna al objeto el ID autogenerado por la BD. */
    void guardarCliente(String codigoGasolinera, Cliente cliente);

    /** Devuelve los pagos pertenecientes a una gasolinera. */
    List<Pago> leerPagos(String codigoGasolinera);

    /** Inserta un pago y asigna al objeto el ID autogenerado por la BD. */
    void guardarPago(String codigoGasolinera, Pago pago);
}
