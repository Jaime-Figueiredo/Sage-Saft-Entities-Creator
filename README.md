# EntitiesCreator

> Português: [README-pt.md](README-pt.md) · Step-by-step procedure for users: [RUNBOOK.md](RUNBOOK.md)

EntitiesCreator prepares a **Sage for Accountants** company database for a SAF-T import. It reads the customers in a SAF-T (PT) file, finds those that are not yet set up as clients in the accounting database, and creates them, each with its own client account in the right place in the chart of accounts. Once that's done, the SAF-T file can be imported and every invoice is posted to the correct client account.

---

## 1. The problem

When a SAF-T file is imported into Sage for Accountants, every invoice must be posted to its customer's client account. **If the customer doesn't exist in the database yet, the software posts the invoice to the generic client account.** Someone then has to open each of those invoices and fix it by hand.

This only affects customers that are new to the company's database, but:

- the manual correction is slow and repetitive, and it has to be done invoice by invoice;
- client accounts have to follow the chart-of-accounts structure (one group per initial letter under `21111`, numbered sequentially), so working out the next free account number by hand is easy to get wrong;
- a customer may already exist as a **supplier**. In that case the entity must not be duplicated: it only needs a client account.

Sage for Accountants keeps **one database per client, per application, per year**, and the client code (for example `LEL`) identifies the database. The tool isn't used for every client: the accountant decides when a client's SAF-T import is worth preparing this way, and then runs it against that client's database for the relevant year.

## 2. The proposed solution

Create the missing clients **before** importing the SAF-T file. EntitiesCreator automates that step:

1. **Read the SAF-T file** and collect every `Customer` (VAT number/NIF and name).
2. **Load the existing entities** (table `Terce`) and the **client accounts** (`21…` in table `Conta`), either directly from the database or from exported CSV files.
3. **Classify each SAF-T customer:**

   | Situation | Valid PT NIF | Action |
   |---|---|---|
   | Entity doesn't exist | Yes | Create the **entity** and then its **client account** |
   | Entity exists (e.g. as a supplier) with no client account | Yes | Create only the **client account** and link it to the entity |
   | Entity exists and already has a client account | — | Nothing to do |
   | Invalid PT NIF (includes **foreign clients**) | No | Not created; listed in the report for **manual** creation |
   | Name starts with a letter that has no account group, or the letter group is full (`…999`) | Yes | Not created; listed in the report for **manual** creation |

4. **Assign the account number.** The first letter of the client's name picks the letter group under `21111` (e.g. the group named `Clientes A`). The new account is the group's last account + 1, or `<group>001` if the group is empty.
5. **Write the result**, either directly to the database (`insertViaSQL=true`) or to a script/import file.
6. **Produce a final report** listing what was created, what failed, and what has to be done by hand.

The user then imports the SAF-T file into Sage for Accountants as usual.

### Overall process

```mermaid
flowchart LR
    S[SAF-T file] --> R[Read customers]
    DB[(Sage DB<br/>Terce + Conta)] --> L[Load entities<br/>and 21 accounts]
    R --> C[Classify each customer]
    L --> C
    C --> N[Assign account numbers]
    N --> W[Write entities and<br/>accounts to the DB]
    W --> REP[Report]
    REP --> MAN[Accountant creates<br/>manual clients in Sage]
    MAN --> IMP[Accountant imports<br/>SAF-T in Sage]
```

### Decision for each customer

```mermaid
flowchart TD
    A[SAF-T customer] --> B{Exists in Terce?}
    B -- No --> C{Valid PT NIF?}
    C -- No --> M[Report: create manually]
    C -- Yes --> D{Letter group found and below 999?}
    D -- No --> M
    D -- Yes --> E[Create entity + client account]
    B -- Yes --> F{Has client account?}
    F -- Yes --> Z[Nothing to do]
    F -- No --> G{Valid PT NIF?}
    G -- No --> M
    G -- Yes --> H{Letter group found?}
    H -- No --> M
    H -- Yes --> I[Create client account only]
```

