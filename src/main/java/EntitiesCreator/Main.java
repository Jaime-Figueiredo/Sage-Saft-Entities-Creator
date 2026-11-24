package EntitiesCreator;

import EntitiesCreator.Classes.OpResult;
import EntitiesCreator.DataBaseAccess.SqlController;
import EntitiesCreator.FileAccess.Config;
import EntitiesCreator.FileAccess.LogFile;
import EntitiesCreator.Processing.AccountsProcessing;
import EntitiesCreator.Processing.EntitiesProcessing;
import EntitiesCreator.Processing.Reporting;
import org.xml.sax.SAXException;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.xml.parsers.ParserConfigurationException;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class Main {

    private static final Logger logger = Logger.getLogger(Main.class.getName());

    private static Config config = Config.getInstance();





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

        File inputSaftFile = null;

        File reportOutputFile;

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
        }


        //Checking SAF-T File
            if (!inputSaftFile.exists()) {
                System.out.println("Can't find SAF-T file: " + config.getInputSaftFilePath());
                return;
            } else if (!inputSaftFile.getName().endsWith(".xml")) {
                System.out.println("SAF-T file not correct: " + config.getInputSaftFilePath());
                return;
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

        //Check if connection is valid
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

        boolean dryRun = askDryRun();

        //Checking output report file name (T1): name from config or default, "_DryRun" for a dry run, " (n)" if it exists
        if (config.getOutputReportFileName() == null || config.getOutputReportFileName().isBlank()) {
            System.out.println("No report output file name specified, using default file name.");
        }
        reportOutputFile = Reporting.reportFile(reportOutputFile, config.getOutputReportFileName(), dryRun);
        System.out.println("Report file: " + reportOutputFile.getPath());

        //Log file next to the report, same name with ".log" (O6)
        LogFile.start(new File(reportOutputFile.getParentFile(), Reporting.baseName(reportOutputFile.getName()) + ".log"));
        logger.info((dryRun ? "Dry run" : "Real run") + ", SAF-T file " + inputSaftFile.getName() + ", report " + reportOutputFile.getName());

        System.out.println("\n\n\n");
        try {
            EntitiesProcessing.processSaft(inputSaftFile);
            EntitiesProcessing.readExistingEntities();
            EntitiesProcessing.filterEntities();
            AccountsProcessing.processAccounts();
            AccountsProcessing.filterLastAccounts();
            AccountsProcessing.matchAccountsToClients();
            EntitiesProcessing.generateEntities(dryRun);
            Reporting.writeReport(reportOutputFile, dryRun);
            if (config.isVerboseOutput()) {
                System.out.println("\n\n\n");
                Reporting.printFullOutput(dryRun);
            }else{
                System.out.println("\n\n\n");
                Reporting.printShortOutput(dryRun);
            }
        } catch (ParserConfigurationException | IOException | SQLException | SAXException | RuntimeException e) {
            System.out.println("The run stopped with an error: " + e.getMessage());
            logger.log(Level.SEVERE, "The run stopped with an error", e);
            LogFile.stop();
            System.exit(1);
        }
        LogFile.stop();

    }

    /**
     * Asks whether this is a dry run. Enter, "y" or "yes" means a dry run; "n" or "no" means a real run.
     * When no answer can be read (no console input), it is a dry run, so nothing is ever written by accident.
     */
    private static boolean askDryRun() {
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
        boolean dryRun;
        while (true) {
            System.out.print("Dry run? Nothing will be written to the database. [Y/n]: ");
            String answer;
            try {
                answer = in.readLine();
            } catch (IOException e) {
                answer = null;
            }
            if (answer == null) {
                System.out.println();
                dryRun = true;
                break;
            }
            answer = answer.trim().toLowerCase();
            if (answer.isEmpty() || answer.equals("y") || answer.equals("yes")) {
                dryRun = true;
                break;
            }
            if (answer.equals("n") || answer.equals("no")) {
                dryRun = false;
                break;
            }
            System.out.println("Please answer y or n.");
        }
        if (dryRun) {
            System.out.println("Dry run: nothing will be written to the database.");
        } else {
            System.out.println("Real run: entities and accounts will be written to the database.");
        }
        return dryRun;
    }


}
