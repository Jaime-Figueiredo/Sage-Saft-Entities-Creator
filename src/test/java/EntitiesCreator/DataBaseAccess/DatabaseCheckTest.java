package EntitiesCreator.DataBaseAccess;

import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class DatabaseCheckTest {

    private static final String EXPORT = """
            SET ANSI_NULLS ON
            GO
            /****** Object:  Table [dbo].[Terce]    Script Date: 01/01/2026 00:00:00 ******/
            CREATE TABLE [dbo].[Terce](
            \t[CIFis] [nvarchar](15) NOT NULL,
            \t[Nome] [nvarchar](60) NOT NULL,
            \t[Saldo] [decimal](18, 2) NULL,
            \t[Notas] [nvarchar](max) NULL,
            \t[TemIVA] [bit] NOT NULL,
            \t[DBTS] [datetime] NULL,
             CONSTRAINT [IxTerce] PRIMARY KEY CLUSTERED
            (
            \t[CIFis] ASC
            )WITH (PAD_INDEX = OFF) ON [PRIMARY]
            ) ON [PRIMARY]
            GO
            ALTER TABLE [dbo].[Terce] ADD  CONSTRAINT [DF_Terce_Nome]  DEFAULT ('') FOR [Nome]
            GO
            """;

    private static Map<String, DatabaseCheck.ExpectedColumn> parse(String text) throws IOException {
        return DatabaseCheck.parseSchema(new BufferedReader(new StringReader(text)));
    }

    private static DatabaseCheck.ExpectedColumn col(String table, String column, String type, String length, String nullable) {
        return new DatabaseCheck.ExpectedColumn(table, column, type, length, null, null, nullable);
    }

    @Test
    void packagedSchemaFileHasEveryColumnTheToolUses() throws IOException {
        List<DatabaseCheck.ExpectedColumn> columns = DatabaseCheck.loadExpectedSchema();
        int used = DatabaseCheck.USED_COLUMNS.values().stream().mapToInt(List::size).sum();
        assertEquals(used, columns.size());
        assertTrue(columns.contains(col("Terce", "CConC", "nvarchar", "19", "NO")));
        assertTrue(columns.contains(col("Conta", "Descr", "nvarchar", "50", "NO")));
    }

    @Test
    void columnLinesAreParsedAndTheRestIgnored() throws IOException {
        Map<String, DatabaseCheck.ExpectedColumn> columns = parse(EXPORT);
        assertEquals(6, columns.size());
        assertEquals(col("Terce", "Nome", "nvarchar", "60", "NO"), columns.get("terce.nome"));
        assertEquals(col("Terce", "Notas", "nvarchar", "-1", "YES"), columns.get("terce.notas"));
        assertEquals(col("Terce", "TemIVA", "bit", null, "NO"), columns.get("terce.temiva"));
        assertEquals(col("Terce", "DBTS", "datetime", null, "YES"), columns.get("terce.dbts"));
        assertEquals(new DatabaseCheck.ExpectedColumn("Terce", "Saldo", "decimal", null, "18", "2", "YES"),
                columns.get("terce.saldo"));
    }

    @Test
    void useLineIsRefused() {
        assertThrows(IOException.class, () -> parse("USE [LEL2026ACtb]\nGO\n" + EXPORT));
    }

    @Test
    void exportWithoutAUsedColumnIsRefused() {
        assertThrows(IOException.class, () -> DatabaseCheck.usedColumns(parse(EXPORT)));
    }

    @Test
    void utf16AndUtf8ExportsAreDecoded() {
        String text = "CREATE TABLE [dbo].[Terce](";
        byte[] utf16 = ("﻿" + text).getBytes(StandardCharsets.UTF_16LE);
        byte[] utf8Bom = ("﻿" + text).getBytes(StandardCharsets.UTF_8);
        assertEquals(text, DatabaseCheck.decode(utf16));
        assertEquals(text, DatabaseCheck.decode(utf8Bom));
        assertEquals(text, DatabaseCheck.decode(text.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void matchingSchemaHasNoProblems() {
        var expected = List.of(col("Terce", "Nome", "nvarchar", "50", "NO"), col("Terce", "CConC", null, null, null));
        var actual = Map.of(
                "terce.nome", new DatabaseCheck.ActualColumn("nvarchar", "50", null, null, "NO"),
                "terce.cconc", new DatabaseCheck.ActualColumn("nvarchar", "20", null, null, "YES"));
        assertTrue(DatabaseCheck.compare(expected, actual).isEmpty());
    }

    @Test
    void differencesAndMissingColumnsAreReported() {
        var expected = List.of(col("Terce", "Nome", "nvarchar", "50", "NO"), col("Terce", "CConC", null, null, null));
        var actual = Map.of("terce.nome", new DatabaseCheck.ActualColumn("nvarchar", "40", null, null, "YES"));
        List<String> problems = DatabaseCheck.compare(expected, actual);
        assertEquals(3, problems.size());
        assertTrue(problems.contains("Terce.Nome: length is 40, expected 50"));
        assertTrue(problems.contains("Terce.Nome: nullable is YES, expected NO"));
        assertTrue(problems.contains("Terce.CConC: column not found"));
    }
}
