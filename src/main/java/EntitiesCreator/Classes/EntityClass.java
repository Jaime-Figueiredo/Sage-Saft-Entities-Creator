package EntitiesCreator.Classes;

/**
 * An entity (table {@code Terce}): a SAF-T customer, or an existing client or supplier in the database.
 * The NIF is the key used everywhere to match SAF-T customers with existing entities.
 */
public class EntityClass {

    private final String nif;
    private String name;
    private String clientAccount;

    /**
     * Creates an entity with no client account.
     *
     * @param nif  the tax number ({@code CustomerTaxID} in the SAF-T, {@code CIFis} in {@code Terce})
     * @param name the name ({@code CompanyName} in the SAF-T, {@code Nome} in {@code Terce})
     */
    public EntityClass(String nif, String name) {
        this.nif = nif;
        this.name = name;
    }

    /** @return the tax number (NIF) */
    public String getNif() {
        return nif;
    }

    /** @return the entity name */
    public String getName() {
        return name;
    }

    /** @return the client account number ({@code CConC}), or {@code null} when it has none */
    public String getClientAccount() {
        return clientAccount;
    }

    /**
     * Sets the client account number: the one read from {@code Terce}, or the one assigned by
     * {@code AccountsProcessing}.
     *
     * @param clientAccount the client account number, e.g. {@code 211111001}
     * @return this entity, so the call can be chained
     */
    public EntityClass setClientAccount(String clientAccount) {
        this.clientAccount = clientAccount;
        return this;
    }

    /**
     * True for a collective person (company): a NIF starting with 5 to 9. It sets {@code TTer='C'} and
     * {@code TemIVA} on insert; otherwise the entity is an individual ({@code TTer='S'}).
     *
     * @return whether the NIF belongs to a collective person
     */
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
     *
     * @return whether a client account is set
     */
    public boolean hasClientAccount() {
        return clientAccount != null && !clientAccount.isBlank();
    }

    /**
     * Cuts the name to 50 characters, the length of {@code Terce.Nome} and {@code Conta.Descr}. Called before
     * every write.
     *
     * @return the (possibly shortened) name
     */
    public String trimName(){
        if (this.name.length()>50){
            this.name = this.name.substring(0,50);
        }
        return this.name;
    }
}
