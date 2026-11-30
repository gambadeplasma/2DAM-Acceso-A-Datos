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
 * Repositorio JDBC de gasolineras, clientes y pagos.
 * Cumple la regla del CONTEXT.md: toda persistencia pasa por el driver SQLite.
 * Las consultas de clientes y pagos se filtran siempre por gasolinera.
 */
public class GestorSQLite implements RepositorioJDBC {

    private static final String DDL_GASOLINERA =
            "CREATE TABLE IF NOT EXISTS gasolinera (" +
            "codigo_interno TEXT PRIMARY KEY, " +
            "nombre TEXT NOT NULL, " +
            "direccion TEXT NOT NULL, " +
            "telefono TEXT NOT NULL, " +
            "fecha_apertura TEXT NOT NULL" +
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

    private final Connection conexion;

    public GestorSQLite(Connection conexion) {
        // GestorConexion ya activó PRAGMA foreign_keys = ON al abrir la conexión.
        this.conexion = conexion;
    }

    @Override
    public void crearEsquema() {
        // Se ejecuta al arrancar para que la base de datos vacía quede usable.
        try (Statement sentencia = conexion.createStatement()) {
            sentencia.execute(DDL_GASOLINERA);
            sentencia.execute(DDL_CLIENTE);
            sentencia.execute(DDL_PAGO);
        } catch (SQLException e) {
            System.out.println("No se ha podido crear el esquema: " + e.getMessage());
        }
    }

    @Override
    public List<Gasolinera> leerGasolineras() {
        List<Gasolinera> gasolineras = new ArrayList<>();
        String sql = "SELECT codigo_interno, nombre, direccion, telefono, fecha_apertura " +
                "FROM gasolinera ORDER BY nombre";

        try (PreparedStatement sentencia = conexion.prepareStatement(sql);
             ResultSet resultados = sentencia.executeQuery()) {

            while (resultados.next()) {
                // La fecha se guarda como texto ISO y se reconstruye como LocalDate.
                gasolineras.add(new Gasolinera(
                        resultados.getString("codigo_interno"),
                        resultados.getString("nombre"),
                        resultados.getString("direccion"),
                        resultados.getString("telefono"),
                        LocalDate.parse(resultados.getString("fecha_apertura"))));
            }
        } catch (SQLException e) {
            System.out.println("No se han podido leer las gasolineras: " + e.getMessage());
        }

        return gasolineras;
    }

    @Override
    public void guardarGasolinera(Gasolinera gasolinera) {
        String sql = "INSERT INTO gasolinera " +
                "(codigo_interno, nombre, direccion, telefono, fecha_apertura) " +
                "VALUES (?, ?, ?, ?, ?)";

        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, gasolinera.getCodigoInterno());
            sentencia.setString(2, gasolinera.getNombre());
            sentencia.setString(3, gasolinera.getDireccion());
            sentencia.setString(4, gasolinera.getTelefono());
            sentencia.setString(5, gasolinera.getFechaApertura().toString());
            sentencia.executeUpdate();
        } catch (SQLException e) {
            System.out.println("No se ha podido guardar la gasolinera: " + e.getMessage());
        }
    }

    @Override
    public Gasolinera buscarGasolinera(String codigoInterno) {
        String sql = "SELECT codigo_interno, nombre, direccion, telefono, fecha_apertura " +
                "FROM gasolinera WHERE codigo_interno = ?";

        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, codigoInterno);
            try (ResultSet resultados = sentencia.executeQuery()) {
                if (resultados.next()) {
                    return new Gasolinera(
                            resultados.getString("codigo_interno"),
                            resultados.getString("nombre"),
                            resultados.getString("direccion"),
                            resultados.getString("telefono"),
                            LocalDate.parse(resultados.getString("fecha_apertura")));
                }
            }
        } catch (SQLException e) {
            System.out.println("No se ha podido buscar la gasolinera: " + e.getMessage());
        }

        return null;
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
