package EntitiesCreator.DataBaseAccess;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class SqlController {

    //<editor-fold desc="Variáveis" defaultstate="collapsed">
    private static final Logger logger = Logger.getLogger(SqlController.class.getName());
    private static String connectionUrl = "";


    //</editor-fold>
    //<editor-fold desc="Funções Principais" defaultstate="collapsed">


    /**
     * Função para configurar a conexão a base de dados e testa-la.
     *
     * @param ip Database IP Address
     * @param name Database Name
     * @param login Database Login Username
     * @param password Database Login Password
     */
    public static void SetConnectionParameters(String ip, String name, String login, String password) {
        connectionUrl = String.format("jdbc:sqlserver://%s;database=%s;user=%s;password=%s;loginTimeout=50;Encrypt=False;TrustServerCertificate=True", ip, name, login, password);

    }

    /**
     * Obter a conexão ao banco de dados.
     *
     * @return Connection
     */
    public static Connection GetConnection() throws SQLException {

        return DriverManager.getConnection(connectionUrl);
    }

    /**
     * Fechar a conexão a partir de Connection.
     *
     * @param conn Connection criar pelo GetConnection().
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
