package EntitiesCreator.DataBaseAccess;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Opens and closes JDBC connections to SQL Server. There is no pool: each read or write opens its own
 * connection and closes it when done.
 *
 * <p>The connection is not encrypted ({@code Encrypt=False}); see risk S3 in the README.
 */
public class SqlController {

    //<editor-fold desc="Variáveis" defaultstate="collapsed">
    private static final Logger logger = Logger.getLogger(SqlController.class.getName());
    private static String connectionUrl = "";


    //</editor-fold>
    //<editor-fold desc="Funções Principais" defaultstate="collapsed">


    /**
     * Sets the connection parameters used by every later {@link #GetConnection()}. Doesn't connect.
     *
     * @param ip       SQL Server host, with the instance or port if needed (e.g. {@code SERVER\SQLEXPRESS})
     * @param name     database name (e.g. {@code LEL2026ACtb})
     * @param login    SQL Server login
     * @param password SQL Server password (already decrypted)
     */
    public static void SetConnectionParameters(String ip, String name, String login, String password) {
        connectionUrl = String.format("jdbc:sqlserver://%s;database=%s;user=%s;password=%s;loginTimeout=50;Encrypt=False;TrustServerCertificate=True", ip, name, login, password);

    }

    /**
     * Opens a new connection. The caller closes it with {@link #CloseConnection(Connection)}.
     *
     * @return a new, open connection
     * @throws SQLException when the server can't be reached or the login fails
     */
    public static Connection GetConnection() throws SQLException {

        return DriverManager.getConnection(connectionUrl);
    }

    /**
     * Closes a connection opened by {@link #GetConnection()}. A failure is logged, not thrown.
     *
     * @param conn the connection; {@code null} or already closed is fine
     */
    public static void CloseConnection(Connection conn) {
        if (conn != null) {
            try {
                if (!conn.isClosed()) {
                    conn.close();
                }
            } catch (SQLException ex) {
                logger.log(Level.WARNING, "Cannot close connection", ex);
            }
        }
    }
}
