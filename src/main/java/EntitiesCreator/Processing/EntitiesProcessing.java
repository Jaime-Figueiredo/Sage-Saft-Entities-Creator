package EntitiesCreator.Processing;

import EntitiesCreator.Classes.Account;
import EntitiesCreator.Classes.EntityClass;
import EntitiesCreator.Classes.OpResult;
import EntitiesCreator.DataBaseAccess.EntitiesInteraction;
import EntitiesCreator.FileAccess.Config;
import org.w3c.dom.Document;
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

    private static final List<OpResult<EntityClass>> sqlInsertResult = new ArrayList<>();
    private static final List<OpResult<EntityClass>> sqlUpdateResult = new ArrayList<>();


    public static LinkedHashMap<String,EntityClass> getEntitiesSaft() {
        return EntitiesSaft;
    }

    public static LinkedHashMap<String,EntityClass> getEntitiesExisting() {
        return EntitiesExisting;
    }

    public static LinkedHashMap<String,EntityClass> getEntitiesInternal(){
        return EntitiesInternal;
    }

    public static LinkedHashMap<String,EntityClass> getEntitiesExternal(){
        return EntitiesExternal;
    }


    public static LinkedHashMap<String,EntityClass> getEntitiesToCreateAccounts(){
        return EntitiesToCreateAccounts;
    }

    public static LinkedHashMap<String,EntityClass> getEntitiesToUpdateAccounts(){ return EntitiesToUpdateAccounts; }

    public static LinkedHashMap<String,EntityClass> getEntitiesToAddClientAccounts(){ return EntitiesToAddClientAccounts; }

    public static LinkedHashMap<String,EntityClass> getEntitiesToAddClientAccountsManually(){ return EntitiesToAddClientAccountsManually; }

    public static List<OpResult<EntityClass>> getSqlInsertResult() {
        return sqlInsertResult;
    }
    public static List<OpResult<EntityClass>> getSqlUpdateResult() {
        return sqlUpdateResult;
    }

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
            NodeList childNodes = node.getChildNodes();
            String customerTaxId;
            String customerName;
            customerTaxId = childNodes.item(5).getChildNodes().item(0).getNodeValue();
            customerName = childNodes.item(7).getChildNodes().item(0).getNodeValue();

            if(config.isCorrectEntitiesCapitalization()){
                customerName = capitalizeWords(customerName);
                if(customerName.equals("Consumidor Final"))
                    customerName = "Consumidor Final - "+customerTaxId;
            }
            EntitiesSaft.put(customerTaxId, new EntityClass(customerTaxId, customerName));
/*
            for (int j = 0; j < childNodes.getLength(); j++) {
                if (childNodes.item(j).getNodeName().equals("CustomerTaxID")) {
                    customerTaxId = childNodes.item(j).getChildNodes().item(0).getNodeValue();
                } else if (childNodes.item(j).getNodeName().equals("CompanyName")) {
                    customerName = childNodes.item(j).getChildNodes().item(0).getNodeValue();
                } else if (customerTaxId != null && customerName != null) {
                    AccountsSaft.put(customerTaxId, customerName);
                    break;
                }
            }*/
        }
    }

    public static void readExistingEntities() throws SQLException {
        EntitiesExisting.putAll(EntitiesInteraction.getAllEntities());
    }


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

    private static boolean validateNIF(String nif) {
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
