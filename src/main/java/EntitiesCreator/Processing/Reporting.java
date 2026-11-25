package EntitiesCreator.Processing;

import EntitiesCreator.Classes.Account;
import EntitiesCreator.Classes.EntityClass;
import EntitiesCreator.Classes.OpResult;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Writes the report file and the console summary.
 *
 * <p>The section titles are quoted in the runbook: keep them stable. A real-run report lists what was created,
 * updated or failed; a dry-run report lists what a real run would do. Both end with the manual lists and the
 * warning sections.
 */
public class Reporting {
    private static final Logger logger = Logger.getLogger(Reporting.class.getName());

    /** First line of a dry-run report and console summary. */
    public static final String DRY_RUN_BANNER = "DRY RUN - nothing was written to the database";

    /** Written under a section title when the section has no lines. */
    public static final String NO_DATA = "(no data)";

    /** Report file name used when {@code outputReportFileName} is empty. */
    public static final String DEFAULT_REPORT_FILENAME = "Entities_Report.txt";
    private static final String DRY_RUN_SUFFIX = "_DryRun";

    private static final String SEPARATOR = "\n------------------------------------\n\n";

    /**
     * The report file to write (T1). The name comes from the config, or the default when it is empty.
     * A dry run adds "_DryRun" before the extension so it never overwrites a real-run report.
     * When the file already exists, " (1)", " (2)"... is added before the extension, like Windows does.
     *
     * @param directory      the report folder
     * @param configuredName {@code outputReportFileName}, possibly null or blank
     * @param dryRun         whether this is a dry run
     * @return a report file that doesn't exist yet
     */
    public static File reportFile(File directory, String configuredName, boolean dryRun) {
        String name = (configuredName == null || configuredName.isBlank()) ? DEFAULT_REPORT_FILENAME : configuredName.strip();
        String base = baseName(name);
        String extension = name.substring(base.length());
        if (dryRun) {
            base = base + DRY_RUN_SUFFIX;
        }
        File file = new File(directory, base + extension);
        for (int n = 1; file.exists(); n++) {
            file = new File(directory, base + " (" + n + ")" + extension);
        }
        return file;
    }

    /**
     * The file name without its extension ("Report.txt" -> "Report"; "Report" -> "Report").
     *
     * @param fileName a file name
     * @return the name without the last extension
     */
    public static String baseName(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot > 0 ? fileName.substring(0, dot) : fileName;
    }

    /**
     * Prints the verbose console summary: existing entities, SAF-T entities, entities and accounts to create.
     *
     * @param dryRun whether to print the dry-run banner first
     */
    public static void printFullOutput(boolean dryRun){
        if (dryRun) {
            System.out.println(DRY_RUN_BANNER);
        }
        printSection("Existing Entities", nifAndName(EntitiesProcessing.getEntitiesExisting().values()));
        printSection("Saft Entities", nifAndName(EntitiesProcessing.getEntitiesSaft().values()));
        printEntitiesToCreate();
        printAccountsToCreate();
    }
    /**
     * Prints the short console summary: entities and accounts to create.
     *
     * @param dryRun whether to print the dry-run banner first
     */
    public static void printShortOutput(boolean dryRun){
        if (dryRun) {
            System.out.println(DRY_RUN_BANNER);
        }
        printEntitiesToCreate();
        printAccountsToCreate();
    }

    /**
     * Writes the report file. A write error is printed and logged, not thrown: the database work is already done.
     *
     * @param outputFile the file from {@link #reportFile}
     * @param dryRun     whether to write the dry-run report
     */
    public static void writeReport(File outputFile, boolean dryRun){
        try (FileWriter myWriter = new FileWriter(outputFile)) {
            if (dryRun){
                writeDryRunReport(myWriter);
            }else{
                writeSQLReport(myWriter);
            }
            writeWarningSections(myWriter);
            System.out.println("Successfully wrote " + (dryRun ? "dry-run" : "SQL") + " report file: " + outputFile.getPath());
        } catch (IOException e) {
            System.out.println("An error occurred writing the report file: " + e.getMessage());
            logger.log(Level.SEVERE, "Cannot write report file " + outputFile.getPath(), e);
        }
    }

    private static void writeDryRunReport(FileWriter myWriter) throws IOException {
        myWriter.write(DRY_RUN_BANNER + "\n\n");

        writeSection(myWriter, "Entities To Create", nifAccountAndName(EntitiesProcessing.getEntitiesToCreateAccounts().values()));
        myWriter.write(SEPARATOR);
        writeSection(myWriter, "Entities To Update (add client account)", nifAccountAndName(EntitiesProcessing.getEntitiesToUpdateAccounts().values()));
        myWriter.write(SEPARATOR);
        writeManualSections(myWriter);
    }

