package EntitiesCreator;

import EntitiesCreator.Classes.OpResult;
import EntitiesCreator.DataBaseAccess.SqlController;
import EntitiesCreator.FileAccess.Config;
import EntitiesCreator.Processing.AccountsProcessing;
import EntitiesCreator.Processing.EntitiesProcessing;
import EntitiesCreator.Processing.Reporting;
import com.opencsv.exceptions.CsvValidationException;
import org.xml.sax.SAXException;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.xml.parsers.ParserConfigurationException;
import java.io.File;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;

public class Main {

    private static Config config = Config.getInstance();

    //Default Values
    private static final String DEFAULT_REPORT_FILENAME = "Entities_Report.txt";
    private static final String DEFAULT_SCRIPT_FILENAME = "Entities_Script.txt";





    public static void main(String[] args) {

        String configFilePath
                = System.getenv("APPDATA")
                + "\\EntitiesCreator";

        //Open the Config File and read the data
        OpResult<Config> readConfig = Config.readConfig(configFilePath);

        switch (readConfig.getType()) {
            case SUCCESS:
                config = readConfig.getValue();
                if(config.isVerboseOutput()) {
                    System.out.println(config.toString());
                }
                //SqlController.SetConnectionParameters(config.getDBUrl(), config.getDBName(), config.getDBUsername(), config.getDBPassword());

                break;
            case CONFIG_CREATED:
                System.out.println("Ficheiro Configuração Não Encontrado.\nFoi criado um ficheiro de demonstração no diretorio:\n"
                                + configFilePath
                                + "\nPor favor configure-o corretamente antes de prosseguir."
                );
                System.exit(-1);
                break;
            default:
                System.out.println("Erro na leitura da configuração!\n"
                        + readConfig.getError().toString());
                System.exit(-1);
                break;
        }

/*
            args = new String[]{
                    "src/Files/saft.xml"//InputSaftFile
                    , "src/Files/ett.txt"//ExistingEntitiesFile
                    , "src/Files/ap.txt"//ExistingAccountsFile
                    //,"-rp"//ReportOutputPath
                    //,"src/Files/"//ReportOutputPath
                    //,"-rn"//ReportOutputFileName
                    //,"report"//ReportOutputFileName
                    //,"-sp"//ScriptOutputPath
                    //,"src/Files/"//ScriptOutputPath
                    //,"-sn"//ScriptOutputFileName
                    //,"script"//Script OutputFileName
                    //,"-v"//VerboseOutput
            };



        if (args.length <3){
            System.out.println(USAGE);
            return;
        }
        String inputSaftPath = args[0];
        String inputEntitiesExistingPath = args[1];
        String inputExistingAccountsPath = args[2];
        String reportOutputFilePath = null;
        String reportOutputFileName = null;
        String scriptOutputFilePath = null;
        String scriptOutputFileName = null;

        for (int i = 3; i < args.length; i+=2) {
            switch (args[i]){
                case "-rp":
                    if (args[i+1].startsWith("-") || args[i+1].isEmpty()){
                        System.out.println(USAGE);
                        return;
                    }else{
                        reportOutputFilePath = args[i+1];
                    }
                    break;
                case "-rn":
                    if (args[i+1].startsWith("-") || args[i+1].isEmpty()){
                        System.out.println(USAGE);
                        return;
                    }else{
                        reportOutputFileName = args[i+1];
                    }
                    break;
                case "-sp":
                    if (args[i+1].startsWith("-") || args[i+1].isEmpty()){
                        System.out.println(USAGE);
                        return;
                    }else{
                        scriptOutputFilePath = args[i+1];
                    }
                    break;
                case "-sn":
                    if (args[i+1].startsWith("-") || args[i+1].isEmpty()){
                        System.out.println(USAGE);
                        return;
                    }else{
                        scriptOutputFileName = args[i+1];
                    }
                    break;
                case "-v":
                    VERBOSE_FLAG = true;
                    break;
                default:
                    System.out.println(USAGE);
                    return;
            }
        }
*/
//        File inputSaftFile = new File(config.getInputSaftFilePath());
//        File inputExistingEntititesFile = new File(config.getInputEntitiesFilePath());
//        File inputExistingAccountsFile = new File(config.getInputAccountPlanFilePath());

        File inputSaftFile = null;
        File inputExistingEntititesFile = null;
        File inputExistingAccountsFile = null;

        File reportOutputFile;
        File scriptOutputFile = null;

        if(!config.isLoadFilesFromCfg()) {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            }catch(Exception ex) {
                ex.printStackTrace();
            }

            JFileChooser chooser = new JFileChooser();
            chooser.setFileFilter(new FileNameExtensionFilter("SAF-T File", "xml"));

            int status = chooser.showOpenDialog(null);
            if (status == JFileChooser.APPROVE_OPTION) {
                inputSaftFile = chooser.getSelectedFile();
            }
            if (inputSaftFile == null) {
                System.out.println("Can't open SAF-T File!.");
                System.exit(-1);
            }
        }else{
            inputSaftFile = new File(config.getInputSaftFilePath());
            inputExistingEntititesFile = new File(config.getInputEntitiesFilePath());
            inputExistingAccountsFile = new File(config.getInputAccountPlanFilePath());
        }


