import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 * Repositorio JDBC de gasolineras, fichas, surtidores, datos fiscales,
 * clientes y pagos. Cumple la regla del CONTEXT.md: toda persistencia pasa
 * por el driver SQLite. Los datos de cada estación se filtran siempre por
 * su código interno, salvo el código de equipo del surtidor, que es global.
 */
public class GestorSQLite implements RepositorioJDBC {

    private static final String DDL_DATOS_FISCALES =
            "CREATE TABLE IF NOT EXISTS datos_fiscales (" +
            "codigo_fiscal TEXT PRIMARY KEY, " +
            "razon_social TEXT NOT NULL, " +
            "cif TEXT NOT NULL UNIQUE, " +
            "direccion_fiscal TEXT NOT NULL" +
            ")";

    private static final String DDL_GASOLINERA =
            "CREATE TABLE IF NOT EXISTS gasolinera (" +
            "codigo_interno TEXT PRIMARY KEY, " +
            "nombre TEXT NOT NULL, " +
            "direccion TEXT NOT NULL, " +
            "telefono TEXT NOT NULL, " +
            "fecha_apertura TEXT NOT NULL, " +
            "codigo_datos_fiscales TEXT REFERENCES datos_fiscales(codigo_fiscal)" +
            ")";

    private static final String DDL_FICHA =
            "CREATE TABLE IF NOT EXISTS ficha_facturacion (" +
            "codigo_configuracion TEXT PRIMARY KEY, " +
            "codigo_gasolinera TEXT NOT NULL UNIQUE REFERENCES gasolinera(codigo_interno), " +
            "serie_tickets TEXT NOT NULL, " +
            "siguiente_numero INTEGER NOT NULL CHECK (siguiente_numero > 0), " +
            "pie_justificante TEXT NOT NULL" +
            ")";

    private static final String DDL_SURTIDOR =
            "CREATE TABLE IF NOT EXISTS surtidor (" +
            "codigo_equipo TEXT PRIMARY KEY, " +
            "codigo_gasolinera TEXT NOT NULL REFERENCES gasolinera(codigo_interno), " +
            "numero_visible INTEGER NOT NULL CHECK (numero_visible > 0), " +
            "tipo_combustible TEXT NOT NULL, " +
            "estado_servicio TEXT NOT NULL, " +
            "UNIQUE (codigo_gasolinera, numero_visible)" +
            ")";

    private static final String DDL_CLIENTE =
            "CREATE TABLE IF NOT EXISTS cliente (" +
            "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
            "codigo_gasolinera TEXT NOT NULL REFERENCES gasolinera(codigo_interno), " +
            "nombre TEXT NOT NULL, " +
            "telefono TEXT NOT NULL, " +
            "matricula TEXT NOT NULL, " +
            "UNIQUE (codigo_gasolinera, matricula)" +
            ")";

    private static final String DDL_PAGO =
            "CREATE TABLE IF NOT EXISTS pago (" +
            "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
            "codigo_gasolinera TEXT NOT NULL REFERENCES gasolinera(codigo_interno), " +
            "id_cliente INTEGER NOT NULL REFERENCES cliente(id), " +
            "fecha TEXT NOT NULL, " +
            "importe REAL NOT NULL, " +
            "litros REAL NOT NULL, " +
            "combustible TEXT NOT NULL" +
            ")";

    /** Columnas comunes a todas las lecturas de gasolinera. */
    private static final String SELECT_GASOLINERA =
            "SELECT codigo_interno, nombre, direccion, telefono, fecha_apertura, codigo_datos_fiscales " +
            "FROM gasolinera";

    private final Connection conexion;

    public GestorSQLite(Connection conexion) {
        // GestorConexion ya activó PRAGMA foreign_keys = ON al abrir la conexión.
        this.conexion = conexion;
    }

    @Override
    public void crearEsquema() {
        // Se ejecuta al arrancar para que la base de datos vacía quede usable.
        // Primero se crean las tablas referenciadas y después las que tienen FK.
        try (Statement sentencia = conexion.createStatement()) {
            sentencia.execute(DDL_DATOS_FISCALES);
            sentencia.execute(DDL_GASOLINERA);
            // Una base creada antes de esta ampliación no tiene la columna opcional.
            anadirColumnaDatosFiscalesSiFalta();
            sentencia.execute(DDL_FICHA);
            sentencia.execute(DDL_SURTIDOR);
            sentencia.execute(DDL_CLIENTE);
            sentencia.execute(DDL_PAGO);
        } catch (SQLException e) {
            System.out.println("No se ha podido crear el esquema: " + e.getMessage());
        }
    }

