import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Gestiona los pagos de la gasolinera activa.
 * La persistencia se delega al repositorio JDBC, que asigna los IDs.
 */
public class GestorPago {

    private List<Pago> listaPagos;
    final private RepositorioJDBC repositorio;
    final private ConexionActiva conexionActiva;
    final private GestorArchivos gArchivos;

    public GestorPago(GestorCliente gCliente, RepositorioJDBC repositorio,
                      ConexionActiva conexionActiva) {
        this.listaPagos = new ArrayList<Pago>();
        this.repositorio = repositorio;
        this.conexionActiva = conexionActiva;
        this.gArchivos = null;
    }

    /**
     * Constructor de compatibilidad para MigraCSVToJson, que no se ha modificado.
     * Solo se usa en esa utilidad de migración de ficheros; el flujo principal usa JDBC.
     */
    public GestorPago(GestorCliente gCliente, GestorArchivos gArchivos) {
        this.listaPagos = new ArrayList<Pago>();
        this.repositorio = null;
        this.conexionActiva = null;
        this.gArchivos = gArchivos;
    }

    /** Carga los pagos de la gasolinera activa, o del fichero en el modo migración. */
    public void leerPagos() {
        if (gArchivos != null) {
            this.listaPagos = gArchivos.leerPagos();
        } else if (conexionActiva.hayGasolineraActiva()) {
            this.listaPagos = repositorio.leerPagos(conexionActiva.requerirCodigoGasolinera());
        } else {
            this.listaPagos = new ArrayList<Pago>();
        }
    }

    public void crearPago(int IDcliente, Date fecha, double importe, double litros,
                          Combustible combustible) {

        if (gArchivos != null) {
            // Comportamiento original, conservado solo para la migración CSV/JSON.
            Pago p = new Pago(listaPagos.size() + 1, IDcliente, fecha, importe, litros, combustible);
            listaPagos.add(p);
            gArchivos.guardarPagos(p);
        } else {
            // El ID se pasa a 0 porque lo asignará la base de datos al insertar.
            Pago p = new Pago(0, IDcliente, fecha, importe, litros, combustible);
            repositorio.guardarPago(conexionActiva.requerirCodigoGasolinera(), p);
            listaPagos.add(p);
        }
    }

    public void listarPagos() {

        if (listaPagos.isEmpty()) {
            System.out.println("No existen pagos registrados.");
        } else {
            listaPagos.sort((p1, p2) -> Integer.compare(p1.getID(), p2.getID()));
            for (Pago p : listaPagos) {
                System.out.println(p);
            }
        }
    }

    public boolean existenPagos() {
        return !listaPagos.isEmpty();
    }

    public boolean existePago(int ID) {

        for (Pago p : listaPagos) {
            if (p.getID() == ID) {
                return true;
            }
        }

        return false;
    }
}
