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
            + "        <getDataViaSQL>false</getDataViaSQL>\n"
            + "        <insertViaSQL>false</insertViaSQL>\n"
            + "        <correctEntitiesCapitalization>true</correctEntitiesCapitalization>\n"
            + "        <verboseOutput>false</verboseOutput>\n"
            + "        <loadFilesFromCfg>false</loadFilesFromCfg>\n"
            + "    </program>\n"
            + "    <files>\n"
            + "        <inputSaftFilePath>src/Files/saft.xml</inputSaftFilePath>\n"
            + "        <inputEntitiesFilePath>src/Files/ett.txt</inputEntitiesFilePath>\n"
            + "        <inputAccountPlanFilePath>src/Files/ap.txt</inputAccountPlanFilePath>\n"
            + "        <skipInputFilesFirstLine>false</skipInputFilesFirstLine>\n"
            + "        <outputReportFilePath>src/Files/</outputReportFilePath>\n"
            + "        <outputScriptFilePath>src/Files/</outputScriptFilePath>\n"
            + "        <outputReportFileName>Entities_report.txt</outputReportFileName>\n"
            + "        <outputScriptFileName>Entities_Script.txt</outputScriptFileName>\n"
            + "    </files>\n"
            + "    <database>\n"
            + "        <url>DataBaseURL</url>\n"
            + "        <name>DataBaseName</name>\n"
            + "        <username>DataBaseAccessUsername</username>\n"
            + "        <password>DataBaseAccessPassword</password>        \n"
            + "    </database>\n"
            + "</root>";

    //Program Configurations
    private boolean getDataViaSQL;
    private boolean insertViaSQL;
    private boolean correctEntitiesCapitalization;
    private boolean verboseOutput;
    private boolean loadFilesFromCfg;
    //End Program Configurations

    //Files Configurations
    private String inputSaftFilePath;
    private String inputEntitiesFilePath;
    private String inputAccountPlanFilePath;
    private boolean skipInputFilesFirstLine;
    private String outputReportFilePath;
    private String outputScriptFilePath;
    private String outputReportFileName;
    private String outputScriptFileName;
    //End Files Configurations

    //DataBase Configurations
    private String dbUrl;
    private String dbName;
    private String dbUsername;
    private String dbPassword;
    //End DataBase Configurations


    //Singleton Configuration

    private static Config instance = null;


    private Config() {
        this.getDataViaSQL = false;
        this.insertViaSQL = false;
        this.correctEntitiesCapitalization = false;
        this.verboseOutput = false;
        this.loadFilesFromCfg = false;

        this.inputSaftFilePath = null;
        this.inputEntitiesFilePath = null;
        this.inputAccountPlanFilePath = null;
        this.skipInputFilesFirstLine = false;
        this.outputReportFilePath = null;
        this.outputScriptFilePath = null;
        this.outputReportFileName = null;
        this.outputScriptFileName = null;

        this.dbUrl = null;
        this.dbName = null;
        this.dbUsername = null;
        this.dbPassword = null;

    }


    public static Config getInstance() {
        if (instance == null) {
            instance = new Config();
        }
        return instance;
    }


    public boolean isGetDataViaSQL() {
        return getDataViaSQL;
    }

    public void setGetDataViaSQL(boolean getDataViaSQL) {
        this.getDataViaSQL = getDataViaSQL;
    }

    public boolean isInsertViaSQL() {
        return insertViaSQL;
    }

    public void setInsertViaSQL(boolean insertViaSQL) {
        this.insertViaSQL = insertViaSQL;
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

    public String getInputEntitiesFilePath() {
        return inputEntitiesFilePath;
    }

    public void setInputEntitiesFilePath(String inputEntitiesFilePath) {
        this.inputEntitiesFilePath = inputEntitiesFilePath;
    }

    public String getInputAccountPlanFilePath() {
        return inputAccountPlanFilePath;
    }

    public void setInputAccountPlanFilePath(String inputAccountPlanFilePath) {
        this.inputAccountPlanFilePath = inputAccountPlanFilePath;
    }

    public boolean isSkipInputFilesFirstLine() {
        return skipInputFilesFirstLine;
    }

    public void setSkipInputFilesFirstLine(boolean skipInputFilesFirstLine) {
        this.skipInputFilesFirstLine = skipInputFilesFirstLine;
    }

    public String getOutputReportFilePath() {
        return outputReportFilePath;
    }

    public void setOutputReportFilePath(String outputReportFilePath) {
        this.outputReportFilePath = outputReportFilePath;
    }

    public String getOutputScriptFilePath() {
        return outputScriptFilePath;
    }

    public void setOutputScriptFilePath(String outputScriptFilePath) {
        this.outputScriptFilePath = outputScriptFilePath;
    }

    public String getOutputReportFileName() {
        return outputReportFileName;
    }

    public void setOutputReportFileName(String outputReportFileName) {
        this.outputReportFileName = outputReportFileName;
    }

    public String getOutputScriptFileName() {
        return outputScriptFileName;
    }

    public void setOutputScriptFileName(String outputScriptFileName) {
        this.outputScriptFileName = outputScriptFileName;
    }



    public String getDbUrl() {
        return dbUrl;
    }

    public void setDbUrl(String dbUrl) {
        this.dbUrl = dbUrl;
    }

    public String getDbName() {
        return dbName;
    }

    public void setDbName(String dbName) {
        this.dbName = dbName;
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

                    readConfig.setGetDataViaSQL(Boolean.parseBoolean(element.getElementsByTagName("getDataViaSQL").item(0).getTextContent()));
                    readConfig.setInsertViaSQL(Boolean.parseBoolean(element.getElementsByTagName("insertViaSQL").item(0).getTextContent()));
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
                    readConfig.setInputEntitiesFilePath(element.getElementsByTagName("inputEntitiesFilePath").item(0).getTextContent());
                    readConfig.setInputAccountPlanFilePath(element.getElementsByTagName("inputAccountPlanFilePath").item(0).getTextContent());
                    readConfig.setSkipInputFilesFirstLine(Boolean.parseBoolean(element.getElementsByTagName("skipInputFilesFirstLine").item(0).getTextContent()));
                    readConfig.setOutputReportFilePath(element.getElementsByTagName("outputReportFilePath").item(0).getTextContent());
                    readConfig.setOutputScriptFilePath(element.getElementsByTagName("outputScriptFilePath").item(0).getTextContent());
                }
            }


            NodeList listaDb = doc.getElementsByTagName("database");

            for (int temp = 0; temp < listaDb.getLength(); temp++) {

                Node node = listaDb.item(temp);

                if (node.getNodeType() == Node.ELEMENT_NODE) {

                    Element element = (Element) node;

                    readConfig.setDbUrl(element.getElementsByTagName("url").item(0).getTextContent());
                    readConfig.setDbName(element.getElementsByTagName("name").item(0).getTextContent());
                    readConfig.setDbUsername(element.getElementsByTagName("username").item(0).getTextContent());
                    readConfig.setDbPassword(element.getElementsByTagName("password").item(0).getTextContent());
                }
            }


            configResult = new OpResult<>(OpResult.Type.SUCCESS, readConfig);
            return configResult;
        } catch (ParserConfigurationException | SAXException | IOException e) {
            configResult = new OpResult<>(OpResult.Type.EX_ERROR, e);
            return configResult;
        }
    }

    @Override
    public String toString() {
        return "Config{" +
                "\ngetDataViaSQL=" + getDataViaSQL +
                ",\n insertViaSQL=" + insertViaSQL +
                ",\n correctEntitiesCapitalization=" + correctEntitiesCapitalization +
                ",\n verboseOutput=" + verboseOutput +
                ",\n loadFilesFromCfg=" + loadFilesFromCfg +
                ",\n inputSaftFilePath='" + inputSaftFilePath + '\'' +
                ",\n inputEntitiesFilePath='" + inputEntitiesFilePath + '\'' +
                ",\n inputAccountPlanFilePath='" + inputAccountPlanFilePath + '\'' +
                ",\n skipInputFilesFirstLine=" + skipInputFilesFirstLine +
                ",\n outputReportFilePath='" + outputReportFilePath + '\'' +
                ",\n outputScriptFilePath='" + outputScriptFilePath + '\'' +
                ",\n outputReportFileName='" + outputReportFileName + '\'' +
                ",\n outputScriptFileName='" + outputScriptFileName + '\'' +
                ",\n dbUrl='" + dbUrl + '\'' +
                ",\n dbName='" + dbName + '\'' +
                ",\n dbUsername='" + dbUsername + '\'' +
                ",\n dbPassword='" + dbPassword + '\'' +
                '}';
    }
}
