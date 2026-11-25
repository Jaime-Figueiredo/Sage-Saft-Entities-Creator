package EntitiesCreator.FileAccess;

import EntitiesCreator.Classes.OpResult;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.StringJoiner;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

/**
 * The settings in {@code %APPDATA%\Sage-Saft-Entities-Creator\config.xml} (singleton).
 *
 * <p>The file has three sections: {@code <program>}, {@code <files>} and {@code <database>}. The README
 * (section 5) describes each setting. The database name is not a setting: it is built from the client code and
 * the year ({@link #getDbName()}).
 */
public class Config {

    /** The sample config.xml written on the first run, packaged in the jar (src/main/resources). */
    static final String EXAMPLE_CONFIG_RESOURCE = "/config-example.xml";

    //Program Configurations
    private boolean correctEntitiesCapitalization;
    private boolean verboseOutput;
    private boolean loadFilesFromCfg;
    //End Program Configurations

    //Files Configurations
    private String inputSaftFilePath;
    private String outputReportFilePath;
    private String outputReportFileName;
    //End Files Configurations

    //DataBase Configurations
    private String dbUrl;
    private String clientCode;
    private String year;
    private String dbUsername;
    private String dbPassword;
    private boolean passwordMissing;
    //End DataBase Configurations


    //Singleton Configuration

    private static Config instance = null;


    private Config() {
        this.correctEntitiesCapitalization = false;
        this.verboseOutput = false;
        this.loadFilesFromCfg = false;

        this.inputSaftFilePath = null;
        this.outputReportFilePath = null;
        this.outputReportFileName = null;

        this.dbUrl = null;
        this.clientCode = null;
        this.year = null;
        this.dbUsername = null;
        this.dbPassword = null;

    }


    /** @return the single Config instance, filled in by {@link #readConfig(String)} */
    public static Config getInstance() {
        if (instance == null) {
            instance = new Config();
        }
        return instance;
    }


    /** @return {@code program/correctEntitiesCapitalization}: convert SAF-T names to Title Case */
    public boolean isCorrectEntitiesCapitalization() {
        return correctEntitiesCapitalization;
    }

    /** @param correctEntitiesCapitalization convert SAF-T names to Title Case */
    public void setCorrectEntitiesCapitalization(boolean correctEntitiesCapitalization) {
        this.correctEntitiesCapitalization = correctEntitiesCapitalization;
    }

    /** @return {@code program/verboseOutput}: print the config and every entity read to the console */
    public boolean isVerboseOutput() {
        return verboseOutput;
    }

    /** @param verboseOutput print the config and every entity read to the console */
    public void setVerboseOutput(boolean verboseOutput) {
        this.verboseOutput = verboseOutput;
    }

    /** @return {@code program/loadFilesFromCfg}: take the SAF-T path from the config instead of a file chooser */
    public boolean isLoadFilesFromCfg() { return loadFilesFromCfg; }

    /** @param loadFilesFromCfg take the SAF-T path from the config instead of a file chooser */
    public void setLoadFilesFromCfg(boolean loadFilesFromCfg) { this.loadFilesFromCfg = loadFilesFromCfg; }



    /** @return {@code files/inputSaftFilePath}: the SAF-T file, used when {@link #isLoadFilesFromCfg()} is true */
    public String getInputSaftFilePath() {
        return inputSaftFilePath;
    }

    /** @param inputSaftFilePath the SAF-T file path */
    public void setInputSaftFilePath(String inputSaftFilePath) {
        this.inputSaftFilePath = inputSaftFilePath;
    }

    /** @return {@code files/outputReportFilePath}: the report folder; empty means the SAF-T file's folder */
    public String getOutputReportFilePath() {
        return outputReportFilePath;
    }

    /** @param outputReportFilePath the report folder */
    public void setOutputReportFilePath(String outputReportFilePath) {
        this.outputReportFilePath = outputReportFilePath;
    }

    /** @return {@code files/outputReportFileName}: the report file name; empty means the default (T1) */
    public String getOutputReportFileName() {
        return outputReportFileName;
    }

    /** @param outputReportFileName the report file name */
    public void setOutputReportFileName(String outputReportFileName) {
        this.outputReportFileName = outputReportFileName;
    }



    /** @return {@code database/url}: the SQL Server host, with the instance or port if needed */
    public String getDbUrl() {
        return dbUrl;
    }

    /** @param dbUrl the SQL Server host */
    public void setDbUrl(String dbUrl) {
        this.dbUrl = dbUrl;
    }

    /** Suffix of the Sage for Accountants accounting database name (e.g. LEL2026ACtb). */
    public static final String DB_NAME_SUFFIX = "ACtb";

