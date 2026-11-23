package EntitiesCreator.Processing;

import EntitiesCreator.Classes.Account;
import EntitiesCreator.Classes.EntityClass;
import EntitiesCreator.DataBaseAccess.AccountsInteraction;
import EntitiesCreator.FileAccess.Config;
import com.opencsv.CSVReader;
import com.opencsv.exceptions.CsvValidationException;

import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

public class AccountsProcessing {

    private static Config config = Config.getInstance();

    private static  Account clientsAccount = null;

    private static final LinkedHashMap<String,String> LastClientAccounts = new LinkedHashMap<>();
    private static final LinkedHashMap<String,Account> AccountsToCreateManually = new LinkedHashMap<>();



    public static void processAccounts() throws CsvValidationException, IOException, SQLException {
        if(config.isGetDataViaSQL()){
            readExistingAccountsSQL();
        }else {
            readExistingAccounts(new File(config.getInputAccountPlanFilePath()));
        }
    }
    private static void readExistingAccountsSQL() throws SQLException {

        clientsAccount = AccountsInteraction.getAllAccountsFrom21();
    }
    private static void readExistingAccounts(File file) throws IOException, CsvValidationException {
        Account account = new Account( "21", "Clientes");

        CSVReader csvReader = new CSVReader(new FileReader(file));
        String[] values;
        boolean firstLine = config.isSkipInputFilesFirstLine();
        while ((values = csvReader.readNext()) != null) {
            if (!firstLine) {
                //values[17] -> Account Number / values[18] -> Account Name
                if (!values[17].equals("21") && values[17].startsWith("21")){
                    account.addSubAccount(new Account(values[17],values[18]));
                } else if (values[17].startsWith("22")) {
                    break;
                }
            }else{
                firstLine = false;
            }
        }
        clientsAccount = account;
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
            if (lastAccount == null) {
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
