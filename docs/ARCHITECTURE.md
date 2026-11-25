# Sage-Saft-Entities-Creator: Architecture

> Português: [ARCHITECTURE-pt.md](ARCHITECTURE-pt.md) · Overview and configuration: [README.md](../README.md) · Code reference: Javadoc (see [Code reference](#9-code-reference-javadoc))

This document is for developers. It explains how the code is organised, how one run flows through it, what it reads and writes in the Sage database, and the rules a change must keep. *What* the tool does and *why* is in the [README](../README.md).

---

## 1. Shape of the program

Sage-Saft-Entities-Creator is a single-run command-line program: it starts, processes **one SAF-T file** against **one company database**, writes a report and exits. There is no server, no UI beyond a file chooser and console questions, and no state kept between runs (apart from `config.xml`).

| Package | Responsibility | Classes |
|---|---|---|
| `EntitiesCreator` | Entry point: config, file selection, startup checks, operator questions, pipeline | `Main` |
| `Classes` | Plain data | `EntityClass` (NIF, name, client account), `Account` (chart-of-accounts tree node), `OpResult<T>` (result type + value or exception) |
| `DataBaseAccess` | SQL Server | `SqlController` (connections), `DatabaseCheck` (startup schema check), `EntitiesInteraction` (`Terce` read/insert/update + `Conta` insert), `AccountsInteraction` (`Conta` read) |
| `FileAccess` | Local files | `Config` (`config.xml`, singleton), `PasswordProtection` (DPAPI), `LogFile` (run log) |
| `Processing` | The pipeline | `EntitiesProcessing` (SAF-T, classification, writes), `AccountsProcessing` (numbering), `Reporting` (report and console summary) |

```mermaid
flowchart LR
    Main --> Config
    Main --> PasswordProtection
    Main --> DatabaseCheck
    Main --> EntitiesProcessing
    Main --> AccountsProcessing
    Main --> Reporting
    Main --> LogFile
    Config --> PasswordProtection
    EntitiesProcessing --> EntitiesInteraction
    AccountsProcessing --> AccountsInteraction
    AccountsProcessing --> EntitiesProcessing
    Reporting --> EntitiesProcessing
    Reporting --> AccountsProcessing
    EntitiesInteraction --> SqlController
    AccountsInteraction --> SqlController
    DatabaseCheck --> SqlController
    SqlController --> DB[(SQL Server<br/>Terce, Conta)]
```

**State is static.** The processing classes keep their lists in `static` fields, filled step by step and read by `Reporting`. That is fine for one run per process, but it means the pipeline can't run twice in the same JVM, and unit tests that touch these lists must clear them first.

## 2. One run, step by step

```mermaid
sequenceDiagram
    actor Op as Operator
    participant M as Main
    participant C as Config
    participant DB as SQL Server
    participant P as Processing
    participant R as Reporting

    M->>C: readConfig(%APPDATA%\Sage-Saft-Entities-Creator)
    alt no config.xml
        C-->>M: CONFIG_CREATED (sample written) → exit
    else <password> empty
        M->>Op: password twice → DPAPI → saved → exit
    end
    M->>Op: file chooser (or path from config)
    M->>DB: connection test, DatabaseCheck (read-only)
    M->>Op: client / year / database OK? dry run? backup made?
    M->>P: processSaft, readExistingEntities, filterEntities
    M->>P: processAccounts, filterLastAccounts, matchAccountsToClients
    M->>P: generateEntities(dryRun)
    P->>DB: real run only: one transaction per entity
    M->>R: writeReport, console summary
```

| # | Call | Reads | Fills |
|---|---|---|---|
| 1 | `Config.readConfig` | `config.xml` | `Config` singleton (password decrypted) |
| 2 | `DatabaseCheck.check` | `INFORMATION_SCHEMA.COLUMNS`, `Conta` | list of problems (empty = OK) |
| 3 | `EntitiesProcessing.processSaft` | SAF-T `Customer` elements | `EntitiesSaft`, `CustomersSkipped` |
| 4 | `EntitiesProcessing.readExistingEntities` | `Terce` | `EntitiesExisting` |
| 5 | `EntitiesProcessing.filterEntities` | the two maps above | `EntitiesInternal`, `EntitiesExternal`, `EntitiesToAddClientAccounts`, `EntitiesToAddClientAccountsManually` |
| 6 | `AccountsProcessing.processAccounts` | `Conta` (`21…`) | `Account` tree |
| 7 | `AccountsProcessing.filterLastAccounts` | the tree | last account per letter, `InvalidClientGroups` |
| 8 | `AccountsProcessing.matchAccountsToClients` | step 5 + 7 | `EntitiesToCreateAccounts`, `EntitiesToUpdateAccounts` (with numbers); the rest moves to the manual lists |
| 9 | `EntitiesProcessing.generateEntities` | step 8 | `sqlInsertResult`, `sqlUpdateResult` (real run only) |
| 10 | `Reporting.writeReport` | everything above | the report file |

All maps are `LinkedHashMap`s keyed by **NIF**, so the report keeps the SAF-T order and a NIF that appears twice in the SAF-T is processed once (risk B6).

## 3. Classification

`filterEntities` puts every SAF-T customer in exactly one place:

| In `Terce`? | Has client account? | Valid PT NIF? | Goes to |
|---|---|---|---|
| No | — | Yes | `EntitiesInternal` → numbering |
| No | — | No | `EntitiesExternal` (manual) |
| Yes | Yes | — | nowhere (nothing to do) |
| Yes | No (`NULL` or blank `CConC`) | Yes | `EntitiesToAddClientAccounts` → numbering |
| Yes | No | No | `EntitiesToAddClientAccountsManually` (manual) |

**NIF check** (`validateNIF`): 9 digits; weights 9…2 on the first 8 digits; remainder of the sum mod 11; check digit = 0 if the remainder is 0 or 1, else 11 − remainder. A NIF starting with 5–9 is a collective person (`TTer='C'`, `TemIVA=1`), otherwise an individual (`TTer='S'`).

## 4. Account numbering

`AccountsInteraction` reads every `Conta` row whose `CConta` starts with `21` (except `21` itself), ordered by number, and `Account.addSubAccount` builds a tree by prefix:

```text
21  Clientes
└── 211 / 2111 / 21111  (national market clients)
    ├── 211111  Clientes A
    │   ├── 211111001  Alfa, Lda
    │   └── 211111002  Atlas, SA        ← last account of group "a"
    ├── 211112  Clientes B               (empty → next is 211112001)
    └── 211119  Outros                   ← not "Clientes X": reported, not used
```

- **Letter of a group:** the name must match `Clientes X` (one letter, case-insensitive, spaces trimmed). Anything else goes to `InvalidClientGroups` (risk T5).
- **Letter of an entity:** the first character of its name, lower case. A digit or an accented letter (`Á`) only matches a group literally named that way, so usually it has none.
- **Next number:** last account + 1; an empty group starts at group + `001`. A last account ending in `999` means the group is full: no number (risk T6).
- Numbers are handed out in memory, in SAF-T order, so two new clients with the same letter get consecutive numbers.
- An entity that gets no number moves to `EntitiesExternal` (new) or `EntitiesToAddClientAccountsManually` (existing).

## 5. What is written to the database

Only in a real run, only through `EntitiesInteraction`, always with prepared statements and **one transaction per entity** (`setAutoCommit(false)` → two statements → `commit`, or `rollback` on any `SQLException`).

| Case | Statement 1 | Statement 2 |
|---|---|---|
| New entity | `INSERT INTO Terce (CIFis, Nome, CConC, CPais='PT', TTer, TemIVA, DBTS=now)` | `INSERT INTO Conta (Cntb='G', CConta, Grau=6, NDigLastGrau=3, CContaMae=<group>, SAFTCTax=10, Descr=<name>, EdeMov='true', EStandard='N', DBTS=now)` |
| Existing entity, no client account | `UPDATE Terce SET CConC, DBTS=now WHERE CIFis=?` | same `INSERT INTO Conta` |

- Names are cut to **50 characters** (`EntityClass.trimName`) before every write: `Terce.Nome` and `Conta.Descr`.
- `CContaMae` is the account number without its last 3 digits, i.e. the letter group.
- A failed entity is logged with its stack trace, returned as `OpResult.Type.SQL_ERROR`, and listed under **Entities NOT Created / NOT Updated**. The run goes on with the next entity.
- Nothing else is ever written: no deletes, no changes to existing accounts.

## 6. Safety checks before anything is written

| Check | Where | Risk |
|---|---|---|
| Database name built from `<clientCode>` + `<year>` + `ACtb`; both validated | `Config` | B1 |
| Connection test (`isValid(2)`) | `Main` | — |
| `Terce`/`Conta` columns the tool uses match `sage-schema.sql`; `21111` exists | `DatabaseCheck` | O3, B1 |
| Operator confirms client, year and database; warning when the year isn't the current one | `Main.askYesNo` | B1 |
| Dry run is the default answer; a real run needs "backup made? y" | `Main.askDryRun` | B2 |

**Schema check details.** `sage-schema.sql` is an SSMS *Script Table as CREATE* export of `Terce` and `Conta`, packaged in the jar. `DatabaseCheck` decodes it (UTF-16 with BOM, or UTF-8), refuses a `USE` line (it would name a client database), parses the column lines of each `CREATE TABLE`, keeps only the columns in `USED_COLUMNS`, and compares type, length (text types), precision/scale (decimal) and nullability with `INFORMATION_SCHEMA.COLUMNS`. Extra columns in the database don't matter.

## 7. Configuration, password and log

- **`config.xml`** lives in `%APPDATA%\Sage-Saft-Entities-Creator\`. When it is missing, `Config` copies `config-example.xml` from the jar and the run stops. The old `<name>` setting is refused with a message.
- **Password (S1):** stored as `dpapi:` + Base64 of `CryptProtectData` (Windows DPAPI, current user, via JNA). Empty `<password>` → `Main.runPasswordSetup` asks twice, encrypts, writes it into the file with a regex replace (the rest of the file is untouched) and exits. A plain-text value is refused. `Config.toString` masks any field whose name contains `password` (S2).
- **Log (O6):** `LogFile` adds a `FileHandler` to the `EntitiesCreator` logger, next to the report, with the report's name and `.log`. Messages before the report name is known (config, connection, database check) only go to the console.
- **Messages** to the operator are English, except the two `Config` messages printed by `Main` on a missing or unreadable config (Portuguese, older code).

## 8. Tests

`mvn package` runs the JUnit 5 tests in `src/test/java`. They never touch a database.

| Test class | Covers |
|---|---|
| `AccountAndEntityTest` | account tree, last sub-account, collective NIF, client account NULL/blank, name trim |
| `EntitiesProcessingTest` | NIF validation; SAF-T fields read by tag name, whatever the order and formatting; missing or empty fields |
| `AccountsProcessingTest` | group letter, entity letter, next number, full group |
| `ReportingTest` | report file name, `_DryRun`, ` (n)` suffix, base name |
| `DatabaseCheckTest` | schema export parsing, encodings, `USE` refused, comparison messages; the packaged `sage-schema.sql` is valid |
| `ConfigAndPasswordTest` | client code/year validation, database name, sample config written from the jar, password element replace, DPAPI round trip, plain or corrupted password refused, masked `toString` |

Not covered: the database reads and writes, and `Main` (console questions). Test those with a dry run, then a real run on a test copy of a company database.

## 9. Code reference (Javadoc)

Every class and public method has Javadoc, including the package-private helpers. To get the HTML:

```powershell
powershell -ExecutionPolicy Bypass -File scripts\build-javadoc.ps1
```

It opens at `target\reports\apidocs\index.html`. The script exists because the Javadoc plugin breaks on the comma in this project's OneDrive path: it maps the project to a free drive letter with `subst` and runs `mvn javadoc:javadoc` there. In a folder without a comma, `mvn javadoc:javadoc` works directly.

## 10. Rules for changes

- Keep the package `EntitiesCreator` and the class names; keep changes small.
- Database writes only in `EntitiesInteraction`, prepared statements only, one transaction per entity.
- Cut names to 50 characters before writing to `Terce` or `Conta`.
- Keep the report section titles: the runbook and the [error catalogue](ERRORS.md) quote them. If one has to change, update every doc in the same change.
- When a Sage update changes `Terce` or `Conta`: export both tables again in SSMS, delete the `USE` line, replace `src/main/resources/sage-schema.sql`, add any new column the tool writes to `DatabaseCheck.USED_COLUMNS`, build and release.
- Update `README`, `RUNBOOK`, these docs and `CHANGELOG.md` together, EN and PT.
- **Never run the tool against a real Sage database for testing.** Use a dry run, or a copy of a company database.
