package EntitiesCreator.DataBaseAccess;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Checks, before anything is processed, that the database is a Sage for Accountants company database
 * the tool can write to: the Terce and Conta columns it uses match the expected schema (O3, from the
 * sage-schema.sql export packaged in the jar) and the national market clients account 21111 exists.
 */
public class DatabaseCheck {

    /** Classpath location of the SSMS export of {@code Terce} and {@code Conta}. */
    public static final String SCHEMA_RESOURCE = "/sage-schema.sql";

    /** The columns the tool reads or writes; only these are compared, the rest of the export is ignored. */
    static final Map<String, List<String>> USED_COLUMNS = new LinkedHashMap<>();
    static {
        USED_COLUMNS.put("Terce", List.of("CIFis", "Nome", "CConC", "CPais", "TTer", "TemIVA", "DBTS"));
        USED_COLUMNS.put("Conta", List.of("Cntb", "CConta", "Grau", "NDigLastGrau", "CContaMae", "SAFTCTax",
                "Descr", "EdeMov", "EStandard", "DBTS"));
    }

    private static final Set<String> LENGTH_TYPES = Set.of("char", "nchar", "varchar", "nvarchar", "binary", "varbinary");
    private static final Pattern USE_LINE = Pattern.compile("^\\s*USE\\s", Pattern.CASE_INSENSITIVE);
    private static final Pattern CREATE_TABLE = Pattern.compile(
            "^\\s*CREATE\\s+TABLE\\s+(?:\\[?\\w+\\]?\\.)?\\[?(\\w+)\\]?", Pattern.CASE_INSENSITIVE);
    private static final Pattern COLUMN = Pattern.compile(
            "^\\s*\\[(\\w+)\\]\\s+\\[?(\\w+)\\]?\\s*(?:\\(([^)]*)\\))?.*?\\b(NOT\\s+)?NULL\\b", Pattern.CASE_INSENSITIVE);

    private static final String queryColumns = "SELECT TABLE_NAME, COLUMN_NAME, DATA_TYPE, CHARACTER_MAXIMUM_LENGTH, "
            + "NUMERIC_PRECISION, NUMERIC_SCALE, IS_NULLABLE FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_NAME IN ('Terce','Conta')";

    private static final String queryAccount21111 = "SELECT COUNT(*) FROM Conta WHERE CConta = '21111'";

    /** One expected column; a null field is not checked. */
    record ExpectedColumn(String table, String column, String dataType, String maxLength,
                          String precision, String scale, String nullable) {
        String key() {
            return key(table, column);
        }
        static String key(String table, String column) {
            return table.toLowerCase(Locale.ROOT) + "." + column.toLowerCase(Locale.ROOT);
        }
    }

    /** One actual column, as read from INFORMATION_SCHEMA.COLUMNS. */
    record ActualColumn(String dataType, String maxLength, String precision, String scale, String nullable) {
    }

    /**
     * Runs all checks and returns the problems found; an empty list means the database can be used.
     * Only reads: {@code INFORMATION_SCHEMA.COLUMNS} and one {@code COUNT(*)} on {@code Conta}.
     *
     * @return one operator-readable line per problem, e.g. {@code "Terce.Nome: length is 40, expected 60"}
     * @throws SQLException when the database can't be queried
     * @throws IOException  when {@code sage-schema.sql} is missing from the jar or invalid
     */
    public static List<String> check() throws SQLException, IOException {
        List<ExpectedColumn> expected = loadExpectedSchema();
        Map<String, ActualColumn> actual = new HashMap<>();
        boolean has21111;

        Connection connection = SqlController.GetConnection();
        try (PreparedStatement pst = connection.prepareStatement(queryColumns);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                actual.put(ExpectedColumn.key(rs.getString("TABLE_NAME"), rs.getString("COLUMN_NAME")),
                        new ActualColumn(rs.getString("DATA_TYPE"), rs.getString("CHARACTER_MAXIMUM_LENGTH"),
                                rs.getString("NUMERIC_PRECISION"), rs.getString("NUMERIC_SCALE"), rs.getString("IS_NULLABLE")));
            }
            try (PreparedStatement pst2 = connection.prepareStatement(queryAccount21111);
                 ResultSet rs2 = pst2.executeQuery()) {
                has21111 = rs2.next() && rs2.getInt(1) > 0;
            }
        } finally {
            SqlController.CloseConnection(connection);
        }

