package EntitiesCreator.FileAccess;

import EntitiesCreator.Classes.OpResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ConfigAndPasswordTest {

    @Test
    void dbNameIsClientCodeYearAndACtb() {
        assertEquals("LEL2026ACtb", Config.buildDbName("LEL", "2026"));
    }

    @Test
    void clientCodeAndYearAreValidated() {
        assertDoesNotThrow(() -> Config.validateClientAndYear("LEL", "2026"));
        assertThrows(IllegalArgumentException.class, () -> Config.validateClientAndYear(null, "2026"));
        assertThrows(IllegalArgumentException.class, () -> Config.validateClientAndYear("LEL 2", "2026"));
        assertThrows(IllegalArgumentException.class, () -> Config.validateClientAndYear("LEL", "26"));
        assertThrows(IllegalArgumentException.class, () -> Config.validateClientAndYear("LEL", null));
    }

    @Test
    void passwordElementIsReplacedAndTheRestKept() {
        String xml = "<database>\n  <username>u</username>\n  <password></password>\n</database>";
        assertEquals("<database>\n  <username>u</username>\n  <password>dpapi:AbC=</password>\n</database>",
                PasswordProtection.replacePassword(xml, "dpapi:AbC="));
        assertEquals("<a><password>v</password></a>", PasswordProtection.replacePassword("<a><password/></a>", "v"));
        assertNull(PasswordProtection.replacePassword("<a></a>", "v"));
    }

    @Test
    @EnabledOnOs(OS.WINDOWS)
    void exampleConfigIsWrittenFromTheJarAndReadsBack(@TempDir Path dir) throws IOException {
        assertEquals(OpResult.Type.CONFIG_CREATED, Config.readConfig(dir.toString()).getType());
        assertTrue(Files.readString(dir.resolve("config.xml")).contains("<clientCode>LEL</clientCode>"));

        OpResult<Config> read = Config.readConfig(dir.toString());
        assertEquals(OpResult.Type.SUCCESS, read.getType());
        Config config = read.getValue();
        assertEquals("LEL2026ACtb", config.getDbName());
        assertEquals("Entities_Report.txt", config.getOutputReportFileName());
        assertTrue(config.isPasswordMissing());
    }

    @Test
    void toStringListsEverySettingAndMasksThePassword() {
        Config config = Config.getInstance();
        String savedPassword = config.getDbPassword();
        try {
            config.setDbPassword("Test-Pa55word!");
            String text = config.toString();
            assertFalse(text.contains("Test-Pa55word!"));
            assertTrue(text.contains("dbPassword='********'"));
            assertTrue(text.contains("dbName='"));
            for (Field field : Config.class.getDeclaredFields()) {
                if (!Modifier.isStatic(field.getModifiers())) {
                    assertTrue(text.contains(field.getName() + "="), field.getName());
                }
            }
        } finally {
            config.setDbPassword(savedPassword);
        }
    }

    @Test
    void plainPasswordIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> PasswordProtection.decrypt("secret"));
    }

    @Test
    @EnabledOnOs(OS.WINDOWS)
    void dpapiRoundTrip() {
        String stored = PasswordProtection.encrypt("Test-Pa55word!".toCharArray());
        assertTrue(stored.startsWith(PasswordProtection.PREFIX));
        assertEquals("Test-Pa55word!", PasswordProtection.decrypt(stored));
    }

    @Test
    @EnabledOnOs(OS.WINDOWS)
    void corruptedValueIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> PasswordProtection.decrypt("dpapi:AAAA"));
    }
}
