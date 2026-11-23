package EntitiesCreator.Processing;

import EntitiesCreator.Classes.Account;
import EntitiesCreator.Classes.EntityClass;
import EntitiesCreator.Classes.OpResult;
import EntitiesCreator.DataBaseAccess.EntitiesInteraction;
import EntitiesCreator.FileAccess.Config;
import com.opencsv.CSVReader;
import com.opencsv.exceptions.CsvValidationException;
import org.apache.commons.text.WordUtils;
import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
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
                customerName = WordUtils.capitalize(customerName.toLowerCase());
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

    public static void readExistingEntities() throws IOException, CsvValidationException, SQLException {

        if(config.isGetDataViaSQL()){
            readExistingEntitiesSQL();
        }else {
            readExistingEntitiesFile(new File(config.getInputEntitiesFilePath()));
        }


    }

    private static void readExistingEntitiesFile(File file) throws IOException, CsvValidationException {
        CSVReader csvReader = new CSVReader(new FileReader(file));
        String[] values;
        boolean firstLine = config.isSkipInputFilesFirstLine();
        while ((values = csvReader.readNext()) != null) {
            if (!firstLine) {
                if (config.isCorrectEntitiesCapitalization()) {
                    EntitiesExisting.put(values[14], new EntityClass(values[14], WordUtils.capitalize(values[15].toLowerCase())));
                }else {
                    EntitiesExisting.put(values[14], new EntityClass(values[14], values[15]));
                }

            }else{
                firstLine = false;
            }
        }
    }

    private static void readExistingEntitiesSQL() throws SQLException {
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

    public static void generateEntities(File outputScriptFile) throws IOException, CsvValidationException, SQLException {

        if(config.isInsertViaSQL()){
            insertEntitiesSQL();
        }else {
            writeScriptFile(outputScriptFile);
        }


    }
    private static void writeScriptFile(File outFile) {
        try {
            FileWriter myWriter = new FileWriter(outFile);

            Iterator<Map.Entry<String, EntityClass>> iterator = EntitiesToCreateAccounts.entrySet().iterator();

            while (iterator.hasNext()) {
                Map.Entry<String, EntityClass> entry = iterator.next();
                myWriter.write("\""+entry.getKey()+"\";\""+entry.getValue().isColective()+"\";\""+entry.getValue().getClientAccount()+"\";\""+entry.getValue().getName()+"\"");
                if (iterator.hasNext()) {
                    myWriter.write("\n");
                }
            }
            myWriter.close();
            System.out.println("Successfully wrote script file.");
        } catch (IOException e) {
            System.out.println("An error occurred.");
            e.printStackTrace();
        }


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