        List<String> problems = compare(expected, actual);
        if (actual.isEmpty()) {
            problems.clear();
            problems.add("Tables Terce and Conta not found: this is not a Sage for Accountants company database.");
        } else if (!has21111) {
            problems.add("Account 21111 (national market clients) not found in Conta.");
        }
        return problems;
    }

    /** Compares the expected columns with the actual ones and describes each difference. */
    static List<String> compare(List<ExpectedColumn> expected, Map<String, ActualColumn> actual) {
        List<String> problems = new ArrayList<>();
        for (ExpectedColumn e : expected) {
            ActualColumn a = actual.get(e.key());
            String name = e.table() + "." + e.column();
            if (a == null) {
                problems.add(name + ": column not found");
                continue;
            }
            differs(problems, name, "type", e.dataType(), a.dataType());
            differs(problems, name, "length", e.maxLength(), a.maxLength());
            differs(problems, name, "precision", e.precision(), a.precision());
            differs(problems, name, "scale", e.scale(), a.scale());
            differs(problems, name, "nullable", e.nullable(), a.nullable());
        }
        return problems;
    }

    private static void differs(List<String> problems, String name, String what, String expected, String actual) {
        if (expected != null && !expected.equalsIgnoreCase(actual == null ? "" : actual.strip())) {
            problems.add(name + ": " + what + " is " + actual + ", expected " + expected);
        }
    }

    /** Reads the expected schema from the sage-schema.sql file packaged in the jar. */
    static List<ExpectedColumn> loadExpectedSchema() throws IOException {
        try (InputStream in = DatabaseCheck.class.getResourceAsStream(SCHEMA_RESOURCE)) {
            if (in == null) {
                throw new IOException("Schema file " + SCHEMA_RESOURCE + " not found in the jar.");
            }
            return usedColumns(parseSchema(new BufferedReader(new StringReader(decode(in.readAllBytes())))));
        }
    }

    /**
     * Decodes the export: SSMS saves scripts as UTF-16 with a byte order mark; UTF-8 (with or without a BOM)
     * is accepted too.
     */
    static String decode(byte[] bytes) {
        if (bytes.length >= 2 && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xFE) {
            return new String(bytes, 2, bytes.length - 2, StandardCharsets.UTF_16LE);
        }
        if (bytes.length >= 2 && (bytes[0] & 0xFF) == 0xFE && (bytes[1] & 0xFF) == 0xFF) {
            return new String(bytes, 2, bytes.length - 2, StandardCharsets.UTF_16BE);
        }
        if (bytes.length >= 3 && (bytes[0] & 0xFF) == 0xEF && (bytes[1] & 0xFF) == 0xBB && (bytes[2] & 0xFF) == 0xBF) {
            return new String(bytes, 3, bytes.length - 3, StandardCharsets.UTF_8);
        }
        return new String(bytes, StandardCharsets.UTF_8);
    }

    /** Keeps the columns the tool reads or writes, in USED_COLUMNS order; fails when the export lacks one. */
    static List<ExpectedColumn> usedColumns(Map<String, ExpectedColumn> all) throws IOException {
        List<ExpectedColumn> used = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        USED_COLUMNS.forEach((table, columns) -> {
            for (String column : columns) {
                ExpectedColumn c = all.get(ExpectedColumn.key(table, column));
                if (c == null) {
                    missing.add(table + "." + column);
                } else {
                    used.add(c);
                }
            }
        });
        if (!missing.isEmpty()) {
            throw new IOException("Schema file " + SCHEMA_RESOURCE + " has no column " + String.join(", ", missing) + ".");
        }
        return used;
    }

    /**
     * Parses a "Script Table as CREATE" export: the column lines inside each CREATE TABLE [dbo].[...] block,
     * e.g. "[Descr] [nvarchar](50) NOT NULL,". Everything else (SET, GO, constraints, defaults) is ignored.
     * A USE line is refused: it names a client database, which must not be packaged in the jar.
     */
    static Map<String, ExpectedColumn> parseSchema(BufferedReader reader) throws IOException {
        Map<String, ExpectedColumn> columns = new LinkedHashMap<>();
        String table = null;
        String line;
        int lineNumber = 0;
        while ((line = reader.readLine()) != null) {
            lineNumber++;
            if (USE_LINE.matcher(line).find()) {
                throw new IOException("Schema file line " + lineNumber + " is a USE statement: remove it, it names a client database.");
            }
            Matcher m = CREATE_TABLE.matcher(line);
            if (m.find()) {
                table = m.group(1);
                continue;
            }
            if (table == null) {
                continue;
            }
            m = COLUMN.matcher(line);
            if (m.find()) {
                ExpectedColumn c = toColumn(table, m.group(1), m.group(2), m.group(3), m.group(4) == null);
                columns.put(c.key(), c);
            } else if (!line.strip().startsWith("[")) {
                table = null;   // CONSTRAINT, ")" or anything else ends the column list
            }
        }
        return columns;
    }

    private static ExpectedColumn toColumn(String table, String column, String type, String args, boolean nullable) {
        String dataType = type.toLowerCase(Locale.ROOT);
        String maxLength = null, precision = null, scale = null;
        if (args != null) {
            String[] parts = args.split(",");
            if (dataType.equals("decimal") || dataType.equals("numeric")) {
                precision = parts[0].strip();
                scale = parts.length > 1 ? parts[1].strip() : "0";
            } else if (LENGTH_TYPES.contains(dataType)) {
                maxLength = parts[0].strip().equalsIgnoreCase("max") ? "-1" : parts[0].strip();
            }
        }
        return new ExpectedColumn(table, column, dataType, maxLength, precision, scale, nullable ? "YES" : "NO");
    }
}
