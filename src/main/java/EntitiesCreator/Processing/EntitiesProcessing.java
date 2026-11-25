package EntitiesCreator.Processing;

import EntitiesCreator.Classes.Account;
import EntitiesCreator.Classes.EntityClass;
import EntitiesCreator.Classes.OpResult;
import EntitiesCreator.DataBaseAccess.EntitiesInteraction;
import EntitiesCreator.FileAccess.Config;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.util.*;


/**
 * Reads the SAF-T customers, classifies them against the existing entities, and writes the result.
 *
 * <p>The state is kept in static maps keyed by NIF, filled in this order:
 * <ol>
 *   <li>{@link #processSaft}: {@code EntitiesSaft} (and {@code CustomersSkipped});</li>
 *   <li>{@link #readExistingEntities()}: {@code EntitiesExisting};</li>
 *   <li>{@link #filterEntities()}: {@code EntitiesInternal} (new, valid NIF), {@code EntitiesExternal}
 *       (new, invalid NIF), {@code EntitiesToAddClientAccounts} (existing, no client account, valid NIF),
 *       {@code EntitiesToAddClientAccountsManually} (existing, no client account, invalid NIF);</li>
 *   <li>{@link AccountsProcessing#matchAccountsToClients()}: {@code EntitiesToCreateAccounts} and
 *       {@code EntitiesToUpdateAccounts} (with account numbers);</li>
 *   <li>{@link #generateEntities(boolean)}: {@code sqlInsertResult} and {@code sqlUpdateResult}.</li>
 * </ol>
 */
public class EntitiesProcessing {

    private static Config config = Config.getInstance();

    private static Document doc = null;

    private static final LinkedHashMap<String,EntityClass> EntitiesSaft = new LinkedHashMap<>();

    private static final LinkedHashMap<String, EntityClass> EntitiesExisting = new LinkedHashMap<>();

    private static final LinkedHashMap<String,EntityClass> EntitiesInternal = new LinkedHashMap<>();

    private static final LinkedHashMap<String,EntityClass> EntitiesExternal = new LinkedHashMap<>();

    private static final LinkedHashMap<String,EntityClass> EntitiesToAddClientAccounts = new LinkedHashMap<>();

    private static final LinkedHashMap<String,EntityClass> EntitiesToAddClientAccountsManually = new LinkedHashMap<>();

    private static final LinkedHashMap<String,EntityClass> EntitiesToCreateAccounts = new LinkedHashMap<>();
    private static final LinkedHashMap<String,EntityClass> EntitiesToUpdateAccounts = new LinkedHashMap<>();

    /** SAF-T customers left out because CustomerTaxID or CompanyName is missing ("CustomerID : NIF : name"). */
    private static final List<String> CustomersSkipped = new ArrayList<>();

    private static final List<OpResult<EntityClass>> sqlInsertResult = new ArrayList<>();
    private static final List<OpResult<EntityClass>> sqlUpdateResult = new ArrayList<>();


    /** @return the SAF-T customers with a NIF and a name, keyed by NIF (the last one read wins, B6) */
    public static LinkedHashMap<String,EntityClass> getEntitiesSaft() {
        return EntitiesSaft;
    }

    /** @return every entity in {@code Terce}, keyed by NIF */
    public static LinkedHashMap<String,EntityClass> getEntitiesExisting() {
        return EntitiesExisting;
    }

    /** @return new customers with a valid PT NIF, waiting for an account number */
    public static LinkedHashMap<String,EntityClass> getEntitiesInternal(){
        return EntitiesInternal;
    }

    /** @return new customers to create by hand: invalid PT NIF, no letter group, or full group */
    public static LinkedHashMap<String,EntityClass> getEntitiesExternal(){
        return EntitiesExternal;
    }


    /** @return new customers with their assigned account number: a real run creates them */
    public static LinkedHashMap<String,EntityClass> getEntitiesToCreateAccounts(){
        return EntitiesToCreateAccounts;
    }

    /** @return existing entities with their assigned account number: a real run gives them a client account */
    public static LinkedHashMap<String,EntityClass> getEntitiesToUpdateAccounts(){ return EntitiesToUpdateAccounts; }

    /** @return existing entities with no client account and a valid PT NIF, waiting for an account number */
    public static LinkedHashMap<String,EntityClass> getEntitiesToAddClientAccounts(){ return EntitiesToAddClientAccounts; }

    /** @return existing entities that need a client account created by hand */
    public static LinkedHashMap<String,EntityClass> getEntitiesToAddClientAccountsManually(){ return EntitiesToAddClientAccountsManually; }

    /** @return SAF-T customers left out (no CustomerTaxID or CompanyName), as "CustomerID : NIF : name" */
    public static List<String> getCustomersSkipped() {
        return CustomersSkipped;
    }

    /** @return the result of each entity insert (real run only) */
    public static List<OpResult<EntityClass>> getSqlInsertResult() {
        return sqlInsertResult;
    }
    /** @return the result of each client account update (real run only) */
    public static List<OpResult<EntityClass>> getSqlUpdateResult() {
        return sqlUpdateResult;
    }

    /**
     * Reads the {@code Customer} elements of a SAF-T (PT) file. {@code CustomerTaxID} and {@code CompanyName} are
     * read by tag name (T3); a customer missing either is skipped. Names are converted to Title Case when
     * {@code correctEntitiesCapitalization} is on.
     *
     * @param file the SAF-T XML file
     * @throws ParserConfigurationException when no XML parser is available
     * @throws IOException                  when the file can't be read
     * @throws SAXException                 when the file isn't valid XML
     */
    public static void processSaft(File file) throws ParserConfigurationException, IOException, SAXException {
        loadDocument(file);
        readSaftEntities();
    }