        //Checking SAF-T File
            if (!inputSaftFile.exists()) {
                System.out.println("Can't find SAF-T file: " + config.getInputSaftFilePath());
                return;
            } else if (!inputSaftFile.getName().endsWith(".xml")) {
                System.out.println("SAF-T file not correct: " + config.getInputSaftFilePath());
                return;
            }

        if (!config.isGetDataViaSQL()) {
            if (!config.isLoadFilesFromCfg()) {
                JFileChooser chooser = new JFileChooser();
                chooser.setFileFilter(new FileNameExtensionFilter("Entities File", "csv"));

                int status = chooser.showOpenDialog(null);
                if (status == JFileChooser.APPROVE_OPTION) {
                    inputExistingEntititesFile = chooser.getSelectedFile();
                }
                if (inputExistingEntititesFile == null) {
                    System.out.println("Can't open entities File!.");
                    System.exit(-1);
                }
            }
            //Checking Existing Entities File
            if (!inputExistingEntititesFile.exists()) {
                System.out.println("Can't find existing entities file: " + config.getInputEntitiesFilePath());
                return;
            } else if (!inputExistingEntititesFile.getName().endsWith(".txt")) {
                System.out.println("Existing entities file not correct: " + config.getInputEntitiesFilePath());
            }
            if (!config.isLoadFilesFromCfg()) {
                JFileChooser chooser = new JFileChooser();
                chooser.setFileFilter(new FileNameExtensionFilter("Account Plan File", "csv"));

                int status = chooser.showOpenDialog(null);
                if (status == JFileChooser.APPROVE_OPTION) {
                    inputExistingAccountsFile = chooser.getSelectedFile();
                }
                if (inputExistingAccountsFile == null) {
                    System.out.println("Can't open accounts File!.");
                    System.exit(-1);
                }
            }

            //Checking Existing Accounts File
            if (!inputExistingAccountsFile.exists()) {
                System.out.println("Can't find existing entities file: " + config.getInputAccountPlanFilePath());
                return;
            } else if (!inputExistingAccountsFile.getName().endsWith(".txt")) {
                System.out.println("Existing entities file not correct: " + config.getInputAccountPlanFilePath());
            }
        }

