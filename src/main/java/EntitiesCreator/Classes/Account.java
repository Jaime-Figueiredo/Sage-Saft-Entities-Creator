package EntitiesCreator.Classes;

import java.util.LinkedHashMap;

/**
 * A node of the chart-of-accounts tree (table {@code Conta}).
 *
 * <p>The tree is built from account numbers only: an account is the child of the account whose number is a
 * prefix of its own. For example {@code 21111} → {@code 211111} (group {@code Clientes A}) →
 * {@code 211111001} (a client). {@link #addSubAccount} relies on the accounts being added in ascending order,
 * so that each parent exists before its children.
 */
public class Account {
    private String number;
    private String name;
    private LinkedHashMap<String,Account> subAccounts = new LinkedHashMap<>();

    /**
     * Creates an account with no sub-accounts.
     *
     * @param number the account number ({@code CConta}), e.g. {@code 211111001}
     * @param name   the account description ({@code Descr})
     */
    public Account(String number, String name) {
        this.number = number;
        this.name = name;
    }

    /** @return the account number ({@code CConta}) */
    public String getNumber() {
        return number;
    }

    /** @param number the account number ({@code CConta}) */
    public void setNumber(String number) {
        this.number = number;
    }

    /** @return the account description ({@code Descr}) */
    public String getName() {
        return name;
    }

    /** @param name the account description ({@code Descr}) */
    public void setName(String name) {
        this.name = name;
    }

    /** @return the direct sub-accounts, keyed by account number, in the order they were added */
    public LinkedHashMap<String, Account> getSubAccounts() {
        return subAccounts;
    }

    /** @param subAccounts the direct sub-accounts, keyed by account number */
    public void setSubAccounts(LinkedHashMap<String, Account> subAccounts) {
        this.subAccounts = subAccounts;
    }

    /**
     * Adds an account somewhere below this one. It goes under the direct sub-account whose number is a prefix of
     * its number (recursively), or becomes a direct sub-account when there is none.
     *
     * @param subAccount the account to add; its number must start with this account's number
     */
    public void addSubAccount(Account subAccount) {
        boolean inserted = false;
        for (String key : subAccounts.keySet()) {
            if (subAccount.number.startsWith(key)) {
                subAccounts.get(key).addSubAccount(subAccount);
                inserted = true;
            }
        }
        if (!inserted) {
            subAccounts.put(subAccount.number, subAccount);
        }


        /*
        if (subAccount.number.length() == this.number.length()+1) {
            subAccounts.put(subAccount.number, subAccount);
        }else if(subAccount.number.length() > this.number.length()+1) {
            int accountNumberDiff = subAccount.number.length() - this.number.length();
            String mainAccountNumber = subAccount.number.substring(0,this.number.length()+accountNumberDiff);
            if (subAccounts.containsKey(mainAccountNumber)) {
                subAccounts.get(mainAccountNumber).addSubAccount(subAccount);
            }else{
                throw new UnsupportedOperationException("Grouping account not created");
            }
        }else{
            throw new UnsupportedOperationException("Account to add must be a sub account");
        }
        */
    }

    /**
     * @return the account number as an integer
     * @throws NumberFormatException when the number is not numeric or doesn't fit in an {@code int}
     */
    public int getAccountNumber() {
        return Integer.parseInt(number);
    }


    /**
     * Finds an account anywhere below this one.
     *
     * @param number the account number to find
     * @return the account, or {@code null} when it is not in the tree
     */
    public Account getAccountByNumber(String number) {

        for (String key : subAccounts.keySet()) {
            if (number.equals(key)) {
                return subAccounts.get(key);
            }else if (number.startsWith(key)) {
                    return subAccounts.get(key).getAccountByNumber(number);
                }
        }
        return null;
    }

    /**
     * The direct sub-account with the highest number. Used on a letter group to find the last client account.
     *
     * @return the last direct sub-account, or {@code null} when there are none
     */
    public Account getLastSubAccount() {
        Account lastSubAccount = null;
        for (String key : subAccounts.keySet()) {
            if (lastSubAccount == null) {
                lastSubAccount = subAccounts.get(key);
            }else if (lastSubAccount.getAccountNumber()<subAccounts.get(key).getAccountNumber()) {
                lastSubAccount = subAccounts.get(key);
            }
        }
        return lastSubAccount;
    }




}
