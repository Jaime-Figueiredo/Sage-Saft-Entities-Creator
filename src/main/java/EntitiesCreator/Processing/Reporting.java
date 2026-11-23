package EntitiesCreator.Processing;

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

    public static void printFullOutput(){
        printExistingEntities();
        printSaftEntities();
        printEntitiesToCreate();
        printAccountsToCreate();
    }
    public static void printShortOutput(){
        printEntitiesToCreate();
        printAccountsToCreate();
    }

    public static void writeReport(File outputFile){
        if (config.isInsertViaSQL()){
            writeSQLReportFile(outputFile);
        }else{
            writeReportFile(outputFile);
        }
    }
    private static void writeReportFile(File outFile) {
        try {
            FileWriter myWriter = new FileWriter(outFile);
            myWriter.write("Entities To Insert Report\n\n");

            myWriter.write("Entities To Create Internal Market\n\n");

            Iterator<Map.Entry<String, EntityClass>> iterator = EntitiesProcessing.getEntitiesInternal().entrySet().iterator();
            while (iterator.hasNext()) {
            EntityClass entityClass = iterator.next().getValue();
                myWriter.write(entityClass.getNif() + " : " + entityClass.getName()+"\n");
            }

            myWriter.write("\nTotal: "+ EntitiesProcessing.getEntitiesInternal().size() + "\n");
            myWriter.write("\n------------------------------------\n\n");
            myWriter.write("Entities To Create External Market & Odd Letters\n\n");

            iterator = EntitiesProcessing.getEntitiesExternal().entrySet().iterator();
            while (iterator.hasNext()) {
                EntityClass entityClass = iterator.next().getValue();
                myWriter.write(entityClass.getNif() + " : " + entityClass.getName()+"\n");
            }
            myWriter.write("\nTotal: "+ EntitiesProcessing.getEntitiesExternal().size());
            myWriter.close();  // must close manually
            System.out.println("Successfully wrote report file.");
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
            myWriter.close();  // must close manually
            System.out.println("Successfully wrote SQL report file.");
        } catch (IOException e) {
            System.out.println("An error occurred.");
            e.printStackTrace();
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
