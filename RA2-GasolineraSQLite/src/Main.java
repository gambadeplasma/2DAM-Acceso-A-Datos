import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Punto de entrada de la aplicación.
 * Abre una única conexión JDBC, prepara el esquema y delega en el menú.
 */
public class Main {

    public static void main(String[] args) {

        Path archivo = args.length == 0 ? Path.of("gasolinera.sqlite") : Path.of(args[0]);
        GestorConexion gConexion = new GestorConexion(archivo);

        if (!gConexion.verificarConexionSQLite()) {
            return;
        }

        // Una sola conexión compartida por todo el repositorio JDBC.
        try (Connection conexion = gConexion.conectarSQLite()) {

            RepositorioJDBC repositorio = new GestorSQLite(conexion);
            repositorio.crearEsquema();

            ConexionActiva conexionActiva = new ConexionActiva(conexion);
            Menu menu = new Menu(repositorio, conexionActiva);
            menu.displayMenu();

        } catch (SQLException e) {
            System.out.println("Error de base de datos: " + e.getMessage());
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
    }
}
