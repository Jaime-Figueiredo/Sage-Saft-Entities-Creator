package EntitiesCreator.Processing;

import EntitiesCreator.Classes.Account;
import EntitiesCreator.Classes.EntityClass;
import EntitiesCreator.Classes.OpResult;
import EntitiesCreator.FileAccess.Config;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Iterator;
import java.util.Map;

public class Reporting {
    private static Config config = Config.getInstance();

    public static final String DRY_RUN_BANNER = "DRY RUN - nothing was written to the database";

    public static void printFullOutput(boolean dryRun){
        if (dryRun) {
            System.out.println(DRY_RUN_BANNER);
        }
        printExistingEntities();
        printSaftEntities();
        printEntitiesToCreate();
        printAccountsToCreate();
    }
    public static void printShortOutput(boolean dryRun){
        if (dryRun) {
            System.out.println(DRY_RUN_BANNER);
        }
        printEntitiesToCreate();
        printAccountsToCreate();
    }

    public static void writeReport(File outputFile, boolean dryRun){
        if (dryRun){
            writeDryRunReportFile(outputFile);
        }else{
            writeSQLReportFile(outputFile);
        }
    }

    private static void writeDryRunReportFile(File outFile) {
        try (FileWriter myWriter = new FileWriter(outFile)) {
            myWriter.write(DRY_RUN_BANNER + "\n\n");

            myWriter.write("Entities To Create\n\n");
            for (EntityClass entityClass : EntitiesProcessing.getEntitiesToCreateAccounts().values()) {
                myWriter.write(entityClass.getNif() + " : " + entityClass.getClientAccount() + " : " + entityClass.getName() + "\n");
            }

            myWriter.write("\n------------------------------------\n\n");

            myWriter.write("Entities To Update (add client account)\n\n");
            for (EntityClass entityClass : EntitiesProcessing.getEntitiesToUpdateAccounts().values()) {
                myWriter.write(entityClass.getNif() + " : " + entityClass.getClientAccount() + " : " + entityClass.getName() + "\n");
            }

            myWriter.write("\n------------------------------------\n\n");

            myWriter.write("Entities To Create External Market & Odd Letters\n\n");
            for (EntityClass entityClass : EntitiesProcessing.getEntitiesExternal().values()) {
                myWriter.write(entityClass.getNif() + " : " + entityClass.getName() + "\n");
            }

            myWriter.write("\n------------------------------------\n\n");

            myWriter.write("Entities To Create Client Accounts Manually\n\n");
            for (EntityClass entityClass : EntitiesProcessing.getEntitiesToAddClientAccountsManually().values()) {
                myWriter.write(entityClass.getNif() + " : " + entityClass.getName() + "\n");
            }

            writeWarningSections(myWriter);
            System.out.println("Successfully wrote dry-run report file.");
        } catch (IOException e) {
            System.out.println("An error occurred.");
            e.printStackTrace();
        }
    }

    private static void writeSQLReportFile(File outFile) {
        try {
            FileWriter myWriter = new FileWriter(outFile);
            myWriter.write("Entities created via SQL\n\n");

            myWriter.write("Entities Created \n\n");

            Iterator<OpResult<EntityClass>> iterator = EntitiesProcessing.getSqlInsertResult().stream().filter(e -> e.getType() == OpResult.Type.SUCCESS).iterator();
            while (iterator.hasNext()) {
                EntityClass entityClass = iterator.next().getValue();
                myWriter.write(entityClass.getNif() + " : " + entityClass.getClientAccount() + " : " + entityClass.getName()+"\n");
            }

            myWriter.write("\n Entities NOT Created \n\n");

            iterator = EntitiesProcessing.getSqlInsertResult().stream().filter(e -> e.getType() != OpResult.Type.SUCCESS).iterator();
            while (iterator.hasNext()) {
                OpResult<EntityClass> opResult = iterator.next();
                EntityClass entityClass = opResult.getValue();
                myWriter.write(entityClass.getNif() + " : " + entityClass.getClientAccount() + " : " + entityClass.getName() + " : " + opResult.getType().toString() + "\n");
            }

            myWriter.write("\n------------------------------------\n\n");

            myWriter.write("Entities updated via SQL\n\n");

            myWriter.write("Entities updated \n\n");

            iterator = EntitiesProcessing.getSqlUpdateResult().stream().filter(e -> e.getType() == OpResult.Type.SUCCESS).iterator();
            while (iterator.hasNext()) {
                EntityClass entityClass = iterator.next().getValue();
                myWriter.write(entityClass.getNif() + " : " + entityClass.getClientAccount() + " : " + entityClass.getName() + "\n");
            }

            myWriter.write("\n Entities NOT Updated \n\n");

            iterator = EntitiesProcessing.getSqlUpdateResult().stream().filter(e -> e.getType() != OpResult.Type.SUCCESS).iterator();
            while (iterator.hasNext()) {
                OpResult<EntityClass> opResult = iterator.next();
                EntityClass entityClass = opResult.getValue();
                myWriter.write(entityClass.getNif() + " : " + entityClass.getClientAccount() + " : " + entityClass.getName() + " : " + opResult.getType().toString() + "\n");
            }

            myWriter.write("\n------------------------------------\n\n");

            myWriter.write("Entities To Create External Market & Odd Letters\n\n");

            Iterator<Map.Entry<String, EntityClass>> iteratorExternal = EntitiesProcessing.getEntitiesExternal().entrySet().iterator();
            while (iteratorExternal.hasNext()) {
                EntityClass entityClass = iteratorExternal.next().getValue();
                myWriter.write(entityClass.getNif() + " : " + entityClass.getName()+"\n");
            }

            myWriter.write("\n------------------------------------\n\n");

            myWriter.write("Entities To Create Client Accounts Manually\n\n");

            Iterator<Map.Entry<String, EntityClass>> iteratorManualUpdate = EntitiesProcessing.getEntitiesToAddClientAccountsManually().entrySet().iterator();
            while (iteratorManualUpdate.hasNext()) {
                EntityClass entityClass = iteratorManualUpdate.next().getValue();
                myWriter.write(entityClass.getNif() + " : " + entityClass.getName()+"\n");
            }

            writeWarningSections(myWriter);
            myWriter.close();  // must close manually
            System.out.println("Successfully wrote SQL report file.");
        } catch (IOException e) {
            System.out.println("An error occurred.");
            e.printStackTrace();
        }
    }



