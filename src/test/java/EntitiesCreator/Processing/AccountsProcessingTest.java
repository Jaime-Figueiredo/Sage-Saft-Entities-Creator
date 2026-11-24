package EntitiesCreator.Processing;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AccountsProcessingTest {

    @Test
    void groupLetterFromClientesX() {
        assertEquals("a", AccountsProcessing.groupLetter("Clientes A"));
        assertEquals("b", AccountsProcessing.groupLetter("  clientes   b  "));
        assertEquals("ç", AccountsProcessing.groupLetter("Clientes Ç"));
    }

    @Test
    void groupLetterNullForOtherNames() {
        assertNull(AccountsProcessing.groupLetter("Clientes Diversos"));
        assertNull(AccountsProcessing.groupLetter("Clientes"));
        assertNull(AccountsProcessing.groupLetter("Clientes 1"));
        assertNull(AccountsProcessing.groupLetter("Fornecedores A"));
        assertNull(AccountsProcessing.groupLetter(null));
    }

    @Test
    void clientLetterIsLowerCaseFirstCharacter() {
        assertEquals("e", AccountsProcessing.clientLetter("Example Lda"));
        assertEquals("e", AccountsProcessing.clientLetter("  example"));
        assertEquals("1", AccountsProcessing.clientLetter("1st Company"));
        assertNull(AccountsProcessing.clientLetter(""));
        assertNull(AccountsProcessing.clientLetter("   "));
        assertNull(AccountsProcessing.clientLetter(null));
    }

    @Test
    void nextAccountNumbersUpwards() {
        assertEquals("211111001", AccountsProcessing.nextAccount("211111000"));
        assertEquals("211111010", AccountsProcessing.nextAccount("211111009"));
        assertEquals("211111999", AccountsProcessing.nextAccount("211111998"));
    }

    @Test
    void nextAccountNullWhenGroupFullOrMissing() {
        assertNull(AccountsProcessing.nextAccount("211111999"));
        assertNull(AccountsProcessing.nextAccount(null));
    }
}
