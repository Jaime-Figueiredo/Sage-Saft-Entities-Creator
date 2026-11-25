package EntitiesCreator.DataBaseAccess;

import EntitiesCreator.Classes.Account;
import EntitiesCreator.Classes.EntityClass;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;

/**
 * Reads the chart of accounts (table {@code Conta}). Read-only: new accounts are written by
 * {@link EntitiesInteraction}, in the same transaction as their entity.
 */
public class AccountsInteraction {

    private static final String queryAllAccountsStartingWith = "SELECT * from Conta WHERE CConta LIKE ? AND CConta NOT LIKE ? ORDER BY CConta ASC";

    /**
     * Reads every account under {@code 21} (clients), in ascending order, and builds the tree.
     *
     * @return a root account {@code 21 Clientes} holding all {@code 21…} accounts as a tree
     *         ({@code 21} → {@code 211} → {@code 2111} → {@code 21111} → letter groups → client accounts)
     * @throws SQLException when the connection or the query fails
     */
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
