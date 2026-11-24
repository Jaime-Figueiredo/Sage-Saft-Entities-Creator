package EntitiesCreator.FileAccess;

import EntitiesCreator.Classes.OpResult;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

public class Config {

    private static final String exampleConfig = "<?xml version=\"1.1\" encoding=\"UTF-8\"?>\n"
            + "<root>\n"
            + "    <program>\n"
            + "        <correctEntitiesCapitalization>true</correctEntitiesCapitalization>\n"
            + "        <verboseOutput>false</verboseOutput>\n"
            + "        <loadFilesFromCfg>false</loadFilesFromCfg>\n"
            + "    </program>\n"
            + "    <files>\n"
            + "        <inputSaftFilePath>src/Files/saft.xml</inputSaftFilePath>\n"
            + "        <outputReportFilePath>src/Files/</outputReportFilePath>\n"
            + "        <outputReportFileName>Entities_report.txt</outputReportFileName>\n"
            + "    </files>\n"
            + "    <database>\n"
            + "        <url>DataBaseURL</url>\n"
            + "        <clientCode>LEL</clientCode>\n"
            + "        <year>2026</year>\n"
            + "        <username>DataBaseAccessUsername</username>\n"
            + "        <!-- Leave empty: the tool asks for the password and saves it here encrypted -->\n"
            + "        <password></password>\n"
            + "    </database>\n"
            + "</root>";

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


    public static Config getInstance() {
        if (instance == null) {
            instance = new Config();
        }
        return instance;
    }


    public boolean isCorrectEntitiesCapitalization() {
        return correctEntitiesCapitalization;
    }

    public void setCorrectEntitiesCapitalization(boolean correctEntitiesCapitalization) {
        this.correctEntitiesCapitalization = correctEntitiesCapitalization;
    }

    public boolean isVerboseOutput() {
        return verboseOutput;
    }

    public void setVerboseOutput(boolean verboseOutput) {
        this.verboseOutput = verboseOutput;
    }

    public boolean isLoadFilesFromCfg() { return loadFilesFromCfg; }

    public void setLoadFilesFromCfg(boolean loadFilesFromCfg) { this.loadFilesFromCfg = loadFilesFromCfg; }



    public String getInputSaftFilePath() {
        return inputSaftFilePath;
    }

    public void setInputSaftFilePath(String inputSaftFilePath) {
        this.inputSaftFilePath = inputSaftFilePath;
    }

    public String getOutputReportFilePath() {
        return outputReportFilePath;
    }

    public void setOutputReportFilePath(String outputReportFilePath) {
        this.outputReportFilePath = outputReportFilePath;
    }

    public String getOutputReportFileName() {
        return outputReportFileName;
    }

    public void setOutputReportFileName(String outputReportFileName) {
        this.outputReportFileName = outputReportFileName;
    }



    public String getDbUrl() {
        return dbUrl;
    }

    public void setDbUrl(String dbUrl) {
        this.dbUrl = dbUrl;
    }

    /** Suffix of the Sage for Accountants accounting database name (e.g. LEL2026ACtb). */
    public static final String DB_NAME_SUFFIX = "ACtb";

    public String getClientCode() {
        return clientCode;
    }

    public void setClientCode(String clientCode) {
        this.clientCode = clientCode;
    }

    public String getYear() {
        return year;
    }

    public void setYear(String year) {
        this.year = year;
    }

    /** The company database name, built from the client code and the year: client code + year + "ACtb". */
    public String getDbName() {
        return buildDbName(clientCode, year);
    }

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

    public String getDbUsername() {
        return dbUsername;
    }

    public void setDbUsername(String dbUsername) {
        this.dbUsername = dbUsername;
    }

    public String getDbPassword() {
        return dbPassword;
    }

    public void setDbPassword(String dbPassword) {
        this.dbPassword = dbPassword;
    }

    /** True when config.xml has no password yet: the tool runs the password setup instead of a normal run. */
    public boolean isPasswordMissing() {
        return passwordMissing;
    }

    public void setPasswordMissing(boolean passwordMissing) {
        this.passwordMissing = passwordMissing;
    }



    /**
     * Metodo que le o ficheiro config e o guarda na instancia da classe
     *
     * @param configPath O caminho para o ficheiro config
     * @return True/False Consoante o sucesso da leitura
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
                FileWriter fw = new FileWriter(file.getAbsoluteFile());
                BufferedWriter bw = new BufferedWriter(fw);
                bw.write(Config.exampleConfig);
                bw.close();
                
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

    @Override
    public String toString() {
        return "Config{" +
                "\ncorrectEntitiesCapitalization=" + correctEntitiesCapitalization +
                ",\n verboseOutput=" + verboseOutput +
                ",\n loadFilesFromCfg=" + loadFilesFromCfg +
                ",\n inputSaftFilePath='" + inputSaftFilePath + '\'' +
                ",\n outputReportFilePath='" + outputReportFilePath + '\'' +
                ",\n outputReportFileName='" + outputReportFileName + '\'' +
                ",\n dbUrl='" + dbUrl + '\'' +
                ",\n clientCode='" + clientCode + '\'' +
                ",\n year='" + year + '\'' +
                ",\n dbName='" + getDbName() + '\'' +
                ",\n dbUsername='" + dbUsername + '\'' +
                ",\n dbPassword='" + (dbPassword == null || dbPassword.isEmpty() ? "" : "********") + '\'' + // S2
                '}';
    }
}
