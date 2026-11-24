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

public class EntitiesInteraction {

    private static final Logger logger = Logger.getLogger(EntitiesInteraction.class.getName());

    private static final String queryAllEntities = "SELECT * FROM Terce";

    private static final String queryAddEntity = "INSERT INTO Terce (CIFis,Nome,CConC,CPais,TTer,TemIVA,DBTS) VALUES "+
            "(?,?,?,'PT',?,?,CONVERT(DATETIME2(0),getdate()))";
    private static final String queryUpdateClientAccountEntity = "UPDATE Terce SET CConc = ?, DBTS = CONVERT(DATETIME2(0),getdate()) "+
            "WHERE CIFis = ?";

    private static final String queryAddAccount = "INSERT INTO Conta (Cntb,CConta,Grau,NDigLastGrau,CContaMae,SAFTCTax,Descr,EdeMov,EStandard,DBTS) VALUES " +
            "('G',?,6,3,?,10,?,'true','N',CONVERT(DATETIME2(0),getdate()))";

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