    /** @return {@code database/clientCode}: the Sage client code, upper case (e.g. {@code LEL}) */
    public String getClientCode() {
        return clientCode;
    }

    /** @param clientCode the Sage client code */
    public void setClientCode(String clientCode) {
        this.clientCode = clientCode;
    }

    /** @return {@code database/year}: the 4-digit year of the company database */
    public String getYear() {
        return year;
    }

    /** @param year the 4-digit year */
    public void setYear(String year) {
        this.year = year;
    }

    /**
     * The company database name, built from the client code and the year: client code + year + "ACtb".
     *
     * @return e.g. {@code LEL2026ACtb}
     */
    public String getDbName() {
        return buildDbName(clientCode, year);
    }

    /**
     * Builds a company database name.
     *
     * @param clientCode the Sage client code, e.g. {@code LEL}
     * @param year       the year, e.g. {@code 2026}
     * @return client code + year + {@value #DB_NAME_SUFFIX}, e.g. {@code LEL2026ACtb}
     */
    public static String buildDbName(String clientCode, String year) {
        return clientCode + year + DB_NAME_SUFFIX;
    }

    /**
     * Checks the client code (letters and digits) and the year (4 digits).
     * @throws IllegalArgumentException with a message for the operator
     */
    static void validateClientAndYear(String clientCode, String year) {
        if (clientCode == null || !clientCode.matches("[A-Za-z0-9]+")) {
            throw new IllegalArgumentException("<clientCode> in <database> must be the Sage client code (letters and digits), e.g. LEL.");
        }
        if (year == null || !year.matches("[0-9]{4}")) {
            throw new IllegalArgumentException("<year> in <database> must be a 4-digit year, e.g. 2026.");
        }
    }

    /** @return {@code database/username}: the SQL Server login */
    public String getDbUsername() {
        return dbUsername;
    }

    /** @param dbUsername the SQL Server login */
    public void setDbUsername(String dbUsername) {
        this.dbUsername = dbUsername;
    }

    /** @return the decrypted SQL Server password; never printed (S2) */
    public String getDbPassword() {
        return dbPassword;
    }

    /** @param dbPassword the decrypted SQL Server password */
    public void setDbPassword(String dbPassword) {
        this.dbPassword = dbPassword;
    }

    /**
     * True when config.xml has no password yet: the tool runs the password setup instead of a normal run.
     *
     * @return whether {@code database/password} is empty
     */
    public boolean isPasswordMissing() {
        return passwordMissing;
    }

    /** @param passwordMissing true when config.xml has no password yet */
    public void setPasswordMissing(boolean passwordMissing) {
        this.passwordMissing = passwordMissing;
    }



