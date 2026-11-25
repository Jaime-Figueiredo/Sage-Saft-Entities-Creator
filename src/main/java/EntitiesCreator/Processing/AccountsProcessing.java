package EntitiesCreator.Processing;

import EntitiesCreator.Classes.Account;
import EntitiesCreator.Classes.EntityClass;
import EntitiesCreator.DataBaseAccess.AccountsInteraction;
import java.sql.SQLException;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Assigns client account numbers.
 *
 * <p>Reads the {@code 21…} accounts, finds the last client account of each letter group under {@code 21111}
 * (groups must be named {@code Clientes X}), and gives each entity to create or update the next number in the
 * group of its name's first letter. Entities with no matching group, or whose group is full ({@code …999}), are
 * moved to the manual lists of {@link EntitiesProcessing}.
 *
 * <p>Call order: {@link #processAccounts()}, {@link #filterLastAccounts()}, {@link #matchAccountsToClients()}.
 */
public class AccountsProcessing {

    /** A letter group under 21111 must be named "Clientes X", X being one letter (T5). */
    private static final Pattern CLIENT_GROUP_NAME = Pattern.compile("^\\s*Clientes\\s+(\\p{L})\\s*$", Pattern.CASE_INSENSITIVE);

    private static  Account clientsAccount = null;

    private static final LinkedHashMap<String,String> LastClientAccounts = new LinkedHashMap<>();
    private static final LinkedHashMap<String,Account> AccountsToCreateManually = new LinkedHashMap<>();
    private static final LinkedHashMap<String,Account> InvalidClientGroups = new LinkedHashMap<>();



    /**
     * Reads the client accounts ({@code 21…}) from {@code Conta}.
     *
     * @throws SQLException when the database can't be read
     */
    public static void processAccounts() throws SQLException {
        clientsAccount = AccountsInteraction.getAllAccountsFrom21();
    }

    /**
     * Groups under 21111 whose name is not "Clientes X"; they are left out of the numbering and reported.
     *
     * @return the groups, keyed by account number
     */
    public static LinkedHashMap<String, Account> getInvalidClientGroups() {
        return InvalidClientGroups;
    }

    /**
     * Finds the last client account of each {@code Clientes X} group under {@code 21111}; an empty group starts
     * at group number + {@code 000}. Groups with another name go to {@link #getInvalidClientGroups()}.
     *
     * @throws RuntimeException when account {@code 21111} doesn't exist
     */
    public static void filterLastAccounts() {
        Account nationalMarketAccount = clientsAccount.getAccountByNumber("21111");
        if (nationalMarketAccount != null) {

            for (Account group : nationalMarketAccount.getSubAccounts().values()) {
                String accountLetter = groupLetter(group.getName());
                if (accountLetter == null) {
                    InvalidClientGroups.put(group.getNumber(), group);
                    continue;
                }
                Account lastClientAccount = group.getLastSubAccount();
                if (lastClientAccount ==null){
                    LastClientAccounts.put(accountLetter, group.getNumber()+"000");
                }else{
                    LastClientAccounts.put(accountLetter, lastClientAccount.getNumber());
                }
            }
        }else {
            throw new RuntimeException("National Market Clients Account (21111) not found in account plan.");
        }
    }

    /**
     * Assigns the next account number of the matching letter group to each entity to create (from
     * {@code EntitiesInternal}) and to each existing entity that needs a client account (from
     * {@code EntitiesToAddClientAccounts}). Entities that get no number go to the external or manual list.
     */
    public static void matchAccountsToClients() {

        Iterator<Map.Entry<String, EntityClass>> iterator = EntitiesProcessing.getEntitiesInternal().entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, EntityClass> entry = iterator.next();
            String clientLetter = clientLetter(entry.getValue().getName());
            String nextAccount = nextAccount(clientLetter == null ? null : LastClientAccounts.get(clientLetter));
            if (nextAccount == null) {
                EntitiesProcessing.getEntitiesExternal().put(entry.getKey(), entry.getValue());
                iterator.remove();
                continue;
            }
            EntitiesProcessing.getEntitiesToCreateAccounts().put(entry.getKey(), entry.getValue().setClientAccount(nextAccount));
            LastClientAccounts.put(clientLetter, nextAccount);
        }

        Iterator<Map.Entry<String, EntityClass>> iterator2 = EntitiesProcessing.getEntitiesToAddClientAccounts().entrySet().iterator();
        while (iterator2.hasNext()) {
            Map.Entry<String, EntityClass> entry = iterator2.next();
            String clientLetter = clientLetter(entry.getValue().getName());
            String nextAccount = nextAccount(clientLetter == null ? null : LastClientAccounts.get(clientLetter));
            if (nextAccount == null) { // no group for the letter, or the group is full (T6) -> manual
                EntitiesProcessing.getEntitiesToAddClientAccountsManually().put(entry.getKey(), entry.getValue());
                iterator2.remove();
                continue;
            }
            EntitiesProcessing.getEntitiesToUpdateAccounts().put(entry.getKey(), entry.getValue().setClientAccount(nextAccount));
            LastClientAccounts.put(clientLetter, nextAccount);
        }
    }

    /**
     * The lower-case letter of a "Clientes X" group, or null when the name doesn't match (T5).
     */
    static String groupLetter(String groupName) {
        if (groupName == null) {
            return null;
        }
        Matcher matcher = CLIENT_GROUP_NAME.matcher(groupName);
        return matcher.matches() ? matcher.group(1).toLowerCase() : null;
    }

    /**
     * The lower-case first character of an entity name, or null when the name is empty.
     */
    static String clientLetter(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        return name.strip().substring(0, 1).toLowerCase();
    }

    /**
     * The account after lastAccount, or null when there is no group (lastAccount null)
     * or the group is full (lastAccount ends in 999, T6).
     */
    static String nextAccount(String lastAccount) {
        if (lastAccount == null || lastAccount.endsWith("999")) {
            return null;
        }
        return String.valueOf(Long.parseLong(lastAccount) + 1);
    }
}