    private static void loadDocument(File file) throws ParserConfigurationException, IOException, SAXException {
        DocumentBuilder builder = DocumentBuilderFactory.newInstance().newDocumentBuilder();
        doc = builder.parse(file);
        doc.getDocumentElement().normalize();
    }

    private static void readSaftEntities() {
        NodeList nodeList = doc.getElementsByTagName("Customer");
        for (int i = 0; i < nodeList.getLength(); i++) {
            Node node = nodeList.item(i);
            if (node.getNodeType() != Node.ELEMENT_NODE) {
                continue;
            }
            Element customer = (Element) node;
            // T3: read the fields by tag name, not by position, so formatting and optional fields don't matter
            String customerId = childText(customer, "CustomerID");
            String customerTaxId = childText(customer, "CustomerTaxID");
            String customerName = childText(customer, "CompanyName");

            if (customerTaxId == null || customerName == null) {
                CustomersSkipped.add((customerId == null ? "?" : customerId) + " : "
                        + (customerTaxId == null ? "(no CustomerTaxID)" : customerTaxId) + " : "
                        + (customerName == null ? "(no CompanyName)" : customerName));
                continue;
            }

            if(config.isCorrectEntitiesCapitalization()){
                customerName = capitalizeWords(customerName);
                if(customerName.equals("Consumidor Final"))
                    customerName = "Consumidor Final - "+customerTaxId;
            }
            EntitiesSaft.put(customerTaxId, new EntityClass(customerTaxId, customerName));
        }
    }

    /**
     * The trimmed text of the first direct child element with this tag name, or null when it is missing or empty.
     */
    static String childText(Element parent, String tagName) {
        for (Node child = parent.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (child.getNodeType() == Node.ELEMENT_NODE && tagName.equals(child.getLocalName() != null ? child.getLocalName() : child.getNodeName())) {
                String text = child.getTextContent();
                if (text == null || text.isBlank()) {
                    return null;
                }
                return text.strip();
            }
        }
        return null;
    }

    /**
     * Reads every entity in {@code Terce}.
     *
     * @throws SQLException when the database can't be read
     */
    public static void readExistingEntities() throws SQLException {
        EntitiesExisting.putAll(EntitiesInteraction.getAllEntities());
    }


    /**
     * Classifies each SAF-T customer: new or existing (by NIF), with or without a client account, and with a
     * valid or invalid PT NIF. Existing entities that already have a client account are left out.
     */
    public static void filterEntities() {
        for (String key : EntitiesSaft.keySet()) {

            if (!EntitiesExisting.containsKey(key)) { //If entity does not exist
                if (validateNIF(key)) {
                    EntitiesInternal.put(key,EntitiesSaft.get(key));
                }else{
                    EntitiesExternal.put(key,EntitiesSaft.get(key));
                }
            }else{ //If entity exists but doesn't have cliente account
                if (!EntitiesExisting.get(key).hasClientAccount()){
                    if (validateNIF(key)) {
                        EntitiesToAddClientAccounts.put(key,EntitiesExisting.get(key));
                    }else{
                        EntitiesToAddClientAccountsManually.put(key,EntitiesExisting.get(key));
                    }
                }
            }
        }
    }

    /**
     * Lower-cases the name, then upper-cases the first letter of each whitespace-separated word
     * (same result as commons-text WordUtils.capitalize(name.toLowerCase())).
     */
    private static String capitalizeWords(String name) {
        char[] chars = name.toLowerCase().toCharArray();
        boolean startOfWord = true;
        for (int i = 0; i < chars.length; i++) {
            if (Character.isWhitespace(chars[i])) {
                startOfWord = true;
            } else if (startOfWord) {
                chars[i] = Character.toTitleCase(chars[i]);
                startOfWord = false;
            }
        }
        return new String(chars);
    }

    /**
     * Checks a Portuguese NIF: 9 digits and a correct mod-11 check digit. Foreign VAT numbers fail.
     *
     * @param nif the tax number
     * @return whether it is a valid PT NIF
     */
    static boolean validateNIF(String nif) {
        if (nif.matches("[0-9]+") && nif.length()==9) {
            int controlDigit = Integer.parseInt(nif.substring(8,9));
            String[] nifArray = nif.split("(?!^)");
            int sum = 0;

            for (int i = 0; i < nifArray.length-1; i++) {
                sum += Integer.parseInt(nifArray[i])*(9-i);
            }

            int remainder = sum % 11;
            int calculatedDigit = ((remainder == 0 || remainder == 1) ? 0 : 11-remainder);

            return calculatedDigit == controlDigit;
        }else{
            return false;
        }
    }

    /**
     * Writes the planned entities and client accounts to the database.
     * In a dry run nothing is written; the plan stays in the lists for the report.
     *
     * @param dryRun true to write nothing
     * @throws SQLException when a connection can't be opened, or a rollback or close fails
     */
    public static void generateEntities(boolean dryRun) throws SQLException {
        if (dryRun) {
            return;
        }
        insertEntitiesSQL();
    }

    private static void insertEntitiesSQL() throws SQLException {
        Iterator<Map.Entry<String, EntityClass>> iterator = EntitiesToCreateAccounts.entrySet().iterator();

        while (iterator.hasNext()) {
            OpResult<EntityClass> result = EntitiesInteraction.addEntity(iterator.next().getValue());

            sqlInsertResult.add(result);
        }

        iterator = EntitiesToUpdateAccounts.entrySet().iterator();

        while (iterator.hasNext()) {
            OpResult<EntityClass> result = EntitiesInteraction.updateClientAccountEntity(iterator.next().getValue());

            sqlUpdateResult.add(result);
        }
    }




}