### NIF validation

A NIF is accepted when it has exactly 9 digits and its check digit (mod 11) is correct. Anything else, including foreign VAT numbers, is treated as "invalid PT NIF". Entities whose NIF starts with `5`–`9` are created as collective (companies: `TTer='C'`, with VAT); the rest are created as individuals (`TTer='S'`).

**Consumidor Final.** The generic final-consumer NIF `999999990` passes the check digit. It already exists in the databases with its client account (`…040`), so the tool skips it. In a database where it doesn't exist yet, it would be created like any other client.

---

## 3. Requirements

- **Windows** (the configuration lives in `%APPDATA%`)
- **Java 23** or later (JRE to run, JDK + Maven to build)
- **SQL Server** access to the client's Sage for Accountants database (for SQL mode)
- The chart of accounts must follow this structure:
  - `21111` (national market clients) exists;
  - under it there is one group account per letter, whose description has the letter at position 10, e.g. `Clientes A`, `Clientes B`, …;
  - client accounts are the group number + 3 digits (`001`–`999`).

## 4. Build

```powershell
mvn clean package
```

This produces a self-contained jar (dependencies included): `target/EntitiesCreator-1.0-SNAPSHOT.jar`.

## 5. Configuration

The configuration file is `%APPDATA%\EntitiesCreator\config.xml`.

On the **first run**, if the file doesn't exist, the program creates a sample file and exits. Edit it, then run the program again.

```xml
<?xml version="1.1" encoding="UTF-8"?>
<root>
    <program>
        <getDataViaSQL>false</getDataViaSQL>
        <insertViaSQL>false</insertViaSQL>
        <correctEntitiesCapitalization>true</correctEntitiesCapitalization>
        <verboseOutput>false</verboseOutput>
        <loadFilesFromCfg>false</loadFilesFromCfg>
    </program>
    <files>
        <inputSaftFilePath>src/Files/saft.xml</inputSaftFilePath>
        <inputEntitiesFilePath>src/Files/ett.txt</inputEntitiesFilePath>
        <inputAccountPlanFilePath>src/Files/ap.txt</inputAccountPlanFilePath>
        <skipInputFilesFirstLine>false</skipInputFilesFirstLine>
        <outputReportFilePath>src/Files/</outputReportFilePath>
        <outputScriptFilePath>src/Files/</outputScriptFilePath>
        <outputReportFileName>Entities_report.txt</outputReportFileName>
        <outputScriptFileName>Entities_Script.txt</outputScriptFileName>
    </files>
    <database>
        <url>DataBaseURL</url>
        <name>DataBaseName</name>
        <username>DataBaseAccessUsername</username>
        <password>DataBaseAccessPassword</password>
    </database>
</root>
```

### `program`

| Setting | Meaning |
|---|---|
| `getDataViaSQL` | `true`: read entities and accounts from the database. `false`: read them from exported CSV files. |
| `insertViaSQL` | `true`: create entities/accounts directly in the database. `false`: write a script file instead. |
| `correctEntitiesCapitalization` | Convert names to Title Case (e.g. `JOÃO SILVA LDA` → `João Silva Lda`). It also renames the SAF-T "Consumidor Final" customer to `Consumidor Final - <NIF>`. |
| `verboseOutput` | Print the configuration and every entity read to the console. |
| `loadFilesFromCfg` | `true`: take input file paths from `<files>`. `false`: ask for each file with a file-picker dialog. |

### `files`

