package EntitiesCreator.Classes;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AccountAndEntityTest {

    /** Builds 21 > 211 > 2111 > 21111 > {211111 Clientes A, 211112 Clientes B} with client accounts. */
    private static Account chart() {
        Account root = new Account("21", "Clientes");
        root.addSubAccount(new Account("211", "Clientes c/c"));
        root.addSubAccount(new Account("2111", "Clientes gerais"));
        root.addSubAccount(new Account("21111", "Mercado nacional"));
        root.addSubAccount(new Account("211111", "Clientes A"));
        root.addSubAccount(new Account("211111001", "Alpha"));
        root.addSubAccount(new Account("211111002", "Amber"));
        root.addSubAccount(new Account("211112", "Clientes B"));
        return root;
    }

    @Test
    void accountsAreNestedByPrefix() {
        Account national = chart().getAccountByNumber("21111");
        assertNotNull(national);
        assertEquals(2, national.getSubAccounts().size());
        assertEquals("Clientes A", national.getSubAccounts().get("211111").getName());
    }

    @Test
    void lastSubAccountIsTheHighestNumber() {
        Account national = chart().getAccountByNumber("21111");
        assertEquals("211111002", national.getSubAccounts().get("211111").getLastSubAccount().getNumber());
        assertNull(national.getSubAccounts().get("211112").getLastSubAccount());
    }

    @Test
    void nullOrBlankClientAccountIsNoClientAccount() {
        assertFalse(new EntityClass("123456789", "Example").hasClientAccount());
        assertFalse(new EntityClass("123456789", "Example").setClientAccount("").hasClientAccount());
        assertFalse(new EntityClass("123456789", "Example").setClientAccount("  ").hasClientAccount());
        assertTrue(new EntityClass("123456789", "Example").setClientAccount("211111001").hasClientAccount());
    }

    @Test
    void collectiveEntitiesStartWith5To9() {
        assertTrue(new EntityClass("500000000", "Company").isColective());
        assertFalse(new EntityClass("123456789", "Person").isColective());
    }

    @Test
    void namesAreCutTo50Characters() {
        EntityClass entity = new EntityClass("123456789", "x".repeat(60));
        assertEquals(50, entity.trimName().length());
    }
}
