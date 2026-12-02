import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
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
            System.out.println("No hay gasolineras registradas. Vamos a dar de alta la primera.");
            altaCompletaEstacion();

            // Si el alta no se pudo completar, no hay estación activa que cargar.
            if (!conexionActiva.hayGasolineraActiva()) {
                return;
            }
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

    /**
     * Recoge estación, ficha de facturación y al menos un surtidor.
     * El repositorio inserta todo junto: si algo falla no queda nada guardado.
     */
    private void altaCompletaEstacion() {
        try {
            SeleccionDatosFiscales seleccionFiscal = elegirDatosFiscales();

            System.out.print("Código interno de la gasolinera: ");
            String codigo = gTexto.inTexto();
            System.out.print("Nombre: ");
            String nombre = gTexto.inTexto();
            System.out.print("Dirección: ");
            String direccion = gTexto.inTexto();
            System.out.print("Teléfono: ");
            String telefono = gTexto.inTexto();

            Gasolinera nueva = new Gasolinera(codigo, nombre, direccion, telefono,
                    aLocalDate(gTexto.inFecha()), seleccionFiscal.getCodigo());

            System.out.println("Datos de la ficha de facturación:");
            System.out.print("Código de configuración: ");
            String codigoConfiguracion = gTexto.inTexto();
            System.out.print("Serie de tickets: ");
            String serie = gTexto.inTexto();
            int siguienteNumero = pedirEnteroPositivo("Siguiente número de ticket: ");
            System.out.print("Texto del pie del justificante: ");
            String pie = gTexto.inTexto();

            FichaFacturacion ficha = new FichaFacturacion(codigoConfiguracion, codigo,
                    serie, siguienteNumero, pie);

            // La estación debe nacer con al menos un surtidor y todos deben
            // tener un número visible distinto dentro de la misma estación.
            List<Surtidor> surtidores = new ArrayList<>();
            boolean anadirOtro = true;
            while (anadirOtro) {
                surtidores.add(leerSurtidor(codigo, surtidores));
                System.out.print("¿Añadir otro surtidor? (S/N): ");
                anadirOtro = "S".equalsIgnoreCase(gTexto.inTexto());
            }

            AltaEstacion alta = new AltaEstacion(nueva, ficha, surtidores,
                    seleccionFiscal.getNuevos(), seleccionFiscal.getCodigoExistente());

            repositorio.guardarAltaEstacion(alta);
            conexionActiva.setGasolineraActiva(nueva);
            System.out.println("Estación dada de alta con su ficha y "
                    + surtidores.size() + " surtidor(es).");
        } catch (RuntimeException e) {
            System.out.println("No se ha podido dar de alta la estación: " + e.getMessage());
            System.out.println("No se ha guardado ningún dato.");
        }
    }

    /**
     * Ofrece no usar datos fiscales, crear unos nuevos o reutilizar unos existentes.
     * Devuelve el código seleccionado y, si son nuevos, el objeto a insertar.
     */
    private SeleccionDatosFiscales elegirDatosFiscales() {
        System.out.println("Datos fiscales de la estación (son opcionales):");
        System.out.println("0. No asociar datos fiscales");
        System.out.println("1. Crear unos datos fiscales nuevos");
        System.out.println("2. Usar unos datos fiscales existentes");
        System.out.print("Opción: ");
        int opcion = gTexto.inOpcion();

        if (opcion == 1) {
            System.out.print("Código fiscal: ");
            String codigoFiscal = gTexto.inTexto();
            System.out.print("Razón social: ");
            String razonSocial = gTexto.inTexto();
            System.out.print("CIF: ");
            String cif = gTexto.inTexto();
            System.out.print("Dirección fiscal: ");
            String direccionFiscal = gTexto.inTexto();

            DatosFiscales nuevos = new DatosFiscales(codigoFiscal, razonSocial, cif, direccionFiscal);
            return new SeleccionDatosFiscales(nuevos, null);
        }

        if (opcion == 2) {
            List<DatosFiscales> existentes = repositorio.leerDatosFiscales();
            if (existentes.isEmpty()) {
                System.out.println("No hay datos fiscales registrados; la estación quedará sin asociarlos.");
                return new SeleccionDatosFiscales(null, null);
            }

            for (DatosFiscales datos : existentes) {
                System.out.println(datos);
            }
            System.out.print("Código fiscal a reutilizar: ");
            String codigo = gTexto.inTexto();
            if (repositorio.buscarDatosFiscales(codigo) == null) {
                throw new IllegalArgumentException("No existen unos datos fiscales con ese código");
            }
            return new SeleccionDatosFiscales(null, codigo);
        }

        return new SeleccionDatosFiscales(null, null);
    }

    /** Lee un surtidor comprobando que su número visible no se repita en la estación. */
    private Surtidor leerSurtidor(String codigoGasolinera, List<Surtidor> yaIntroducidos) {
        System.out.print("Código de equipo: ");
        String codigoEquipo = gTexto.inTexto();
        int numeroVisible = pedirEnteroPositivo("Número visible dentro de la estación: ");

        for (Surtidor surtidor : yaIntroducidos) {
            if (surtidor.getNumeroVisible() == numeroVisible) {
                throw new IllegalArgumentException("Ese número visible ya existe en la estación");
            }
        }

        Combustible combustible = gTexto.inCombustible();
        EstadoSurtidor estado = inEstadoSurtidor();

        return new Surtidor(codigoEquipo, codigoGasolinera, numeroVisible, combustible, estado);
    }

    /** Pide un entero estrictamente positivo, repitiendo si el valor no sirve. */
    private int pedirEnteroPositivo(String mensaje) {
        while (true) {
            System.out.print(mensaje);
            int numero = gTexto.inOpcion();
            if (numero > 0) {
                return numero;
            }
            System.out.println("El número debe ser mayor que 0.");
        }
    }

    /** Pide el estado de un surtidor mediante un menú numérico. */
    private EstadoSurtidor inEstadoSurtidor() {
        while (true) {
            System.out.println("Estado del surtidor [1=OPERATIVO, 2=AVERIADO, 3=MANTENIMIENTO]: ");
            int opcion = gTexto.inOpcion();
            switch (opcion) {
                case 1: return EstadoSurtidor.OPERATIVO;
                case 2: return EstadoSurtidor.AVERIADO;
                case 3: return EstadoSurtidor.MANTENIMIENTO;
                default: System.out.println("Opción de estado inválida.");
            }
        }
    }

    /** Añade un surtidor a la estación activa comprobando que el número visible no se repita. */
    public void crearSurtidor() {
        if (!conexionActiva.hayGasolineraActiva()) {
            System.out.println("No hay una gasolinera activa.");
            return;
        }

        String codigo = conexionActiva.requerirCodigoGasolinera();
        List<Surtidor> actuales = repositorio.leerSurtidores(codigo);

        try {
            Surtidor nuevo = leerSurtidor(codigo, actuales);
            repositorio.guardarSurtidor(nuevo);
            System.out.println("Surtidor añadido a la estación.");
        } catch (RuntimeException e) {
            System.out.println("No se ha podido añadir el surtidor: " + e.getMessage());
        }
    }

    /** Muestra los surtidores de la estación activa. */
    public void listarSurtidores() {
        if (!conexionActiva.hayGasolineraActiva()) {
            System.out.println("No hay una gasolinera activa.");
            return;
        }

        List<Surtidor> surtidores = repositorio.leerSurtidores(
                conexionActiva.requerirCodigoGasolinera());

        if (surtidores.isEmpty()) {
            System.out.println("La estación no tiene surtidores registrados.");
        } else {
            for (Surtidor surtidor : surtidores) {
                System.out.println(surtidor);
            }
        }
    }

    /** Cambia el estado de un surtidor de la estación activa sin darlo de baja. */
    public void cambiarEstadoSurtidor() {
        Surtidor surtidor = elegirSurtidorDeLaEstacion();
        if (surtidor == null) {
            return;
        }

        try {
            EstadoSurtidor estado = inEstadoSurtidor();
            repositorio.actualizarEstadoSurtidor(surtidor.getCodigoEquipo(), estado);
            System.out.println("Estado actualizado a " + estado + ".");
        } catch (RuntimeException e) {
            System.out.println("No se ha podido cambiar el estado: " + e.getMessage());
        }
    }

    /** Retira un surtidor siempre que no sea el último de su estación. */
    public void retirarSurtidor() {
        Surtidor surtidor = elegirSurtidorDeLaEstacion();
        if (surtidor == null) {
            return;
        }

        try {
            boolean eliminado = repositorio.eliminarSurtidor(surtidor.getCodigoEquipo());
            if (eliminado) {
                System.out.println("Surtidor retirado de la estación.");
            } else {
                System.out.println("No se puede retirar el último surtidor de la estación.");
            }
        } catch (RuntimeException e) {
            System.out.println("No se ha podido retirar el surtidor: " + e.getMessage());
        }
    }

    /** Muestra la ficha de facturación de la estación activa. */
    public void mostrarFicha() {
        if (!conexionActiva.hayGasolineraActiva()) {
            System.out.println("No hay una gasolinera activa.");
            return;
        }

        FichaFacturacion ficha = repositorio.buscarFichaPorGasolinera(
                conexionActiva.requerirCodigoGasolinera());

        if (ficha == null) {
            System.out.println("La estación no tiene ficha de facturación.");
        } else {
            System.out.println(ficha);
        }
    }

    /** Pide un código de equipo y comprueba que pertenece a la estación activa. */
    private Surtidor elegirSurtidorDeLaEstacion() {
        if (!conexionActiva.hayGasolineraActiva()) {
            System.out.println("No hay una gasolinera activa.");
            return null;
        }

        String codigo = conexionActiva.requerirCodigoGasolinera();
        List<Surtidor> surtidores = repositorio.leerSurtidores(codigo);

        if (surtidores.isEmpty()) {
            System.out.println("La estación no tiene surtidores registrados.");
            return null;
        }

        for (Surtidor surtidor : surtidores) {
            System.out.println(surtidor);
        }

        System.out.print("Código de equipo del surtidor: ");
        String codigoEquipo = gTexto.inTexto();

        // La búsqueda se hace dentro de la estación activa para no tocar equipos ajenos.
        for (Surtidor surtidor : surtidores) {
            if (surtidor.getCodigoEquipo().equals(codigoEquipo)) {
                return surtidor;
            }
        }

        System.out.println("Ese surtidor no pertenece a la estación activa.");
        return null;
    }

    /** Pequeño contenedor para distinguir datos fiscales nuevos de los ya existentes. */
    private static final class SeleccionDatosFiscales {
        private final DatosFiscales nuevos;
        private final String codigoExistente;

        private SeleccionDatosFiscales(DatosFiscales nuevos, String codigoExistente) {
            this.nuevos = nuevos;
            this.codigoExistente = codigoExistente;
        }

        private DatosFiscales getNuevos() {
            return nuevos;
        }

        private String getCodigoExistente() {
            return codigoExistente;
        }

        private String getCodigo() {
            return nuevos != null ? nuevos.getCodigoFiscal() : codigoExistente;
        }
    }

    public void displayMenu() {

        seleccionarGasolinera();

        // Sin estación activa no se pueden gestionar clientes, pagos ni surtidores.
        if (!conexionActiva.hayGasolineraActiva()) {
            System.out.println("No hay ninguna estación activa. El programa finalizará.");
            return;
        }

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
            System.out.println("7. Añadir un surtidor");
            System.out.println("8. Listar surtidores");
            System.out.println("9. Cambiar el estado de un surtidor");
            System.out.println("10. Retirar un surtidor");
            System.out.println("11. Mostrar la ficha de facturación");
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
                case 7: crearSurtidor();
                        break;
                case 8: listarSurtidores();
                        break;
                case 9: cambiarEstadoSurtidor();
                        break;
                case 10: retirarSurtidor();
                        break;
                case 11: mostrarFicha();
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
