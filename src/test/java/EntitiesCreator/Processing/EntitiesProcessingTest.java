package EntitiesCreator.Processing;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class EntitiesProcessingTest {

    @Test
    void validNifsPass() {
        assertTrue(EntitiesProcessing.validateNIF("123456789"));
        assertTrue(EntitiesProcessing.validateNIF("500000000")); // remainder 1 -> check digit 0
    }

    @Test
    void wrongCheckDigitFails() {
        assertFalse(EntitiesProcessing.validateNIF("123456780"));
    }

    @Test
    void wrongLengthOrNonDigitsFail() {
        assertFalse(EntitiesProcessing.validateNIF("12345678"));
        assertFalse(EntitiesProcessing.validateNIF("1234567890"));
        assertFalse(EntitiesProcessing.validateNIF("12345678A"));
        assertFalse(EntitiesProcessing.validateNIF("ES123456789"));
    }

    private static Element customer(String xml) throws Exception {
        Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
        return doc.getDocumentElement();
    }

    @Test
    void childTextReadsByTagNameWhateverTheOrderAndFormatting() throws Exception {
        Element c = customer("<Customer><CompanyName> Example Lda </CompanyName>"
                + "<BillingAddress><City>Lisboa</City></BillingAddress><CustomerTaxID>123456789</CustomerTaxID></Customer>");
        assertEquals("123456789", EntitiesProcessing.childText(c, "CustomerTaxID"));
        assertEquals("Example Lda", EntitiesProcessing.childText(c, "CompanyName"));
    }

    @Test
    void childTextIsNullWhenMissingOrEmpty() throws Exception {
        Element c = customer("<Customer><CustomerTaxID></CustomerTaxID></Customer>");
        assertNull(EntitiesProcessing.childText(c, "CustomerTaxID"));
        assertNull(EntitiesProcessing.childText(c, "CompanyName"));
    }

    @Test
    void childTextOnlyReadsDirectChildren() throws Exception {
        Element c = customer("<Customer><ShipToAddress><CompanyName>Nested</CompanyName></ShipToAddress></Customer>");
        assertNull(EntitiesProcessing.childText(c, "CompanyName"));
    }
}
