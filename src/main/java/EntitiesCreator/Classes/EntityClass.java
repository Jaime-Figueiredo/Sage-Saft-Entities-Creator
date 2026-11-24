package EntitiesCreator.Classes;

public class EntityClass {

    private final String nif;
    private String name;
    private String clientAccount;

    public EntityClass(String nif, String name) {
        this.nif = nif;
        this.name = name;
    }

    public String getNif() {
        return nif;
    }

    public String getName() {
        return name;
    }

    public String getClientAccount() {
        return clientAccount;
    }

    public EntityClass setClientAccount(String clientAccount) {
        this.clientAccount = clientAccount;
        return this;
    }

    public boolean isColective() {
        String nifFirstNumber= nif.substring(0, 1);
        return (nifFirstNumber.equals("5")||nifFirstNumber.equals("6")||nifFirstNumber.equals("7")||nifFirstNumber.equals("8")||nifFirstNumber.equals("9"));
    }

    @Override
    public String toString() {
        return "Entity{" +
                "nif='" + nif + '\'' +
                ", name='" + name + '\'' +
                ", clientAccount='" + clientAccount + '\'' +
                '}';
    }

    /**
     * True when the entity has a client account. A NULL or blank CConC counts as no client account (T2).
     */
    public boolean hasClientAccount() {
        return clientAccount != null && !clientAccount.isBlank();
    }

    public String trimName(){
        if (this.name.length()>50){
            this.name = this.name.substring(0,50);
        }
        return this.name;
    }
}
