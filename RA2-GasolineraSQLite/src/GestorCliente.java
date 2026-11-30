import java.util.ArrayList;
import java.util.List;

/**
 * Gestiona los clientes de la gasolinera activa.
 * Ya no calcula IDs en memoria: la base de datos los genera con AUTOINCREMENT.
 */
public class GestorCliente {

    private List<Cliente> listaClientes;
    final private RepositorioJDBC repositorio;
    final private ConexionActiva conexionActiva;
    final private GestorArchivos gArchivos;

    public GestorCliente(RepositorioJDBC repositorio, ConexionActiva conexionActiva) {
        this.listaClientes = new ArrayList<Cliente>();
        this.repositorio = repositorio;
        this.conexionActiva = conexionActiva;
        this.gArchivos = null;
    }

    /**
     * Constructor de compatibilidad para MigraCSVToJson, que no se ha modificado.
     * Solo se usa en esa utilidad de migración de ficheros; el flujo principal usa JDBC.
     */
    public GestorCliente(GestorArchivos gArchivos) {
        this.listaClientes = new ArrayList<Cliente>();
        this.repositorio = null;
        this.conexionActiva = null;
        this.gArchivos = gArchivos;
    }

    /** Carga los clientes de la gasolinera activa, o del fichero en el modo migración. */
    public void leerClientes() {
        if (gArchivos != null) {
            this.listaClientes = gArchivos.leerClientes();
        } else if (conexionActiva.hayGasolineraActiva()) {
            this.listaClientes = repositorio.leerClientes(conexionActiva.requerirCodigoGasolinera());
        } else {
            this.listaClientes = new ArrayList<Cliente>();
        }
    }

    public void crearCliente(String nombre, String telefono, String matricula) {

        if (existeCliente(matricula)) {
            System.out.println("Esta matrícula ya está registrada.");
        } else if (gArchivos != null) {
            // Comportamiento original, conservado solo para la migración CSV/JSON.
            Cliente c = new Cliente(listaClientes.size() + 1, nombre, telefono, matricula);
            listaClientes.add(c);
            gArchivos.guardarClientes(c);
        } else {
            // El ID se pasa a 0 porque lo asignará la base de datos al insertar.
            Cliente c = new Cliente(0, nombre, telefono, matricula);
            repositorio.guardarCliente(conexionActiva.requerirCodigoGasolinera(), c);
            listaClientes.add(c);
        }
    }

    public boolean existeCliente(String matricula) {

        for (Cliente c : listaClientes) {
            if (c.getMatricula().equals(matricula)) {
                return true;
            }
        }

        return false;
    }

    public boolean existeCliente(int id) {

        for (Cliente c : listaClientes) {
            if (c.getID() == id) {
                return true;
            }
        }

        return false;
    }

    public void listarClientes() {

        if (listaClientes.isEmpty()) {
            System.out.println("No existen clientes registrados.");
        } else {
            listaClientes.sort(new ComparadorIDCliente());
            for (Cliente c : listaClientes) {
                System.out.println(c);
            }
        }
    }

    public void buscarCliente(String in) {

        List<Cliente> busqueda = new ArrayList<>();
        String texto = in.toLowerCase();

        for (Cliente c : listaClientes) {
            if (c.getMatricula().toLowerCase().contains(texto)
                    || c.getNombre().toLowerCase().contains(texto)
                    || c.getTlf().contains(texto)
                    || coincideID(c, texto)) {
                busqueda.add(c);
            }
        }

        if (busqueda.isEmpty()) {
            System.out.println("No se han encontrado clientes con esos datos.");
        } else {
            for (Cliente c : busqueda) {
                System.out.println(c);
            }
        }
    }

    /** Comprueba el ID solo cuando la entrada es numérica, para evitar errores de conversión. */
    private boolean coincideID(Cliente c, String texto) {
        try {
            return c.getID() == Integer.parseInt(texto);
        } catch (NumberFormatException e) {
            return false;
        }
    }

    public boolean existenClientes() {
        return !listaClientes.isEmpty();
    }
}