| Setting | Meaning |
|---|---|
| `inputSaftFilePath` | SAF-T (PT) XML file. |
| `inputEntitiesFilePath` | Entities export (CSV). NIF in column 15, name in column 16. Only used when `getDataViaSQL=false`. |
| `inputAccountPlanFilePath` | Chart-of-accounts export (CSV). Account number in column 18, description in column 19. Only used when `getDataViaSQL=false`. |
| `skipInputFilesFirstLine` | `true` if the CSV files have a header line. |
| `outputReportFilePath` | Folder for the report. If empty, the SAF-T file's folder is used. Created if missing. |
| `outputScriptFilePath` | Folder for the script file (only when `insertViaSQL=false`). If empty, the SAF-T file's folder is used. |
| `outputReportFileName` / `outputScriptFileName` | ⚠️ Currently **ignored**: the defaults `Entities_Report.txt` and `Entities_Script.txt` are always used (see risk T1). |

### `database`

| Setting | Meaning |
|---|---|
| `url` | SQL Server host (and instance/port), e.g. `SERVER\SQLEXPRESS` or `10.0.0.5:1433`. |
| `name` | Database name. **This picks the client and the year.** Check it before every run. |
| `username` / `password` | SQL Server login. |

The database is only contacted when `getDataViaSQL` or `insertViaSQL` is `true`. The connection is tested before any processing starts.

## 6. Usage

1. Export the SAF-T file for the client and period.
2. Set `database/name` to that client's database **for the matching year**.
3. Run:

   ```powershell
   java -jar target\EntitiesCreator-1.0-SNAPSHOT.jar
   ```

4. If `loadFilesFromCfg=false`, pick the SAF-T file (and, in file mode, the entities and account plan exports) in the dialogs.
5. Read the console summary and the report. Create the clients listed as "manual" by hand.
6. In file mode, import the script file into Sage for Accountants.
7. **Import the SAF-T file** into Sage for Accountants.

### Typical modes

| Mode | `getDataViaSQL` | `insertViaSQL` | Use |
|---|---|---|---|
| Full SQL | `true` | `true` | Normal use: read and write directly in the database. |
| Read-only preview | `true` | `false` | See what would be created without changing the database (writes a script file). |
| Offline | `false` | `false` | No database access; works from CSV exports. |

> ⚠️ **SQL mode is the intended way to use this tool.** The CSV/script modes (reading CSV exports, writing a script file) are secondary and may be incomplete: for example, they crash when a SAF-T customer already exists (T2) and skip account-only updates (T4). They are planned for removal.

## 7. Output

### Report (`Entities_Report.txt`)

**SQL mode.** The report has these sections, in this order (titles as they appear in the file):

| Section | Each line | Meaning | What to do |
|---|---|---|---|
| Entities Created | `NIF : account : name` | New entities created together with their client account | Spot-check one or two in Sage |
| Entities NOT Created | `NIF : account : name : error` | The insert failed and was rolled back (e.g. `SQL_ERROR`) | Create the client by hand; check the console for the error |
| Entities updated | `NIF : account : name` | Existing entities (e.g. suppliers) that got a client account | Spot-check one in Sage |
| Entities NOT Updated | `NIF : account : name : error` | The client account couldn't be added; rolled back | Create the account by hand; check the console |
| Entities To Create External Market & Odd Letters | `NIF : name` | New customers with an invalid PT NIF (incl. foreign), a name starting with a digit or accented letter, or a full letter group | Create the client and its account by hand |
| Entities To Create Client Accounts Manually | `NIF : name` | Existing entities with an invalid NIF or no matching letter group | Create the client account by hand |

**File mode** (may be incomplete, see the note above): new national-market entities and the "External Market & Odd Letters" list.

### Script file (`Entities_Script.txt`, file mode only)

One line per new entity, separated by `;`:

```text
"<NIF>";"<collective true/false>";"<client account>";"<name>"
```

### What is written to the database (SQL mode)

- **New entity:** `INSERT` into `Terce` (NIF, name truncated to 50 characters, client account, country `PT`, type, VAT flag) **and** `INSERT` into `Conta` (level-6 movement account, parent = group account). Both run in one transaction per entity.
- **Existing entity without a client account:** `UPDATE Terce SET CConC` **and** `INSERT` into `Conta`, in one transaction.

