package EntitiesCreator.Processing;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class ReportingTest {

    @TempDir
    File dir;

    @Test
    void defaultNameWhenConfigIsEmpty() {
        assertEquals("Entities_Report.txt", Reporting.reportFile(dir, null, false).getName());
        assertEquals("Entities_Report.txt", Reporting.reportFile(dir, "  ", false).getName());
    }

    @Test
    void configuredName() {
        assertEquals("LEL_2026.txt", Reporting.reportFile(dir, "LEL_2026.txt", false).getName());
    }

    @Test
    void dryRunGetsItsOwnName() {
        assertEquals("Entities_Report_DryRun.txt", Reporting.reportFile(dir, null, true).getName());
        assertEquals("LEL_2026_DryRun.txt", Reporting.reportFile(dir, "LEL_2026.txt", true).getName());
        assertEquals("Report_DryRun", Reporting.reportFile(dir, "Report", true).getName());
    }

    @Test
    void existingFilesGetWindowsStyleSuffix() throws IOException {
        assertTrue(new File(dir, "Report.txt").createNewFile());
        assertEquals("Report (1).txt", Reporting.reportFile(dir, "Report.txt", false).getName());
        assertTrue(new File(dir, "Report (1).txt").createNewFile());
        assertEquals("Report (2).txt", Reporting.reportFile(dir, "Report.txt", false).getName());
        // a real-run report never makes the dry-run name change, and the other way round
        assertEquals("Report_DryRun.txt", Reporting.reportFile(dir, "Report.txt", true).getName());
    }

    @Test
    void baseNameStripsOnlyTheLastExtension() {
        assertEquals("Report", Reporting.baseName("Report.txt"));
        assertEquals("Report.v2", Reporting.baseName("Report.v2.txt"));
        assertEquals("Report", Reporting.baseName("Report"));
        assertEquals(".hidden", Reporting.baseName(".hidden"));
    }
}
