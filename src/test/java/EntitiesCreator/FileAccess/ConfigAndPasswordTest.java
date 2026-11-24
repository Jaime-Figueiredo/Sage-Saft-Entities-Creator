package EntitiesCreator.FileAccess;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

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