If one entity fails, that entity is rolled back and listed in the report; the others are unaffected.

---

## 8. Risks

Each risk has a **treatment**:

- **Planned fix**: a code change on the backlog;
- **Procedural**: handled by how the tool is used (see the procedure);
- **Accepted**: known and accepted, usually because it's by design.

Gaps in the numbering are risks that were removed after review (listed at the end).

### Business / data

| ID | Risk | Impact | Treatment |
|---|---|---|---|
| B1 | **Wrong database** (wrong client or year: there is one DB per client per year). | Entities and accounts created in another client's or year's books. **High.** | **Procedural** today: check `database/name` before every run. **Planned fix:** separate client-code and year settings, a database validity check, a warning when the year isn't the current year, and a confirmation showing the client and year before anything starts. |
| B2 | **Direct writes to the production database, with no undo.** | Wrong records must be removed by hand; the Sage backup is the only way back. | **Procedural:** back up the company in Sage before every run. **Planned fix:** the tool asks whether the backup was made, and cancels if it wasn't. |
| B3 | **Someone else creates client accounts at the same time** (in Sage or another run). | Duplicate account numbers or failed inserts. | **Procedural:** nobody else edits that company's chart of accounts during the run. |
| B4 | **Letter group full (`…999`) or missing** (names starting with a digit or an accented letter such as `Á`). | The client isn't created and is listed for manual creation. If the SAF-T is imported anyway, its invoices go to the generic account. | **Accepted** (by design): create the manual clients before importing the SAF-T. |
| B5 | **Foreign clients and invalid PT NIFs** are never created automatically. | Same as B4. | **Accepted** (by design): same as B4. |
| B6 | **The same NIF twice in the SAF-T** with different names is merged into one; the last name read is kept. | A client created with the wrong name. | **Accepted:** check those clients in the report. |
| B8 | **Capitalization correction** changes how names look (`ABC LDA` → `Abc Lda`, `S.A.` → `S.a.`). | Names that need tidying up afterwards. | **Accepted:** turn off `correctEntitiesCapitalization` if exact names matter. |

### Technical

| ID | Issue | Impact | Treatment |
|---|---|---|---|
| T1 | The report file name set in config is ignored, and the report always **overwrites** `Entities_Report.txt`. | The previous report is lost. | **Planned fix:** use the configured name; if the file exists, add ` (1)`, ` (2)`… as Windows does. Empty sections will also show a "no data" line. Until then, rename the report after each run. |
| T2 | **Crash** (`NullPointerException`) when a SAF-T customer that exists in `Terce` has `CConC = NULL`. **High.** | The run stops while classifying, before anything is written, so nothing is created until that entity is fixed. | **Planned fix:** treat `NULL` as "no client account". Workaround: set the client account in Sage. |
| T3 | SAF-T customers are read by **fixed element position** (5th = NIF, 7th = name). | Wrong NIFs/names if the SAF-T isn't indented or has a different element order. | **Planned fix:** read `CustomerTaxID` and `CompanyName` by tag name. |
| T4 | The **CSV/script mode is incomplete**: it crashes when a SAF-T customer already exists, skips account-only updates, reads CSV columns by fixed position, doesn't cut names to 50 characters, and mixes up `.csv`/`.txt`. | Wrong or missing results if it's used. | **Planned fix:** remove the CSV/script mode; the tool becomes SQL-only. Until then, use SQL mode. |
| T5 | The letter of each group under `21111` is taken from the **10th character of its description**. | A group with a different description gets the wrong letter or crashes the run. | **Planned fix:** check that each group is named `Clientes X` (X = one letter), take the letter from that, and report groups that don't match instead of crashing. |
| T6 | **No `…999` check** when an existing entity (e.g. a supplier) gets a client account. **High.** | The account can land in the next letter's group (`211111999 + 1 = 211112000`). | **Planned fix:** apply the same check as for new entities and send these to the manual list. Until then, check the "Entities updated" section. |
| T9 | `SqlController.logger` is never initialized. | A crash if closing a connection fails (rare). | **Planned fix**, together with the log file (O6). |
| T11 | **No automated tests.** | Changes to NIF validation or account numbering can break things unnoticed. | **Planned fix:** unit tests for NIF validation, letter grouping and numbering, written as part of the backlog changes. |