    private static void writeSQLReport(FileWriter myWriter) throws IOException {
        myWriter.write("Entities created via SQL\n\n");
        writeSection(myWriter, "Entities Created ", results(EntitiesProcessing.getSqlInsertResult(), true));
        myWriter.write("\n");
        writeSection(myWriter, " Entities NOT Created ", results(EntitiesProcessing.getSqlInsertResult(), false));

        myWriter.write(SEPARATOR);

        myWriter.write("Entities updated via SQL\n\n");
        writeSection(myWriter, "Entities updated ", results(EntitiesProcessing.getSqlUpdateResult(), true));
        myWriter.write("\n");
        writeSection(myWriter, " Entities NOT Updated ", results(EntitiesProcessing.getSqlUpdateResult(), false));

        myWriter.write(SEPARATOR);
        writeManualSections(myWriter);
    }

    private static void writeManualSections(FileWriter myWriter) throws IOException {
        writeSection(myWriter, "Entities To Create External Market & Odd Letters", nifAndName(EntitiesProcessing.getEntitiesExternal().values()));
        myWriter.write(SEPARATOR);
        writeSection(myWriter, "Entities To Create Client Accounts Manually", nifAndName(EntitiesProcessing.getEntitiesToAddClientAccountsManually().values()));
    }

    /**
     * Sections shared by both reports: SAF-T customers that were skipped (T3) and
     * groups under 21111 that are not named "Clientes X" (T5).
     */
    private static void writeWarningSections(FileWriter myWriter) throws IOException {
        myWriter.write(SEPARATOR);
        writeSection(myWriter, "SAF-T Customers Skipped (missing CustomerTaxID or CompanyName)", EntitiesProcessing.getCustomersSkipped());

        myWriter.write(SEPARATOR);
        List<String> groups = new ArrayList<>();
        for (Account group : AccountsProcessing.getInvalidClientGroups().values()) {
            groups.add(group.getNumber() + " : " + group.getName());
        }
        writeSection(myWriter, "Account Groups Under 21111 Not Named 'Clientes X' (not used)", groups);
    }

    /** Writes a title, a blank line and the lines, or "(no data)" when there are none. */
    private static void writeSection(FileWriter myWriter, String title, List<String> lines) throws IOException {
        myWriter.write(title + "\n\n");
        if (lines.isEmpty()) {
            myWriter.write(NO_DATA + "\n");
        }
        for (String line : lines) {
            myWriter.write(line + "\n");
        }
    }

    private static void printSection(String title, List<String> lines) {
        System.out.println(title);
        if (lines.isEmpty()) {
            System.out.println(NO_DATA);
        }
        for (String line : lines) {
            System.out.println(line);
        }
        System.out.println("--------------");
    }

    private static List<String> nifAndName(Collection<EntityClass> entities) {
        List<String> lines = new ArrayList<>();
        for (EntityClass entityClass : entities) {
            lines.add(entityClass.getNif() + " : " + entityClass.getName());
        }
        return lines;
    }

    private static List<String> nifAccountAndName(Collection<EntityClass> entities) {
        List<String> lines = new ArrayList<>();
        for (EntityClass entityClass : entities) {
            lines.add(entityClass.getNif() + " : " + entityClass.getClientAccount() + " : " + entityClass.getName());
        }
        return lines;
    }

    /** Successful results as "NIF : account : name"; failed ones with the error type appended. */
    private static List<String> results(List<OpResult<EntityClass>> opResults, boolean successful) {
        List<String> lines = new ArrayList<>();
        for (OpResult<EntityClass> opResult : opResults) {
            if ((opResult.getType() == OpResult.Type.SUCCESS) != successful) {
                continue;
            }
            EntityClass entityClass = opResult.getValue();
            String line = entityClass.getNif() + " : " + entityClass.getClientAccount() + " : " + entityClass.getName();
            lines.add(successful ? line : line + " : " + opResult.getType().toString());
        }
        return lines;
    }

    private static void printEntitiesToCreate() {
        printSection("Entities To Create Internal Market", nifAndName(EntitiesProcessing.getEntitiesInternal().values()));
        printSection("Entities To Create External Market & Odd Letters", nifAndName(EntitiesProcessing.getEntitiesExternal().values()));
    }

    private static void printAccountsToCreate() {
        printSection("Accounts To Create Internal", nifAccountAndName(EntitiesProcessing.getEntitiesToCreateAccounts().values()));
    }

}
