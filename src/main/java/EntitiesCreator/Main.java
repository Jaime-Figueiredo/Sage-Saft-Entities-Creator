package EntitiesCreator;

import EntitiesCreator.Classes.OpResult;
import EntitiesCreator.DataBaseAccess.DatabaseCheck;
import EntitiesCreator.DataBaseAccess.SqlController;
import EntitiesCreator.FileAccess.Config;
import EntitiesCreator.FileAccess.LogFile;
import EntitiesCreator.FileAccess.PasswordProtection;
import EntitiesCreator.Processing.AccountsProcessing;
import EntitiesCreator.Processing.EntitiesProcessing;
import EntitiesCreator.Processing.Reporting;
import org.xml.sax.SAXException;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.xml.parsers.ParserConfigurationException;
import java.io.BufferedReader;
import java.io.Console;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.SQLException;
import java.nio.file.Path;
import java.time.Year;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Entry point of Sage-Saft-Entities-Creator.
 *
 * <p>The run goes through these steps, stopping at the first one that fails:
 * <ol>
 *   <li>read {@code %APPDATA%\Sage-Saft-Entities-Creator\config.xml} (or create a sample one and exit);</li>
 *   <li>if the config has no password, run the password setup and exit;</li>
 *   <li>pick the SAF-T file (file chooser, or the path in the config) and the report folder;</li>
 *   <li>test the connection and run {@link DatabaseCheck};</li>
 *   <li>ask the operator to confirm the client and year, whether this is a dry run and, for a real run,
 *       whether the Sage backup was made;</li>
 *   <li>run the pipeline: read the SAF-T, read {@code Terce}, classify, read {@code Conta}, assign account
 *       numbers, write (real run only) and report.</li>
 * </ol>
 *
 * <p>All state lives in static fields of the processing classes, so the tool processes one SAF-T file per run.
 */
public class Main {

    private static final Logger logger = Logger.getLogger(Main.class.getName());

    private static Config config = Config.getInstance();

    /**
     * Runs the tool. Exits with 0 on success or when the operator cancels, and with a non-zero code on an error.
     *
     * @param args ignored; everything is read from {@code config.xml} and the console
     */
    public static void main(String[] args) {

        String configFilePath = Path.of(System.getenv("APPDATA"), Config.CONFIG_FOLDER).toString();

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
                        + readConfig.getError().getMessage());
                System.exit(-1);
                break;
        }

        //No password in config.xml yet: password setup mode (S1), then close
        if (config.isPasswordMissing()) {
            System.exit(runPasswordSetup(Path.of(configFilePath, "config.xml")) ? 0 : -1);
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

        //Check that it is a Sage company database the tool can write to (validity + O3 schema check)
        try {
            List<String> problems = DatabaseCheck.check();
            if (!problems.isEmpty()) {
                System.out.println("Database " + config.getDbName() + " can't be used:");
                for (String problem : problems) {
                    System.out.println("  - " + problem);
                }
                System.exit(-1);
            }
        } catch (SQLException | IOException e) {
            System.out.println("Can't check database " + config.getDbName() + ": " + e.getMessage());
            System.exit(-1);
        }

        //Show client and year, warn if the year is not the current one, and ask to confirm
        System.out.println();
        System.out.println("Client:   " + config.getClientCode());
        System.out.println("Year:     " + config.getYear());
        System.out.println("Database: " + config.getDbName());
        String currentYear = String.valueOf(Year.now().getValue());
        if (!currentYear.equals(config.getYear())) {
            System.out.println("WARNING: the database year (" + config.getYear() + ") is not the current year (" + currentYear + ").");
        }
        if (!askYesNo("Is this the right client and year?", false)) {
            System.out.println("Cancelled. Set <clientCode> and <year> in config.xml and run again.");
            System.exit(0);
        }

        boolean dryRun = askDryRun();

        //A real run writes to the database: ask whether the Sage backup was done
        if (!dryRun && !askYesNo("Was a Sage backup of this company made before this run?", false)) {
            System.out.println("Cancelled. Make a Sage backup of the company first, then run again.");
            System.exit(0);
        }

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
        boolean dryRun = askYesNo("Dry run? Nothing will be written to the database.", true);
        if (dryRun) {
            System.out.println("Dry run: nothing will be written to the database.");
        } else {
            System.out.println("Real run: entities and accounts will be written to the database.");
        }
        return dryRun;
    }

    /**
     * Password setup mode (S1): asks for the database password twice, encrypts it with Windows DPAPI for
     * this Windows user and saves it in config.xml. Returns true when it was saved.
     */
    private static boolean runPasswordSetup(Path configFile) {
        System.out.println("Password setup: config.xml has no database password.");
        System.out.println("It will be saved encrypted for this Windows user; only this user on this PC can use it.");
        char[] first = readPassword("Database password: ");
        if (first == null || first.length == 0) {
            System.out.println("No password entered. Nothing was saved.");
            return false;
        }
        char[] second = readPassword("Repeat the password: ");
        if (second == null || !Arrays.equals(first, second)) {
            System.out.println("The passwords don't match. Nothing was saved.");
            return false;
        }
        try {
            PasswordProtection.saveToConfig(configFile, PasswordProtection.encrypt(first));
            System.out.println("Password saved encrypted in " + configFile + ". Run the tool again to start.");
            return true;
        } catch (IOException | RuntimeException e) {
            System.out.println("Can't save the password: " + e.getMessage());
            return false;
        } finally {
            Arrays.fill(first, ' ');
            if (second != null) {
                Arrays.fill(second, ' ');
            }
        }
    }

    /** Reads a password without echo when a console is available; otherwise reads a visible line. */
    private static char[] readPassword(String prompt) {
        Console systemConsole = System.console();
        if (systemConsole != null) {
            return systemConsole.readPassword(prompt);
        }
        System.out.print(prompt + "(input will be visible) ");
        try {
            String line = console.readLine();
            return line == null ? null : line.toCharArray();
        } catch (IOException e) {
            return null;
        }
    }

    /** One reader for all console questions, so no typed-ahead input is lost between them. */
    private static final BufferedReader console = new BufferedReader(new InputStreamReader(System.in));

    /**
     * Asks a yes/no question. Enter gives the default; "y"/"yes" and "n"/"no" are accepted.
     * When no answer can be read (no console input), the default is used.
     */
    private static boolean askYesNo(String question, boolean defaultYes) {
        while (true) {
            System.out.print(question + (defaultYes ? " [Y/n]: " : " [y/N]: "));
            String answer;
            try {
                answer = console.readLine();
            } catch (IOException e) {
                answer = null;
            }
            if (answer == null) {
                System.out.println();
                return defaultYes;
            }
            answer = answer.trim().toLowerCase();
            if (answer.isEmpty()) {
                return defaultYes;
            }
            if (answer.equals("y") || answer.equals("yes")) {
                return true;
            }
            if (answer.equals("n") || answer.equals("no")) {
                return false;
            }
            System.out.println("Please answer y or n.");
        }
    }


}