    /** Añade la columna opcional de datos fiscales a una gasolinera antigua, si no existe. */
    private void anadirColumnaDatosFiscalesSiFalta() throws SQLException {
        boolean existeColumna = false;
        try (Statement sentencia = conexion.createStatement();
             ResultSet columnas = sentencia.executeQuery("PRAGMA table_info(gasolinera)")) {
            while (columnas.next()) {
                if ("codigo_datos_fiscales".equals(columnas.getString("name"))) {
                    existeColumna = true;
                    break;
                }
            }
        }

        if (!existeColumna) {
            try (Statement sentencia = conexion.createStatement()) {
                sentencia.execute("ALTER TABLE gasolinera ADD COLUMN codigo_datos_fiscales TEXT " +
                        "REFERENCES datos_fiscales(codigo_fiscal)");
            }
        }
    }

    /** Construye una entidad de gasolinera a partir de la fila actual del ResultSet. */
    private Gasolinera gasolineraDe(ResultSet resultados) throws SQLException {
        return new Gasolinera(
                resultados.getString("codigo_interno"),
                resultados.getString("nombre"),
                resultados.getString("direccion"),
                resultados.getString("telefono"),
                // La fecha se guarda como texto ISO y se reconstruye como LocalDate.
                LocalDate.parse(resultados.getString("fecha_apertura")),
                resultados.getString("codigo_datos_fiscales"));
    }

    @Override
    public List<Gasolinera> leerGasolineras() {
        List<Gasolinera> gasolineras = new ArrayList<>();
        String sql = SELECT_GASOLINERA + " ORDER BY nombre";

        try (PreparedStatement sentencia = conexion.prepareStatement(sql);
             ResultSet resultados = sentencia.executeQuery()) {

            while (resultados.next()) {
                gasolineras.add(gasolineraDe(resultados));
            }
        } catch (SQLException e) {
            System.out.println("No se han podido leer las gasolineras: " + e.getMessage());
        }

        return gasolineras;
    }

    @Override
    public void guardarAltaEstacion(AltaEstacion alta) {
        // La validación del DTO ya se hizo en su constructor; aquí se comprueba
        // que el código fiscal existente sea real antes de empezar la transacción.
        if (alta.getCodigoDatosFiscalesExistente() != null
                && buscarDatosFiscales(alta.getCodigoDatosFiscalesExistente()) == null) {
            throw new IllegalArgumentException("No existen unos datos fiscales con ese código");
        }

        boolean autoCommitPrevio;
        try {
            autoCommitPrevio = conexion.getAutoCommit();
        } catch (SQLException e) {
            throw new IllegalStateException("No se ha podido leer el modo de transacción", e);
        }

        try {
            // Una sola transacción: si falla la ficha o cualquier surtidor,
            // el rollback impide dejar una estación incompleta.
            conexion.setAutoCommit(false);

            // Los datos fiscales nuevos se insertan antes que la gasolinera
            // porque la clave foránea de la estación apunta a ellos.
            if (alta.getDatosFiscalesNuevos() != null) {
                insertarDatosFiscales(alta.getDatosFiscalesNuevos());
            }
            insertarGasolinera(alta.getGasolinera());
            insertarFicha(alta.getFicha());
            for (Surtidor surtidor : alta.getSurtidores()) {
                insertarSurtidor(surtidor);
            }

            conexion.commit();
        } catch (SQLException e) {
            try {
                conexion.rollback();
            } catch (SQLException rollbackError) {
                System.out.println("No se ha podido deshacer el alta: " + rollbackError.getMessage());
            }
            throw new IllegalStateException("No se ha podido completar el alta de la estación: "
                    + e.getMessage(), e);
        } finally {
            // Se devuelve la conexión a su modo original para no afectar a otras operaciones.
            try {
                conexion.setAutoCommit(autoCommitPrevio);
            } catch (SQLException e) {
                System.out.println("No se ha podido restaurar el modo de transacción: " + e.getMessage());
            }
        }
    }

