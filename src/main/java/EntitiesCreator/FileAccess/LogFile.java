package EntitiesCreator.FileAccess;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/**
 * The run log (O6): a text file next to the report, with the same name and a ".log" extension.
 * Everything the tool logs under the EntitiesCreator package, stack traces included, goes there.
 */
public class LogFile {

    private static final Logger appLogger = Logger.getLogger("EntitiesCreator");
    private static FileHandler handler = null;

    /**
     * Starts writing the log to the given file. If the file can't be opened, the run goes on
     * with console logging only.
     *
     * @param logFile the log file; an existing file is overwritten
     */
    public static void start(File logFile) {
        System.setProperty("java.util.logging.SimpleFormatter.format", "%1$tF %1$tT %4$s %3$s: %5$s%6$s%n");
        try {
            handler = new FileHandler(logFile.getPath(), false);
            handler.setEncoding(StandardCharsets.UTF_8.name());
            handler.setFormatter(new SimpleFormatter());
            handler.setLevel(Level.ALL);
            appLogger.addHandler(handler);
            appLogger.setLevel(Level.ALL);
            appLogger.info("Log started");
            System.out.println("Log file: " + logFile.getPath());
        } catch (IOException | SecurityException e) {
            System.out.println("Can't open log file " + logFile.getPath() + ": " + e.getMessage());
        }
    }

    /** Flushes and closes the log file. */
    public static void stop() {
        if (handler != null) {
            appLogger.info("Log finished");
            appLogger.removeHandler(handler);
            handler.close();
            handler = null;
        }
    }
}
