package EntitiesCreator.FileAccess;

import com.sun.jna.platform.win32.Crypt32Util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Database password protection (S1). The password in config.xml is stored encrypted with Windows DPAPI
 * for the current Windows user, as "dpapi:" + Base64. Only the same Windows user on the same PC can decrypt it.
 */
public class PasswordProtection {

    /** Marks an encrypted value in config.xml; a value without it is refused as plain text. */
    public static final String PREFIX = "dpapi:";

    private static final Pattern PASSWORD_ELEMENT = Pattern.compile("<password\\s*/>|<password>[^<]*</password>");

    /**
     * Encrypts the password for the current Windows user.
     *
     * @param password the plain password; the caller clears the array afterwards
     * @return the value to store in config.xml: {@value #PREFIX} + Base64
     */
    public static String encrypt(char[] password) {
        byte[] plain = new String(password).getBytes(StandardCharsets.UTF_8);
        return PREFIX + Base64.getEncoder().encodeToString(Crypt32Util.cryptProtectData(plain));
    }

    /**
     * Decrypts a value written by {@link #encrypt}.
     *
     * @param stored the value from config.xml
     * @return the plain password
     * @throws IllegalArgumentException with a message for the operator when the value can't be decrypted
     */
    public static String decrypt(String stored) {
        if (!isEncrypted(stored)) {
            throw new IllegalArgumentException("The <password> in config.xml is not encrypted. Clear it (leave <password></password> empty) "
                    + "and run the tool: it will ask for the password and save it encrypted.");
        }
        try {
            byte[] encrypted = Base64.getDecoder().decode(stored.substring(PREFIX.length()).strip());
            return new String(Crypt32Util.cryptUnprotectData(encrypted), StandardCharsets.UTF_8);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("The <password> in config.xml can't be decrypted. It only works for the Windows user "
                    + "and PC that saved it. Clear it (leave <password></password> empty) and run the tool to set it again.");
        }
    }

    /**
     * @param stored the value from config.xml
     * @return whether it starts with {@value #PREFIX}
     */
    public static boolean isEncrypted(String stored) {
        return stored != null && stored.startsWith(PREFIX);
    }

    /**
     * Writes the encrypted value into the &lt;password&gt; element of config.xml, leaving the rest of the file as it is.
     *
     * @param configFile     the config.xml file
     * @param encryptedValue the value returned by {@link #encrypt}
     * @throws IOException when the file can't be read or written, or has no &lt;password&gt; element
     */
    public static void saveToConfig(Path configFile, String encryptedValue) throws IOException {
        String xml = Files.readString(configFile, StandardCharsets.UTF_8);
        String updated = replacePassword(xml, encryptedValue);
        if (updated == null) {
            throw new IOException("No <password> element found in " + configFile);
        }
        Files.writeString(configFile, updated, StandardCharsets.UTF_8);
    }

    /** The XML with the first &lt;password&gt; element set to the value, or null when there is none. */
    static String replacePassword(String xml, String value) {
        Matcher matcher = PASSWORD_ELEMENT.matcher(xml);
        if (!matcher.find()) {
            return null;
        }
        return xml.substring(0, matcher.start()) + "<password>" + value + "</password>" + xml.substring(matcher.end());
    }
}
