package EntitiesCreator.DataBaseAccess;

import EntitiesCreator.Classes.EntityClass;
import EntitiesCreator.Classes.OpResult;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Reads and writes entities (table {@code Terce}) and writes their client accounts (table {@code Conta}).
 *
 * <p>Every write is one transaction per entity: the {@code Terce} insert or update and the {@code Conta} insert
 * are committed together, or both are rolled back. A failure is logged and returned as
 * {@link OpResult.Type#SQL_ERROR}, so the run goes on with the next entity.
 *
 * <p>A new client account is a level-6 movement account ({@code Grau=6}, {@code EdeMov='true'}) whose parent
 * ({@code CContaMae}) is the account number minus its last 3 digits, i.e. the letter group.
 */
public class EntitiesInteraction {

    private static final Logger logger = Logger.getLogger(EntitiesInteraction.class.getName());

    private static final String queryAllEntities = "SELECT * FROM Terce";

    private static final String queryAddEntity = "INSERT INTO Terce (CIFis,Nome,CConC,CPais,TTer,TemIVA,DBTS) VALUES "+
            "(?,?,?,'PT',?,?,CONVERT(DATETIME2(0),getdate()))";
    private static final String queryUpdateClientAccountEntity = "UPDATE Terce SET CConc = ?, DBTS = CONVERT(DATETIME2(0),getdate()) "+
            "WHERE CIFis = ?";

    private static final String queryAddAccount = "INSERT INTO Conta (Cntb,CConta,Grau,NDigLastGrau,CContaMae,SAFTCTax,Descr,EdeMov,EStandard,DBTS) VALUES " +
            "('G',?,6,3,?,10,?,'true','N',CONVERT(DATETIME2(0),getdate()))";

    /**
     * Reads every entity in {@code Terce} (clients, suppliers and others), with its client account.
     *
     * @return the entities keyed by NIF ({@code CIFis}); the client account is {@code CConC}, possibly null or blank
     * @throws SQLException when the connection or the query fails
     */
    public static LinkedHashMap<String, EntityClass> getAllEntities() throws SQLException {
        LinkedHashMap<String, EntityClass> allEntities = new LinkedHashMap<>();

        Connection connection = SqlController.GetConnection();
        PreparedStatement pst = null;
        pst = connection.prepareStatement(queryAllEntities);

        ResultSet rs = pst.executeQuery();

        while (rs.next()) {
            EntityClass foundEntity = new EntityClass(rs.getString("CIFis"),rs.getString("Nome"));
            foundEntity.setClientAccount(rs.getString("CConC"));

            allEntities.put(foundEntity.getNif(),foundEntity);

        }
        // Exeções
        if (pst != null) {
            pst.close();
        }

        if (connection != null) {
            SqlController.CloseConnection(connection);
        }

        return allEntities;
    }

    /**
     * Creates a new entity in {@code Terce} (country {@code PT}, type and VAT flag from the NIF) and its client
     * account in {@code Conta}, in one transaction. The name is cut to 50 characters first.
     *
     * @param entityClass the entity, with its assigned client account
     * @return {@code SUCCESS} or {@code SQL_ERROR} (rolled back), with the entity as value
     * @throws SQLException when the connection can't be opened, or the rollback or close fails
     */
    public static OpResult<EntityClass> addEntity(EntityClass entityClass) throws SQLException {

        entityClass.trimName(); //Trim entity name to 50 char

        Connection connection = SqlController.GetConnection();
        PreparedStatement preparedStatementEntities = null;
        PreparedStatement preparedStatementAccounts = null;
        try {
            connection.setAutoCommit(false);
            //Insert Entity
            preparedStatementEntities = connection.prepareStatement(queryAddEntity);
            preparedStatementEntities.setString(1, entityClass.getNif());
            preparedStatementEntities.setString(2, entityClass.getName());
            preparedStatementEntities.setString(3, entityClass.getClientAccount());
            preparedStatementEntities.setString(4, entityClass.isColective() ? "C" : "S");
            preparedStatementEntities.setBoolean(5, entityClass.isColective());


            preparedStatementEntities.executeUpdate();

            //Insert Account
            preparedStatementAccounts = connection.prepareStatement(queryAddAccount);
            preparedStatementAccounts.setString(1, entityClass.getClientAccount());
            preparedStatementAccounts.setString(2, entityClass.getClientAccount().substring(0,entityClass.getClientAccount().length()-3));
            preparedStatementAccounts.setString(3, entityClass.getName());



            preparedStatementAccounts.executeUpdate();

            connection.commit();
            return new OpResult<>(OpResult.Type.SUCCESS,entityClass);
        }catch (SQLException e){
            logger.log(Level.SEVERE, "Insert failed, rolled back: " + entityClass, e);
            connection.rollback();
            return new OpResult<>(OpResult.Type.SQL_ERROR, entityClass);
        }finally {
            if (preparedStatementEntities != null) {
                preparedStatementEntities.close();
            }
            if (preparedStatementAccounts != null) {
                preparedStatementAccounts.close();
            }
            if (connection != null) {
                SqlController.CloseConnection(connection);
            }
        }

    }

    /**
     * Gives an existing entity (e.g. a supplier) a client account: sets {@code Terce.CConC} and creates the
     * account in {@code Conta}, in one transaction. The name, cut to 50 characters, becomes the account description.
     *
     * @param entityClass the existing entity, with its assigned client account
     * @return {@code SUCCESS} or {@code SQL_ERROR} (rolled back), with the entity as value
     * @throws SQLException when the connection can't be opened, or the rollback or close fails
     */
    public static OpResult<EntityClass> updateClientAccountEntity(EntityClass entityClass) throws SQLException {

        entityClass.trimName(); //Trim entity name to 50 char (it becomes the Conta description)

        Connection connection = SqlController.GetConnection();
        PreparedStatement preparedStatementEntities = null;
        PreparedStatement preparedStatementAccounts = null;

        try {
            connection.setAutoCommit(false);
            //Insert Entity
            preparedStatementEntities = connection.prepareStatement(queryUpdateClientAccountEntity);
            preparedStatementEntities.setString(1, entityClass.getClientAccount());
            preparedStatementEntities.setString(2, entityClass.getNif());


            preparedStatementEntities.executeUpdate();


            //Insert Account
            preparedStatementAccounts = connection.prepareStatement(queryAddAccount);
            preparedStatementAccounts.setString(1, entityClass.getClientAccount());
            preparedStatementAccounts.setString(2, entityClass.getClientAccount().substring(0,entityClass.getClientAccount().length()-3));
            preparedStatementAccounts.setString(3, entityClass.getName());


            preparedStatementAccounts.executeUpdate();
            connection.commit();

            return new OpResult<>(OpResult.Type.SUCCESS,entityClass);
        }catch (SQLException e){
            logger.log(Level.SEVERE, "Update failed, rolled back: " + entityClass, e);
            connection.rollback();
            return new OpResult<>(OpResult.Type.SQL_ERROR, entityClass);
        }finally {
            if (preparedStatementEntities != null) {
                preparedStatementEntities.close();
            }
            if (preparedStatementAccounts != null) {
                preparedStatementAccounts.close();
            }
            if (connection != null) {
                SqlController.CloseConnection(connection);
            }
        }
    }
}