    /**
     * Reads {@code config.xml} from the given folder into the single instance. When the file doesn't exist,
     * the folder is created and the sample {@code config-example.xml} is copied there.
     *
     * <p>The client code and year are validated, the old {@code <name>} setting is refused, and the stored
     * password is decrypted with DPAPI (an empty one sets {@link #isPasswordMissing()}).
     *
     * @param configPath the folder that holds {@code config.xml}, normally {@code %APPDATA%} plus {@value #CONFIG_FOLDER}
     * @return {@code SUCCESS} with the config; {@code CONFIG_CREATED} when the sample was written;
     *         {@code EX_ERROR} with the exception (its message is meant for the operator)
     */
    public static OpResult<Config> readConfig(String configPath) {
        OpResult<Config> configResult ;


        File directory = new File(configPath);
        if (!directory.exists()) {
            directory.mkdirs();
            // If you require it to make the entire directory path including parents,
            // use directory.mkdirs(); here instead.
        }
        File file = new File(configPath + "\\config.xml");
        if (!file.exists()) {
            try {
                writeExampleConfig(file.toPath());
                configResult = new OpResult<>(OpResult.Type.CONFIG_CREATED);
                return configResult;
            } catch (IOException e) {
                configResult = new OpResult<>(OpResult.Type.EX_ERROR, e);
                return configResult;
            }
        }

        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();

        try {
            Config readConfig = getInstance();

            DocumentBuilder db = dbf.newDocumentBuilder();

            Document doc = db.parse(file);

            doc.getDocumentElement().normalize();

            NodeList programNodes = doc.getElementsByTagName("program");

            for (int temp = 0; temp < programNodes.getLength(); temp++) {

                Node node = programNodes.item(temp);

                if (node.getNodeType() == Node.ELEMENT_NODE) {

                    Element element = (Element) node;

                    readConfig.setCorrectEntitiesCapitalization(Boolean.parseBoolean(element.getElementsByTagName("correctEntitiesCapitalization").item(0).getTextContent()));
                    readConfig.setVerboseOutput(Boolean.parseBoolean(element.getElementsByTagName("verboseOutput").item(0).getTextContent()));
                    readConfig.setLoadFilesFromCfg(Boolean.parseBoolean(element.getElementsByTagName("loadFilesFromCfg").item(0).getTextContent()));
                }
            }


            NodeList filesNodes = doc.getElementsByTagName("files");

            for (int temp = 0; temp < filesNodes.getLength(); temp++) {

                Node node = filesNodes.item(temp);

                if (node.getNodeType() == Node.ELEMENT_NODE) {

                    Element element = (Element) node;

                    readConfig.setInputSaftFilePath(element.getElementsByTagName("inputSaftFilePath").item(0).getTextContent());
                    readConfig.setOutputReportFilePath(element.getElementsByTagName("outputReportFilePath").item(0).getTextContent());
                    Node reportName = element.getElementsByTagName("outputReportFileName").item(0);
                    readConfig.setOutputReportFileName(reportName == null ? null : reportName.getTextContent()); // T1
                }
            }


            NodeList listaDb = doc.getElementsByTagName("database");

            for (int temp = 0; temp < listaDb.getLength(); temp++) {

                Node node = listaDb.item(temp);

                if (node.getNodeType() == Node.ELEMENT_NODE) {

                    Element element = (Element) node;

                    readConfig.setDbUrl(element.getElementsByTagName("url").item(0).getTextContent());
                    String clientCode = optionalText(element, "clientCode");
                    String year = optionalText(element, "year");
                    if (clientCode == null && year == null && element.getElementsByTagName("name").getLength() > 0) {
                        throw new IllegalArgumentException("config.xml uses the old <name> setting. Replace <name> in <database> with "
                                + "<clientCode> (e.g. LEL) and <year> (e.g. 2026); the database name is built from them.");
                    }
                    validateClientAndYear(clientCode, year);
                    readConfig.setClientCode(clientCode.toUpperCase());
                    readConfig.setYear(year);
                    readConfig.setDbUsername(element.getElementsByTagName("username").item(0).getTextContent());
                    // S1: the password is stored DPAPI-encrypted; an empty one starts the password setup
                    String storedPassword = optionalText(element, "password");
                    if (storedPassword == null) {
                        readConfig.setPasswordMissing(true);
                    } else {
                        readConfig.setDbPassword(PasswordProtection.decrypt(storedPassword));
                    }
                }
            }


            configResult = new OpResult<>(OpResult.Type.SUCCESS, readConfig);
            return configResult;
        } catch (ParserConfigurationException | SAXException | IOException | IllegalArgumentException e) {
            configResult = new OpResult<>(OpResult.Type.EX_ERROR, e);
            return configResult;
        }
    }

    /** The trimmed text of the first element with this tag name under parent, or null when missing or empty. */
    private static String optionalText(Element parent, String tagName) {
        Node node = parent.getElementsByTagName(tagName).item(0);
        if (node == null || node.getTextContent() == null || node.getTextContent().isBlank()) {
            return null;
        }
        return node.getTextContent().strip();
    }

    /** Folder under %APPDATA% that holds config.xml, named after the project. */
    public static final String CONFIG_FOLDER = "Sage-Saft-Entities-Creator";

    /** Copies the sample config.xml from the jar to target. */
    static void writeExampleConfig(Path target) throws IOException {
        try (InputStream in = Config.class.getResourceAsStream(EXAMPLE_CONFIG_RESOURCE)) {
            if (in == null) {
                throw new IOException("Example config " + EXAMPLE_CONFIG_RESOURCE + " not found in the jar.");
            }
            Files.copy(in, target);
        }
    }

    /**
     * Lists every setting by reflection, so a new field shows up without changing this method.
     * Fields whose name contains "password" are masked (S2); the derived database name is added.
     */
    @Override
    public String toString() {
        StringJoiner out = new StringJoiner(",\n ", "Config{\n ", "\n}");
        for (Field field : Config.class.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers())) {
                continue;
            }
            Object value;
            try {
                value = field.get(this);
            } catch (IllegalAccessException e) {
                value = "?";
            }
            if (field.getName().toLowerCase(Locale.ROOT).contains("password") && value instanceof String s) {
                value = s.isEmpty() ? "" : "********";
            }
            out.add(field.getName() + "=" + (value instanceof String ? "'" + value + "'" : value));
            if (field.getName().equals("year")) {
                out.add("dbName='" + getDbName() + "'");
            }
        }
        return out.toString();
    }
}