    /** Inserta la estación dentro de la transacción de alta. */
    private void insertarGasolinera(Gasolinera gasolinera) throws SQLException {
        String sql = "INSERT INTO gasolinera " +
                "(codigo_interno, nombre, direccion, telefono, fecha_apertura, codigo_datos_fiscales) " +
                "VALUES (?, ?, ?, ?, ?, ?)";

        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, gasolinera.getCodigoInterno());
            sentencia.setString(2, gasolinera.getNombre());
            sentencia.setString(3, gasolinera.getDireccion());
            sentencia.setString(4, gasolinera.getTelefono());
            sentencia.setString(5, gasolinera.getFechaApertura().toString());
            sentencia.setString(6, gasolinera.getCodigoDatosFiscales());
            sentencia.executeUpdate();
        }
    }

    /** Inserta unos datos fiscales nuevos dentro de la transacción de alta. */
    private void insertarDatosFiscales(DatosFiscales datosFiscales) throws SQLException {
        String sql = "INSERT INTO datos_fiscales " +
                "(codigo_fiscal, razon_social, cif, direccion_fiscal) VALUES (?, ?, ?, ?)";

        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, datosFiscales.getCodigoFiscal());
            sentencia.setString(2, datosFiscales.getRazonSocial());
            sentencia.setString(3, datosFiscales.getCif());
            sentencia.setString(4, datosFiscales.getDireccionFiscal());
            sentencia.executeUpdate();
        }
    }

    /** Inserta la ficha 1:1 dentro de la transacción de alta. */
    private void insertarFicha(FichaFacturacion ficha) throws SQLException {
        String sql = "INSERT INTO ficha_facturacion " +
                "(codigo_configuracion, codigo_gasolinera, serie_tickets, siguiente_numero, pie_justificante) " +
                "VALUES (?, ?, ?, ?, ?)";

        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, ficha.getCodigoConfiguracion());
            sentencia.setString(2, ficha.getCodigoGasolinera());
            sentencia.setString(3, ficha.getSerieTickets());
            sentencia.setInt(4, ficha.getSiguienteNumero());
            sentencia.setString(5, ficha.getTextoPieJustificante());
            sentencia.executeUpdate();
        }
    }

    /** Inserta un surtidor con su estación ya asignada. */
    private void insertarSurtidor(Surtidor surtidor) throws SQLException {
        String sql = "INSERT INTO surtidor " +
                "(codigo_equipo, codigo_gasolinera, numero_visible, tipo_combustible, estado_servicio) " +
                "VALUES (?, ?, ?, ?, ?)";

        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, surtidor.getCodigoEquipo());
            sentencia.setString(2, surtidor.getCodigoGasolinera());
            sentencia.setInt(3, surtidor.getNumeroVisible());
            sentencia.setString(4, surtidor.getTipoCombustible().name());
            sentencia.setString(5, surtidor.getEstadoServicio().name());
            sentencia.executeUpdate();
        }
    }

    @Override
    public Gasolinera buscarGasolinera(String codigoInterno) {
        String sql = SELECT_GASOLINERA + " WHERE codigo_interno = ?";

        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, codigoInterno);
            try (ResultSet resultados = sentencia.executeQuery()) {
                if (resultados.next()) {
                    return gasolineraDe(resultados);
                }
            }
        } catch (SQLException e) {
            System.out.println("No se ha podido buscar la gasolinera: " + e.getMessage());
        }

        return null;
    }

    @Override
    public List<DatosFiscales> leerDatosFiscales() {
        List<DatosFiscales> datosFiscales = new ArrayList<>();
        String sql = "SELECT codigo_fiscal, razon_social, cif, direccion_fiscal " +
                "FROM datos_fiscales ORDER BY razon_social";

        try (PreparedStatement sentencia = conexion.prepareStatement(sql);
             ResultSet resultados = sentencia.executeQuery()) {
            while (resultados.next()) {
                datosFiscales.add(new DatosFiscales(
                        resultados.getString("codigo_fiscal"),
                        resultados.getString("razon_social"),
                        resultados.getString("cif"),
                        resultados.getString("direccion_fiscal")));
            }
        } catch (SQLException e) {
            System.out.println("No se han podido leer los datos fiscales: " + e.getMessage());
        }

        return datosFiscales;
    }

    @Override
    public DatosFiscales buscarDatosFiscales(String codigoFiscal) {
        String sql = "SELECT codigo_fiscal, razon_social, cif, direccion_fiscal " +
                "FROM datos_fiscales WHERE codigo_fiscal = ?";

        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, codigoFiscal);
            try (ResultSet resultados = sentencia.executeQuery()) {
                if (resultados.next()) {
                    return new DatosFiscales(
                            resultados.getString("codigo_fiscal"),
                            resultados.getString("razon_social"),
                            resultados.getString("cif"),
                            resultados.getString("direccion_fiscal"));
                }
            }
        } catch (SQLException e) {
            System.out.println("No se han podido buscar los datos fiscales: " + e.getMessage());
        }

        return null;
    }

    @Override
    public FichaFacturacion buscarFichaPorGasolinera(String codigoGasolinera) {
        String sql = "SELECT codigo_configuracion, codigo_gasolinera, serie_tickets, " +
                "siguiente_numero, pie_justificante FROM ficha_facturacion WHERE codigo_gasolinera = ?";

        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, codigoGasolinera);
            try (ResultSet resultados = sentencia.executeQuery()) {
                if (resultados.next()) {
                    return new FichaFacturacion(
                            resultados.getString("codigo_configuracion"),
                            resultados.getString("codigo_gasolinera"),
                            resultados.getString("serie_tickets"),
                            resultados.getInt("siguiente_numero"),
                            resultados.getString("pie_justificante"));
                }
            }
        } catch (SQLException e) {
            System.out.println("No se ha podido buscar la ficha de facturación: " + e.getMessage());
        }

        return null;
    }

    @Override
    public List<Surtidor> leerSurtidores(String codigoGasolinera) {
        List<Surtidor> surtidores = new ArrayList<>();
        String sql = "SELECT codigo_equipo, codigo_gasolinera, numero_visible, " +
                "tipo_combustible, estado_servicio FROM surtidor " +
                "WHERE codigo_gasolinera = ? ORDER BY numero_visible";

        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, codigoGasolinera);
            try (ResultSet resultados = sentencia.executeQuery()) {
                while (resultados.next()) {
                    surtidores.add(new Surtidor(
                            resultados.getString("codigo_equipo"),
                            resultados.getString("codigo_gasolinera"),
                            resultados.getInt("numero_visible"),
                            Combustible.valueOf(resultados.getString("tipo_combustible")),
                            EstadoSurtidor.valueOf(resultados.getString("estado_servicio"))));
                }
            }
        } catch (SQLException e) {
            System.out.println("No se han podido leer los surtidores: " + e.getMessage());
        }

        return surtidores;
    }

    @Override
    public void guardarSurtidor(Surtidor surtidor) {
        try {
            insertarSurtidor(surtidor);
        } catch (SQLException e) {
            // La BD rechaza códigos globales repetidos y números visibles duplicados.
            throw new IllegalStateException("No se ha podido guardar el surtidor: " + e.getMessage(), e);
        }
    }

    @Override
    public void actualizarEstadoSurtidor(String codigoEquipo, EstadoSurtidor estado) {
        String sql = "UPDATE surtidor SET estado_servicio = ? WHERE codigo_equipo = ?";

        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, estado.name());
            sentencia.setString(2, codigoEquipo);
            if (sentencia.executeUpdate() == 0) {
                throw new IllegalArgumentException("No existe un surtidor con ese código de equipo");
            }
        } catch (SQLException e) {
            throw new IllegalStateException("No se ha podido cambiar el estado del surtidor: "
                    + e.getMessage(), e);
        }
    }

    @Override
    public boolean eliminarSurtidor(String codigoEquipo) {
        String sqlCount = "SELECT codigo_gasolinera FROM surtidor WHERE codigo_equipo = ?";
        String sqlDelete = "DELETE FROM surtidor WHERE codigo_equipo = ?";

        try {
            String codigoGasolinera;
            try (PreparedStatement sentencia = conexion.prepareStatement(sqlCount)) {
                sentencia.setString(1, codigoEquipo);
                try (ResultSet resultados = sentencia.executeQuery()) {
                    if (!resultados.next()) {
                        throw new IllegalArgumentException("No existe un surtidor con ese código de equipo");
                    }
                    codigoGasolinera = resultados.getString("codigo_gasolinera");
                }
            }

            // Antes de borrar se comprueba la regla de negocio: la estación
            // nunca puede quedarse sin ningún surtidor registrado.
            try (PreparedStatement sentencia = conexion.prepareStatement(
                    "SELECT COUNT(*) FROM surtidor WHERE codigo_gasolinera = ?")) {
                sentencia.setString(1, codigoGasolinera);
                try (ResultSet resultados = sentencia.executeQuery()) {
                    resultados.next();
                    if (resultados.getInt(1) <= 1) {
                        return false;
                    }
                }
            }

            try (PreparedStatement sentencia = conexion.prepareStatement(sqlDelete)) {
                sentencia.setString(1, codigoEquipo);
                return sentencia.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("No se ha podido eliminar el surtidor: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Cliente> leerClientes(String codigoGasolinera) {
        List<Cliente> clientes = new ArrayList<>();
        String sql = "SELECT id, nombre, telefono, matricula FROM cliente " +
                "WHERE codigo_gasolinera = ? ORDER BY id";

        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, codigoGasolinera);
            try (ResultSet resultados = sentencia.executeQuery()) {
                while (resultados.next()) {
                    clientes.add(new Cliente(
                            resultados.getInt("id"),
                            resultados.getString("nombre"),
                            resultados.getString("telefono"),
                            resultados.getString("matricula")));
                }
            }
        } catch (SQLException e) {
            System.out.println("No se han podido leer los clientes: " + e.getMessage());
        }

        return clientes;
    }

    @Override
    public void guardarCliente(String codigoGasolinera, Cliente cliente) {
        String sql = "INSERT INTO cliente (codigo_gasolinera, nombre, telefono, matricula) " +
                "VALUES (?, ?, ?, ?)";

        try (PreparedStatement sentencia = conexion.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {
            sentencia.setString(1, codigoGasolinera);
            sentencia.setString(2, cliente.getNombre());
            sentencia.setString(3, cliente.getTlf());
            sentencia.setString(4, cliente.getMatricula());
            sentencia.executeUpdate();

            // La BD asigna el ID; se copia al objeto para que la capa de dominio lo conozca.
            try (ResultSet claves = sentencia.getGeneratedKeys()) {
                if (claves.next()) {
                    cliente.setID(claves.getInt(1));
                }
            }
        } catch (SQLException e) {
            System.out.println("No se ha podido guardar el cliente: " + e.getMessage());
        }
    }

    @Override
    public List<Pago> leerPagos(String codigoGasolinera) {
        List<Pago> pagos = new ArrayList<>();
        String sql = "SELECT id, id_cliente, fecha, importe, litros, combustible FROM pago " +
                "WHERE codigo_gasolinera = ? ORDER BY id";

        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, codigoGasolinera);
            try (ResultSet resultados = sentencia.executeQuery()) {
                while (resultados.next()) {
                    java.util.Date fecha = java.sql.Date.valueOf(resultados.getString("fecha"));
                    pagos.add(new Pago(
                            resultados.getInt("id"),
                            resultados.getInt("id_cliente"),
                            fecha,
                            resultados.getDouble("importe"),
                            resultados.getDouble("litros"),
                            Combustible.valueOf(resultados.getString("combustible"))));
                }
            }
        } catch (SQLException e) {
            System.out.println("No se han podido leer los pagos: " + e.getMessage());
        }

        return pagos;
    }

    @Override
    public void guardarPago(String codigoGasolinera, Pago pago) {
        String sql = "INSERT INTO pago " +
                "(codigo_gasolinera, id_cliente, fecha, importe, litros, combustible) " +
                "VALUES (?, ?, ?, ?, ?, ?)";

        // Se guarda la fecha como texto ISO para poder reconstruirla sin ambigüedad.
        String fecha = pago.getFecha().toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
                .toString();

        try (PreparedStatement sentencia = conexion.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {
            sentencia.setString(1, codigoGasolinera);
            sentencia.setInt(2, pago.getIDcliente());
            sentencia.setString(3, fecha);
            sentencia.setDouble(4, pago.getImporte());
            sentencia.setDouble(5, pago.getLitros());
            sentencia.setString(6, pago.getCombustible().name());
            sentencia.executeUpdate();

            // La BD asigna el ID; se copia al objeto igual que en guardarCliente.
            try (ResultSet claves = sentencia.getGeneratedKeys()) {
                if (claves.next()) {
                    pago.setID(claves.getInt(1));
                }
            }
        } catch (SQLException e) {
            System.out.println("No se ha podido guardar el pago: " + e.getMessage());
        }
    }
}
