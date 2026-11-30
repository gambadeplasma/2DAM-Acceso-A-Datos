import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;

/**
 * Interfaz de consola. Trabaja siempre contra la gasolinera activa de ConexionActiva.
 */
public class Menu {

    final private RepositorioJDBC repositorio;
    final private ConexionActiva conexionActiva;
    final private GestorCliente gCliente;
    final private GestorPago gPagos;
    final private GestorTexto gTexto;

    public Menu(RepositorioJDBC repositorio, ConexionActiva conexionActiva) {

        this.repositorio = repositorio;
        this.conexionActiva = conexionActiva;
        this.gTexto = new GestorTexto();
        this.gCliente = new GestorCliente(repositorio, conexionActiva);
        this.gPagos = new GestorPago(gCliente, repositorio, conexionActiva);
    }

    /** Convierte la fecha leída por teclado al tipo LocalDate usado por Gasolinera. */
    private LocalDate aLocalDate(Date fecha) {
        return fecha.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    /** Da de alta la primera gasolinera o permite cambiar de estación. */
    public void seleccionarGasolinera() {

        List<Gasolinera> gasolineras = repositorio.leerGasolineras();

        if (gasolineras.isEmpty()) {
            System.out.println("No hay gasolineras registradas. Vamos a dar de alta la primera:");
            System.out.print("Código interno: ");
            String codigo = gTexto.inTexto();
            System.out.print("Nombre: ");
            String nombre = gTexto.inTexto();
            System.out.print("Dirección: ");
            String direccion = gTexto.inTexto();
            System.out.print("Teléfono: ");
            String telefono = gTexto.inTexto();

            Gasolinera nueva = new Gasolinera(codigo, nombre, direccion, telefono,
                    aLocalDate(gTexto.inFecha()));
            repositorio.guardarGasolinera(nueva);
            conexionActiva.setGasolineraActiva(nueva);
        } else {
            System.out.println("Gasolineras disponibles:");
            for (Gasolinera gasolinera : gasolineras) {
                System.out.println(gasolinera);
            }

            Gasolinera seleccionada = null;
            while (seleccionada == null) {
                System.out.print("Introduzca el código interno de la gasolinera: ");
                String codigo = gTexto.inTexto();
                seleccionada = repositorio.buscarGasolinera(codigo);
                if (seleccionada == null) {
                    System.out.println("No existe una gasolinera con ese código.");
                }
            }
            conexionActiva.setGasolineraActiva(seleccionada);
        }

        // Al cambiar de estación se recargan los datos que le pertenecen.
        gCliente.leerClientes();
        gPagos.leerPagos();
    }

    public void displayMenu() {

        seleccionarGasolinera();

        int op;
        boolean salir = false;

        do {
            System.out.print("\n");
            System.out.println("Gasolinera activa: "
                    + (conexionActiva.hayGasolineraActiva()
                        ? conexionActiva.getGasolineraActiva().getNombre()
                        : "ninguna"));
            System.out.println("Por favor, introduzca el número de la acción que desee realizar: ");
            System.out.println("1. Dar de alta un cliente");
            System.out.println("2. Listar clientes");
            System.out.println("3. Buscar un cliente");
            System.out.println("4. Procesar un pago de repostaje");
            System.out.println("5. Consultar pagos");
            System.out.println("6. Seleccionar otra gasolinera");
            System.out.println("0. Salir");
            System.out.print("\n");
            System.out.print("Opción: ");
            op = gTexto.inOpcion();

            switch (op) {
                case 1: crearCliente();
                        break;
                case 2: listarClientes();
                        break;
                case 3: buscarCliente();
                        break;
                case 4: crearPago();
                        break;
                case 5: listarPagos();
                        break;
                case 6: seleccionarGasolinera();
                        break;
                case 0: salir = true;
                        System.out.println("Saliendo del programa...");
                        break;
                default: System.out.println("Opción inválida, por favor introduzca una acción válida.");
                        break;
            }

        } while (!salir);
    }

    public void crearCliente() {

        System.out.println("Introduzca el nombre: ");
        String nombre = gTexto.inTexto();
        System.out.println("Introduzca el teléfono: ");
        String telefono = gTexto.inTexto();
        System.out.println("Introduca la matrícula: ");
        String matricula = gTexto.inMatricula();

        gCliente.crearCliente(nombre, telefono, matricula);
    }

    public void listarClientes() {
        gCliente.listarClientes();
    }

    public void buscarCliente() {

        System.out.println("Introduzca un nombre, telefono, matrícula o ID para buscar: ");
        String in = gTexto.inTexto();

        gCliente.buscarCliente(in);
    }

    public void crearPago() {

        if (!gCliente.existenClientes()) {
            System.out.println("No es posible añadir un pago: no existen clientes registrados.");
        } else {
            System.out.println("Introduzca el ID del cliente: ");
            int IDcliente = gTexto.inOpcion();

            if (gCliente.existeCliente(IDcliente)) {
                Date fecha = gTexto.inFecha();

                System.out.println("Introduzca el importe: ");
                double importe = gTexto.inDecimal();

                System.out.println("Introduzca los litros: ");
                double litros = gTexto.inDecimal();

                Combustible combustible = gTexto.inCombustible();

                gPagos.crearPago(IDcliente, fecha, importe, litros, combustible);
            } else {
                System.out.println("No se ha podido encontrar a ningún cliente con el identificador " + IDcliente);
            }
        }
    }

    public void listarPagos() {

        System.out.println("Listado de pagos: ");
        System.out.print("\n");

        gPagos.listarPagos();
    }
}