### Security

| ID | Risk | Impact | Treatment |
|---|---|---|---|
| S1 | The DB **password is stored in plain text** in `config.xml`. | Anyone with access to the user's profile can read it. | **Planned fix:** Windows integrated authentication, or a password encrypted with Windows DPAPI. |
| S2 | `verboseOutput=true` **prints the password** to the console. | The password can end up in screenshots. | **Planned fix:** mask it as `****`. Until then, keep `verboseOutput` at `false`. |
| S3 | The connection uses `Encrypt=False;TrustServerCertificate=True`. | Traffic to SQL Server isn't encrypted. | **Accepted:** the SQL Server is on the office LAN; use the tool only on the office network/VPN. |
| S4 | The SQL login needs `INSERT`/`UPDATE` on `Terce` and `Conta`. | A login with more rights than that makes mistakes more costly. | **Procedural:** use a dedicated login with only the rights it needs. |

### Operational

| ID | Risk | Impact | Treatment |
|---|---|---|---|
| O2 | Needs **Java 23**, which isn't a long-term-support release. | It won't start on PCs with an older Java. | **Planned fix:** target Java 21 (LTS), or bundle a runtime with `jpackage`. |
| O3 | Depends on the **Sage for Accountants database structure** (`Terce`, `Conta` and their columns). | A Sage update can break the inserts. | **Planned fix:** at startup, compare the essential columns of `Terce` and `Conta` (name, type, length) with the database's `INFORMATION_SCHEMA`, and stop with a clear message if they differ. Until then, after a Sage update, test on a copy of a database first. |
| O4 | **SAF-T (PT) format updates** by the tax authority. | A new SAF-T version may not be read correctly. | **Procedural:** when a new SAF-T version is announced, test with a sample file before using the tool. (How the file is read is covered by T3.) |
| O5 | **Order of operations**: the SAF-T must be imported only **after** the tool has run and the manual clients have been created. | If the SAF-T is imported first, the original problem comes back. | **Procedural:** follow the checklist. |
| O6 | **No log file**; errors only appear in the console window. | Hard to diagnose after the window is closed. | **Planned fix:** write a log file next to the report, including stack traces. Until then, copy the console text before closing it. |

### Removed after review

- **B7, Consumidor Final:** not a risk (see the note in section 2).
- **T7, T8, T10:** merged into T4, since the CSV/script mode is being removed.
- **O1, Windows only:** Sage for Accountants is Windows-only too; listed under Requirements instead.

---

## 9. Project structure

```text
src/main/java/EntitiesCreator/
├── Main.java                         # Entry point: config, file selection, validation, pipeline
├── Classes/
│   ├── Account.java                  # Chart-of-accounts tree node
│   ├── EntityClass.java              # Entity (NIF, name, client account)
│   └── OpResult.java                 # Result wrapper (SUCCESS, SQL_ERROR, ...)
├── DataBaseAccess/
│   ├── SqlController.java            # JDBC connection to SQL Server
│   ├── EntitiesInteraction.java      # Terce: read, insert, update (+ Conta insert)
│   └── AccountsInteraction.java      # Conta: read accounts 21*
├── FileAccess/
│   └── Config.java                   # config.xml read/create (singleton)
└── Processing/
    ├── EntitiesProcessing.java       # SAF-T parsing, classification, NIF validation, output
    ├── AccountsProcessing.java       # Account plan, letter groups, number assignment
    └── Reporting.java                # Report file and console summary
```

**Dependencies:** `mssql-jdbc` (SQL Server), `opencsv` (CSV, also brings in `commons-text` for capitalization), `xercesImpl` (XML).