        //Checking report output path
        if (config.getOutputReportFilePath() == null || config.getOutputReportFilePath().isEmpty()) {
            System.out.println("Report Output File directory not specified, using input SAF-T directory.");
            reportOutputFile = new File(inputSaftFile.getParent());
            System.out.println("Report Output File directory: " + reportOutputFile.getPath());
        } else {
            reportOutputFile = new File(config.getOutputReportFilePath());
            if (!reportOutputFile.exists()) {
                System.out.println("Report Output directory doesn't exist, will be created.");
                if (reportOutputFile.mkdirs()) {
                    System.out.println("Report Output directory created.");
                } else {
                    System.out.println("Report Output directory could not be created.");
                    return;
                }
            } else if (reportOutputFile.exists() && !reportOutputFile.isDirectory()) {
                System.out.println("Report Output path not a directory");
                return;
            }
        }

        //Checking output report file name
        if (config.getOutputReportFileName() == null || config.getOutputReportFileName().isEmpty()) {

            System.out.println("No report output file name specified, using default file name.");


            reportOutputFile = new File(reportOutputFile.getPath() + "/" + DEFAULT_REPORT_FILENAME);

        }else {
            reportOutputFile = new File(reportOutputFile.getPath() + "/" +config.getOutputReportFileName());
        }

        if (!config.isInsertViaSQL()) {
            //Checking script output path
            if (config.getOutputScriptFilePath() == null || config.getOutputScriptFilePath().isEmpty()) {
                System.out.println("Script Output File directory not specified, using input SAF-T directory.");
                scriptOutputFile = new File(inputSaftFile.getParent());
                System.out.println("Script Output File directory: " + scriptOutputFile.getPath());
            } else {
                scriptOutputFile = new File(config.getOutputScriptFilePath());
                if (!scriptOutputFile.exists()) {
                    System.out.println("Script Output directory doesn't exist, will be created.");
                    if (scriptOutputFile.mkdirs()) {
                        System.out.println("Script Output directory created.");
                    } else {
                        System.out.println("Script Output directory could not be created.");
                        return;
                    }
                } else if (scriptOutputFile.exists() && !scriptOutputFile.isDirectory()) {
                    System.out.println("Script Output path not a directory");
                    return;
                }
            }

            //Checking output script file name
            if (config.getOutputScriptFileName() == null || config.getOutputScriptFileName().isEmpty()) {

                System.out.println("No script output file name specified, using default file name.");


                scriptOutputFile = new File(scriptOutputFile.getPath() + "/" + DEFAULT_SCRIPT_FILENAME);

            }else {
                scriptOutputFile = new File(scriptOutputFile.getPath() + "/" +config.getOutputScriptFileName());
            }
        }

        //Check if connection is valid
        if (config.isInsertViaSQL() || config.isGetDataViaSQL()){
            SqlController.SetConnectionParameters(config.getDbUrl(),config.getDbName(),config.getDbUsername(),config.getDbPassword());
            try {
                Connection connection = SqlController.GetConnection();

                if (!connection.isValid(2)) {
                    System.out.println("Connection is not valid");
                    SqlController.CloseConnection(connection);
                    return;
                }

                SqlController.CloseConnection(connection);
            } catch (SQLException e) {
                System.out.println(e.getMessage());
                throw new RuntimeException(e);
            }
        }

        System.out.println("\n\n\n");
        try {
            EntitiesProcessing.processSaft(inputSaftFile);
            EntitiesProcessing.readExistingEntities();
            EntitiesProcessing.filterEntities();
            AccountsProcessing.processAccounts();
            AccountsProcessing.filterLastAccounts();
            AccountsProcessing.matchAccountsToClients();
            EntitiesProcessing.generateEntities(scriptOutputFile);
            Reporting.writeReport(reportOutputFile);
            if (config.isVerboseOutput()) {
                System.out.println("\n\n\n");
                Reporting.printFullOutput();
            }else{
                System.out.println("\n\n\n");
                Reporting.printShortOutput();
            }
        } catch (ParserConfigurationException | IOException | CsvValidationException | SQLException | SAXException e) {
            System.out.println(e.getMessage());
            throw new RuntimeException(e);
        }

    }


}