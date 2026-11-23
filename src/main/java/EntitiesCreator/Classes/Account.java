package EntitiesCreator.Classes;

import java.util.LinkedHashMap;

public class Account {
    private String number;
    private String name;
    private LinkedHashMap<String,Account> subAccounts = new LinkedHashMap<>();

    public Account(String number, String name) {
        this.number = number;
        this.name = name;
    }

    public String getNumber() {
        return number;
    }

    public void setNumber(String number) {
        this.number = number;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public LinkedHashMap<String, Account> getSubAccounts() {
        return subAccounts;
    }

    public void setSubAccounts(LinkedHashMap<String, Account> subAccounts) {
        this.subAccounts = subAccounts;
    }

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

    public int getAccountNumber() {
        return Integer.parseInt(number);
    }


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