    /**
     * Sections shared by both reports: SAF-T customers that were skipped (T3) and
     * groups under 21111 that are not named "Clientes X" (T5).
     */
    private static void writeWarningSections(FileWriter myWriter) throws IOException {
        myWriter.write("\n------------------------------------\n\n");
        myWriter.write("SAF-T Customers Skipped (missing CustomerTaxID or CompanyName)\n\n");
        for (String line : EntitiesProcessing.getCustomersSkipped()) {
            myWriter.write(line + "\n");
        }

        myWriter.write("\n------------------------------------\n\n");
        myWriter.write("Account Groups Under 21111 Not Named 'Clientes X' (not used)\n\n");
        for (Account group : AccountsProcessing.getInvalidClientGroups().values()) {
            myWriter.write(group.getNumber() + " : " + group.getName() + "\n");
        }
    }

    private static void printExistingEntities() {
        System.out.println("Existing Entities");
        Iterator<Map.Entry<String, EntityClass>> iterator = EntitiesProcessing.getEntitiesExisting().entrySet().iterator();
        while (iterator.hasNext()) {
            EntityClass entityClass = iterator.next().getValue();
            System.out.println(entityClass.getNif() + " : " + entityClass.getName());
        }
        System.out.println("--------------");
    }

    private static void printSaftEntities() {
        System.out.println("Saft Entities");
        Iterator<Map.Entry<String, EntityClass>> iterator = EntitiesProcessing.getEntitiesSaft().entrySet().iterator();
        while (iterator.hasNext()) {
            EntityClass entityClass = iterator.next().getValue();
            System.out.println(entityClass.getNif() + " : " + entityClass.getName());
        }
        System.out.println("--------------");
    }

    private static void printEntitiesToCreate() {
        System.out.println("Entities To Create Internal Market");
        Iterator<Map.Entry<String, EntityClass>> iterator = EntitiesProcessing.getEntitiesInternal().entrySet().iterator();
        while (iterator.hasNext()) {
            EntityClass entityClass = iterator.next().getValue();
            System.out.println(entityClass.getNif() + " : " + entityClass.getName());
        }
        System.out.println("--------------");
        System.out.println("Entities To Create External Market & Odd Letters");

        iterator = EntitiesProcessing.getEntitiesExternal().entrySet().iterator();
        while (iterator.hasNext()) {
            EntityClass entityClass = iterator.next().getValue();
            System.out.println(entityClass.getNif() + " : " + entityClass.getName());
        }
        System.out.println("--------------");
    }
    private static void printAccountsToCreate() {
        System.out.println("Accounts To Create Internal");
        Iterator<Map.Entry<String, EntityClass>> iterator = EntitiesProcessing.getEntitiesToCreateAccounts().entrySet().iterator();
        while (iterator.hasNext()) {
            EntityClass entityClass = iterator.next().getValue();
            System.out.println(entityClass.getNif() + " : " + entityClass.getClientAccount() + " : " + entityClass.getName());
        }
        System.out.println("--------------");
    }

}
