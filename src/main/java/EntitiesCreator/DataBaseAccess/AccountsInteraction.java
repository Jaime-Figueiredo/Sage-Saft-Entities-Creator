package EntitiesCreator.DataBaseAccess;

import EntitiesCreator.Classes.Account;
import EntitiesCreator.Classes.EntityClass;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;

public class AccountsInteraction {

    private static final String queryAllAccountsStartingWith = "SELECT * from Conta WHERE CConta LIKE ? AND CConta NOT LIKE ? ORDER BY CConta ASC";

    public static Account getAllAccountsFrom21() throws SQLException {
        Account account = new Account( "21", "Clientes");
        Connection connection = SqlController.GetConnection();
        PreparedStatement pst = null;
        pst = connection.prepareStatement(queryAllAccountsStartingWith);
        pst.setString(1, "21%");
        pst.setString(2, "21");
        ResultSet rs = pst.executeQuery();

        while (rs.next()) {
                account.addSubAccount(new Account(rs.getString("CConta"),rs.getString("Descr")));
        }
        // Exeções
        if (pst != null) {
            pst.close();
        }

        if (connection != null) {
            SqlController.CloseConnection(connection);
        }

        return account;
    }
}
