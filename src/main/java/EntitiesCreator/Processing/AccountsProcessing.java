package EntitiesCreator.Processing;

import EntitiesCreator.Classes.Account;
import EntitiesCreator.Classes.EntityClass;
import EntitiesCreator.DataBaseAccess.AccountsInteraction;
import java.sql.SQLException;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

public class AccountsProcessing {

    private static  Account clientsAccount = null;

    private static final LinkedHashMap<String,String> LastClientAccounts = new LinkedHashMap<>();
    private static final LinkedHashMap<String,Account> AccountsToCreateManually = new LinkedHashMap<>();



    public static void processAccounts() throws SQLException {
        clientsAccount = AccountsInteraction.getAllAccountsFrom21();
    }

    public static void filterLastAccounts() {
        Account nationalMarketAccount = clientsAccount.getAccountByNumber("21111");
        if (nationalMarketAccount != null) {

            for (String key : nationalMarketAccount.getSubAccounts().keySet()) {
                Account lastClientAccount = nationalMarketAccount.getSubAccounts().get(key).getLastSubAccount();
                String accountLetter = nationalMarketAccount.getSubAccounts().get(key).getName().stripIndent().substring(9, 10).toLowerCase();
                if (lastClientAccount ==null){
                    LastClientAccounts.put(accountLetter, nationalMarketAccount.getSubAccounts().get(key).getNumber()+"000");

                }else{
                    LastClientAccounts.put(accountLetter, lastClientAccount.getNumber());

                }
            }
        }else {
            throw new RuntimeException("National Market Clients Account (21111) not found in account plan.");
        }
    }

    public static void matchAccountsToClients() {

        Iterator<Map.Entry<String, EntityClass>> iterator = EntitiesProcessing.getEntitiesInternal().entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, EntityClass> entry = iterator.next();
            String clientLetter = entry.getValue().getName().substring(0, 1).toLowerCase();
            String lastAccount = LastClientAccounts.get(clientLetter);
            if (lastAccount == null || lastAccount.endsWith("999")) {
                EntitiesProcessing.getEntitiesExternal().put(entry.getKey(), entry.getValue());
                iterator.remove();
                continue;
            }
            lastAccount = String.valueOf(Integer.parseInt(lastAccount) + 1);
            EntitiesProcessing.getEntitiesToCreateAccounts().put(entry.getKey(), entry.getValue().setClientAccount(lastAccount));
            LastClientAccounts.put(clientLetter, lastAccount);
        }

        Iterator<Map.Entry<String, EntityClass>> iterator2 = EntitiesProcessing.getEntitiesToAddClientAccounts().entrySet().iterator();
        while (iterator2.hasNext()) {
            Map.Entry<String, EntityClass> entry = iterator2.next();
            String clientLetter = entry.getValue().getName().substring(0, 1).toLowerCase();
            String lastAccount = LastClientAccounts.get(clientLetter);
            if (lastAccount == null || lastAccount.endsWith("999")) { // T6: letter group full -> manual
                EntitiesProcessing.getEntitiesToAddClientAccountsManually().put(entry.getKey(), entry.getValue());
                iterator2.remove();
                continue;
            }
            lastAccount = String.valueOf(Integer.parseInt(lastAccount) + 1);
            EntitiesProcessing.getEntitiesToUpdateAccounts().put(entry.getKey(), entry.getValue().setClientAccount(lastAccount));
            LastClientAccounts.put(clientLetter, lastAccount);
        }
    }
}
