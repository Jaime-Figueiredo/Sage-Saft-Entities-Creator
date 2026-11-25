# Sage-Saft-Entities-Creator: Runbook

> Português: [RUNBOOK-pt.md](RUNBOOK-pt.md) · Technical documentation: [README.md](README.md) · One-page version: [QUICKSTART.md](docs/QUICKSTART.md) · Report explained: [SAMPLE-REPORT.md](docs/SAMPLE-REPORT.md) · All messages: [ERRORS.md](docs/ERRORS.md) · Glossary: [GLOSSARY.md](docs/GLOSSARY.md)

This runbook is for the people who **run** Sage-Saft-Entities-Creator before a SAF-T import into Sage for Accountants. Parts 1–4 are plain step-by-step instructions. Part 5 is technical troubleshooting for the IT/dev team.

---

## 1. The problem

When a SAF-T file is imported into Sage for Accountants, every invoice is posted to its customer's client account. **If the customer doesn't exist in the company's database yet, Sage posts the invoice to the generic client account.** Each of those invoices then has to be opened and corrected by hand.

This only happens for new customers, but it's slow, repetitive and error-prone:

- the corrections are made invoice by invoice;
- each new client account must go in the right place in the chart of accounts (the letter group under `21111`, with the next free number);
- a customer may already exist as a **supplier**, and must not be created twice.

Sage keeps **one database per client, per year**. The client code (e.g. `LEL`) identifies the database. The tool isn't used for every client: the accountant decides when a client's SAF-T import is worth preparing this way.

## 2. The solution

**Create the missing clients first, then import the SAF-T.** Sage-Saft-Entities-Creator does the first part for you:

| The SAF-T customer… | What the tool does |
|---|---|
| doesn't exist in Sage | Creates the **client** and then its **client account** |
| exists as a supplier but has no client account | Creates only the **client account** |
| already has a client account | Nothing |
| has an invalid Portuguese NIF (this includes **foreign clients**) | Nothing; listed in the report: **create by hand** |
| has a name starting with a digit, an accented letter, or a letter whose group is full | Nothing; listed in the report: **create by hand** |

Each client account is created in the group for the first letter of the client's name (e.g. `Clientes A`), using the next free number. When the run finishes, the tool writes a **report** of what it created and what you still need to do by hand.

> **Consumidor Final** (NIF `999999990`) already exists in the databases with its client account (`…040`), so the tool leaves it alone.

---

## 3. Before you start (one-time setup)

Each PC needs:

- **Java 21** or later, available on the command line (`java -version` in a Command Prompt shows the version);
- a folder containing **`Sage-Saft-Entities-Creator.jar`** and **`Run.bat`**;
- the configuration file **`%APPDATA%\Sage-Saft-Entities-Creator\config.xml`**.

If `config.xml` doesn't exist, double-click `Run.bat` once. The tool creates a sample file, shows a message saying so, and stops. Ask the IT/dev team to fill it in, or fill it in yourself using these values:

| Setting | Value for normal use |
|---|---|
| `correctEntitiesCapitalization` | `true` (turns `JOÃO SILVA LDA` into `João Silva Lda`) |
| `verboseOutput` | `false` |
| `loadFilesFromCfg` | `false` (you pick the SAF-T file in a window) |
| `outputReportFilePath` | leave empty to save the report next to the SAF-T file |
| `database/url` | the SQL Server address (provided by IT) |
| `database/clientCode` | the **client code** (e.g. `LEL`): change it for every client (see step 2 below) |
| `database/year` | the **year** (e.g. `2026`): together with the client code it picks the database |
| `database/username` | SQL login (provided by IT) |
| `database/password` | leave **empty** (see below) |

**Setting the password.** With `<password>` empty, double-click `Run.bat`: the tool asks for the database password twice (nothing is shown while you type), saves it **encrypted** in `config.xml` and closes. From then on it starts normally. The saved password only works for **your Windows user on this PC**: on another PC or user, empty `<password>` and set it again. If the SQL password changes, do the same.

An older `config.xml` may still contain `getDataViaSQL`, `insertViaSQL` and other file settings. They are no longer used and can stay or be deleted.

> To open the folder, press `Win + R`, type `%APPDATA%\Sage-Saft-Entities-Creator` and press Enter. Edit `config.xml` with Notepad.

---

## 4. Procedure: every SAF-T import

### Checklist

- [ ] 1. SAF-T file exported and saved in a folder
- [ ] 2. `config.xml` has the **right client code and year**
- [ ] 3. **Backup** of the company made in Sage
- [ ] 4. Nobody else is working on that company's chart of accounts
- [ ] 5. Dry run done; planned account numbers checked
- [ ] 6. Real run done, no errors
- [ ] 7. Report checked; manual clients created in Sage
- [ ] 8. SAF-T imported into Sage
- [ ] 9. Generic client account checked

### Step by step

1. **Get the SAF-T file** for the client and period, and save it in a folder, e.g. `…\LEL\2026\SAFT\`. The report will be saved in the same folder.

2. **Point the tool to the right database.** Open `%APPDATA%\Sage-Saft-Entities-Creator\config.xml` and, inside `<database>`, set `<clientCode>` to **this client** and `<year>` to **this year**. Save the file.
   > ⚠️ This is the most important step. With the wrong database, the clients are created in another client's or another year's books.

3. **Back up the company in Sage for Accountants.** The tool writes directly to the database, and there is no "undo". A real run asks whether you made it and won't start if you answer no.

4. **Make sure nobody else is creating clients or accounts** in that company while the tool runs.

5. **Do a dry run first.** Double-click `Run.bat`.
   1. In the window that opens, choose the SAF-T `.xml` file.
   2. The tool checks the database, then shows `Client:`, `Year:` and `Database:`. If it also shows `WARNING: the database year … is not the current year …`, make sure that is the year you meant. If client and year are right, type **`y`** and press Enter at `Is this the right client and year? [y/N]:`. Otherwise press Enter to cancel, and fix step 2.
   3. The console asks `Dry run? Nothing will be written to the database. [Y/n]:`. Press **Enter**. Nothing is written to the database.
   4. Wait for the console to finish. It ends with `Successfully wrote dry-run report file: …`, a summary that starts with `DRY RUN - nothing was written to the database`, and `Press any key to continue…`.
   5. Open the dry-run report in the SAF-T folder: `Entities_Report_DryRun.txt` (or `Entities_Report_DryRun (1).txt`, `(2)`… if you ran more than one dry run; the console shows the exact name after `Report file:`). Check the planned account numbers in **Entities To Create** and **Entities To Update (add client account)**: each one should be in the right letter group and follow on from the last existing account.
   6. If something looks wrong, or you see an error, **stop**: don't do the real run and don't import the SAF-T. Go to [Troubleshooting](#5-troubleshooting-itdev-team).

6. **Do the real run.** Double-click `Run.bat` again, choose the same SAF-T file, confirm the client and year with **`y`**, and this time answer the dry-run question with **`n`**.
   1. The console asks `Was a Sage backup of this company made before this run? [y/N]:`. Type **`y`** only if you made the backup in step 3; anything else cancels the run.
   2. Wait for the console to finish. It ends with `Successfully wrote SQL report file: …`, a short summary, and `Press any key to continue…`.
   3. If you see an error instead, **don't import the SAF-T**: go to [Troubleshooting](#5-troubleshooting-itdev-team).

7. **Read the report.** Open the report in the SAF-T folder: `Entities_Report.txt`, or `Entities_Report (1).txt`, `(2)`… when earlier reports are already there (the console shows the name). It has these sections; an empty one shows `(no data)`:

   | Section | What it means | What to do |
   |---|---|---|
   | **Entities Created** | New clients created with their account (`NIF : account : name`) | Spot-check one or two in Sage |
   | **Entities NOT Created** | A database error stopped this client from being created | Create it by hand, and tell IT/dev |
   | **Entities updated** | Existing entities (e.g. suppliers) that got a client account | Spot-check one in Sage |
   | **Entities NOT Updated** | A database error stopped the client account from being added | Create the account by hand, and tell IT/dev |
   | **Entities To Create External Market & Odd Letters** | Foreign clients, invalid NIFs, names starting with digits or accented letters, or full letter groups | **Create by hand** in Sage |
   | **Entities To Create Client Accounts Manually** | Existing entities with an invalid NIF, with no letter group, or whose letter group is full | **Create the client account by hand** |
   | **SAF-T Customers Skipped (missing CustomerTaxID or CompanyName)** | SAF-T customers with no NIF or no name | Check the SAF-T; create the client by hand if needed |
   | **Account Groups Under 21111 Not Named 'Clientes X' (not used)** | Groups under `21111` the tool didn't use, because their name isn't `Clientes X` | If it is a letter group, fix its name in Sage and run again |

   > A worked example of both reports, with what to check on each line, is in [SAMPLE-REPORT.md](docs/SAMPLE-REPORT.md).
   >
   > Earlier reports are never overwritten: a new report gets ` (1)`, ` (2)`… added to its name. The dry-run report has its own name, so it never overwrites a real-run report. Next to each report there is a `.log` file with the same name; send it to IT/dev if something went wrong.

8. **Create the manual clients in Sage** (from the last two lists, plus any "NOT Created/Updated").

9. **Import the SAF-T file** into Sage for Accountants as usual.

10. **Check the generic client account.** No new invoices should be posted to it. If some are, the matching client was missed: correct those invoices and tell IT/dev.

### Running it again

You can run the tool again on the same SAF-T. Clients that already have a client account are skipped, so only the missing ones are processed. A dry run can be repeated as often as you like: it never writes to the database.

---

## 5. Troubleshooting (IT/dev team)

The console shows the error message. Once the report name is known, everything is also written to the **log file** next to the report (same name, `.log`), with stack traces. Errors before that point (configuration, connection, database check) appear only in the console: copy the text before pressing a key to close the window.

The table below lists the most common messages. Every message the tool can print, including the normal ones, is in [ERRORS.md](docs/ERRORS.md). How the code works is in [ARCHITECTURE.md](docs/ARCHITECTURE.md).

| Message / symptom | Cause | Fix |
|---|---|---|
| `Ficheiro Configuração Não Encontrado…` | First run; a sample `config.xml` was created | Fill in `config.xml` and run again |
| `Erro na leitura da configuração!` | `config.xml` isn't valid XML, or a setting is wrong; the next line says which | Fix the XML (check for unescaped `&` and unclosed tags) or the setting named |
| `config.xml uses the old <name> setting…` | `config.xml` from an older version | Replace `<name>` with `<clientCode>` and `<year>` |
| `<clientCode> in <database> must be…` / `<year> in <database> must be…` | Client code missing or not letters/digits, or year not 4 digits | Fix the value |
| `The <password> in config.xml is not encrypted…` | A plain-text password was typed into `config.xml` | Empty `<password>` and run the tool to set it |
| `The <password> in config.xml can't be decrypted…` | The password was saved by another Windows user or on another PC | Empty `<password>` and run the tool to set it again |
| `Password setup: config.xml has no database password.` | `<password>` is empty | Type the password twice; the tool saves it and closes. Run again |
| `NullPointerException` right after start, in `Config.readConfig` | A tag is missing from `config.xml` | Compare with the sample in the README; every tag must be present |
| `Can't open SAF-T File!.` | The file window was cancelled | Run again and pick the file |
| `Please answer y or n.` | The answer to a question wasn't Enter, `y`, `yes`, `n` or `no` | Answer again |
| `Cancelled. Set <clientCode> and <year>…` | The client/year confirmation wasn't answered `y` | Fix `config.xml` if needed and run again |
| `Cancelled. Make a Sage backup…` | The backup question wasn't answered `y` | Make the backup in Sage and run again |
| `SAF-T file not correct` | The chosen file isn't `.xml` | Pick the SAF-T XML |
| `Connection is not valid`, `Login failed…`, `The TCP/IP connection … has failed` | Wrong server, database, user or password, or the server is unreachable | Check `database/*` in `config.xml`; check the network/VPN and the SQL Server service |
| `Cannot open database "…"` | The database `<clientCode><year>ACtb` doesn't exist | Check `database/clientCode` and `database/year` |
| `Database <name> can't be used:` followed by a list | The startup database check found a problem | See **Database check errors** below |
| `Can't check database <name>: …` | The check itself couldn't run | See **Database check errors** below |
| The report lists groups under **Account Groups Under 21111 Not Named 'Clientes X'** | A group's description isn't `Clientes X` | Fix the description in Sage if it is a letter group (risk T5) |
| `NumberFormatException` | A `21…` account number isn't numeric | Check the chart of accounts |
| Report lists clients as `SQL_ERROR` | The insert/update failed for that client (e.g. duplicate account, invalid data). The stack trace is in the log file and the console | Read the trace; create the client by hand |
| `The run stopped with an error: …` | An unexpected error during processing; nothing after that point was done | Read the log file next to the report |
| SAF-T import still posts invoices to the generic account | A client was in a manual list and wasn't created, or the SAF-T was imported before the tool ran | Create the client, then correct the invoices |
| NIFs/names in the report look wrong, or customers in **SAF-T Customers Skipped** | The SAF-T has customers without `CustomerTaxID`/`CompanyName`, or a layout the tool doesn't expect | Send the SAF-T to IT/dev |

### Database check errors

Right after the connection test, before any question is asked and before anything is written, the tool checks the database. It only reads: it compares the `Terce` and `Conta` columns the tool uses with `sage-schema.sql` (packaged in the jar) through `INFORMATION_SCHEMA.COLUMNS`, and checks that account `21111` exists. `<name>` in the messages is the database built from `config.xml` (`<clientCode><year>ACtb`). When the check fails, the tool prints the problems and exits; nothing has been written. Example:

```
Database LEL2026ACtb can't be used:
  - Terce.Nome: length is 40, expected 60
  - Conta.Grau: type is smallint, expected tinyint
```

| Line in the list | Cause | Fix |
|---|---|---|
| `Tables Terce and Conta not found: this is not a Sage for Accountants company database.` | The database has no `Terce`/`Conta` tables: wrong database (e.g. another Sage application), or the login can't see them | Check `<clientCode>` and `<year>`; check that the SQL login can read the database |
| `<table>.<column>: column not found` | A column the tool uses doesn't exist in this database | The Sage structure changed (risk O3): see *After a Sage update* below |
| `<table>.<column>: type is <x>, expected <y>` | The column's data type differs from the export | As above |
| `<table>.<column>: length is <x>, expected <y>` | The text column's length differs (e.g. a longer `Nome`) | As above |
| `<table>.<column>: nullable is <x>, expected <y>` | The column now allows (`YES`) or refuses (`NO`) NULL, unlike the export | As above |
| `Account 21111 (national market clients) not found in Conta.` | The chart of accounts has no `21111` | Check that it is the right company; create `21111` in Sage if the chart really lacks it |

`Can't check database <name>: <reason>` means the check itself couldn't run:

| Reason | Cause | Fix |
|---|---|---|
| A SQL Server error (e.g. `The SELECT permission was denied…`, a connection error) | The login can't read `INFORMATION_SCHEMA` or `Conta`, or the connection dropped | Give the login read rights on the database; check the network and run again |
| `Schema file /sage-schema.sql not found in the jar.` | The jar was built without the file | Rebuild from the repository; the file is `src/main/resources/sage-schema.sql` |
| `Schema file … has no column …` / `… is a USE statement …` | A bad `sage-schema.sql` got into the jar (the unit tests normally stop such a build) | Fix the file as below and rebuild |

Only the columns the tool reads or writes are compared: other columns, and new columns added by a Sage update, don't stop the tool. Lengths are compared for text columns only.

**After a Sage update** that changes these columns: first check that the tool still writes valid data with the new structure (e.g. names are still cut to 50 characters). Then in SSMS select `Terce` and `Conta` → *Script Table as → CREATE To → File* (both tables in one file), delete the `USE [...]` line at the top (it names a client database and must not be in the jar; the build refuses it), replace `src/main/resources/sage-schema.sql`, run `mvn package` and release a new version.

To build and deploy a new version (this also runs the unit tests):

```powershell
mvn package
```

Copy `target\Sage-Saft-Entities-Creator-<version>.jar` (the version from `pom.xml`, e.g. `Sage-Saft-Entities-Creator-2.0.0.jar`) into the users' folder as `Sage-Saft-Entities-Creator.jar`. `Run.bat` contains:

```bat
java -jar Sage-Saft-Entities-Creator.jar
pause
```

**Releasing a version.** Set `<version>` in `pom.xml` and update `CHANGELOG.md`/`CHANGELOG-pt.md`, then build the release zip:

```powershell
powershell -ExecutionPolicy Bypass -File scripts\build-release.ps1
```

It creates `target\release\Sage-Saft-Entities-Creator-<version>.zip` with `Sage-Saft-Entities-Creator.jar`, `Run.bat` and a `Documentation` folder with an `EN` and a `PT` subfolder (README, RUNBOOK, QUICKSTART, SAMPLE-REPORT, ERRORS and GLOSSARY as PDF, and the explainer page; the PT files have Portuguese names, e.g. `LEIA-ME.pdf`). It needs [uv](https://docs.astral.sh/uv/), Microsoft Edge or Google Chrome, and internet access (for the flowcharts). After the pull request is merged into `main`, tag `vX.Y.Z` and attach the zip to the GitHub release. Users extract the zip into their folder, replacing the jar and `Run.bat`; `config.xml` isn't in the zip and stays as it is.

---

## 6. Risks

The IDs are the same as in the [README](README.md#8-risks).

Each risk has a **treatment**:

- **Planned fix**: a code change on the backlog;
- **Procedural**: handled by how the tool is used (see the procedure);
- **Accepted**: known and accepted, usually because it's by design;
- **Fixed**: handled in the code; the row stays so the ID and its history can still be traced.

Gaps in the numbering are risks that were removed after review (listed at the end).

### Business / data

| ID | Risk | Impact | Treatment |
|---|---|---|---|
| B1 | **Wrong database** (wrong client or year: there is one DB per client per year). | Entities and accounts created in another client's or year's books. **High.** | **Fixed** + **Procedural:** the database name is built from `<clientCode>` and `<year>`. Before anything starts, the tool checks that it is a Sage company database (the `Terce`/`Conta` columns and account `21111`), shows the client, year and database, warns when the year isn't the current year, and asks you to confirm. Check the client and year before you answer. |
| B2 | **Direct writes to the production database, with no undo.** | Wrong records must be removed by hand; the Sage backup is the only way back. | **Procedural:** back up the company in Sage before every run. **Fixed:** before a real run the tool asks whether the backup was made, and cancels if it wasn't. |
| B3 | **Someone else creates client accounts at the same time** (in Sage or another run). | Duplicate account numbers or failed inserts. | **Procedural:** nobody else edits that company's chart of accounts during the run. |
| B4 | **Letter group full (`…999`) or missing** (names starting with a digit or an accented letter such as `Á`). | The client isn't created and is listed for manual creation. If the SAF-T is imported anyway, its invoices go to the generic account. | **Accepted** (by design): create the manual clients before importing the SAF-T. |
| B5 | **Foreign clients and invalid PT NIFs** are never created automatically. | Same as B4. | **Accepted** (by design): same as B4. |
| B6 | **The same NIF twice in the SAF-T** with different names is merged into one; the last name read is kept. | A client created with the wrong name. | **Accepted:** check those clients in the report. |
| B8 | **Capitalization correction** changes how names look (`ABC LDA` → `Abc Lda`, `S.A.` → `S.a.`). | Names that need tidying up afterwards. | **Accepted:** turn off `correctEntitiesCapitalization` if exact names matter. |

### Technical

| ID | Issue | Impact | Treatment |
|---|---|---|---|
| T1 | The report file name set in config is ignored, and the report always **overwrites** `Entities_Report.txt`. | The previous report is lost. | **Fixed:** the configured name is used (default `Entities_Report.txt`); a dry run adds `_DryRun` to it, so it never overwrites a real-run report; if the file exists, ` (1)`, ` (2)`… is added as Windows does. Empty sections show `(no data)`. |
| T2 | **Crash** (`NullPointerException`) when a SAF-T customer that exists in `Terce` has `CConC = NULL`. **High.** | The run stops while classifying, before anything is written, so nothing is created until that entity is fixed. | **Fixed:** a `NULL` or blank `CConC` counts as "no client account", so the entity gets one. |
| T3 | SAF-T customers are read by **fixed element position** (5th = NIF, 7th = name). | Wrong NIFs/names if the SAF-T isn't indented or has a different element order. | **Fixed:** `CustomerTaxID` and `CompanyName` are read by tag name. A customer missing either is skipped and listed in the report section `SAF-T Customers Skipped (missing CustomerTaxID or CompanyName)`. |
| T5 | The letter of each group under `21111` is taken from the **10th character of its description**. | A group with a different description gets the wrong letter or crashes the run. | **Fixed:** each group must be named `Clientes X` (X = one letter) and the letter is taken from that name. Groups that don't match aren't used and are listed in the report section `Account Groups Under 21111 Not Named 'Clientes X' (not used)`. |
| T6 | **No `…999` check** when an existing entity (e.g. a supplier) gets a client account. **High.** | The account can land in the next letter's group (`211111999 + 1 = 211112000`). | **Fixed:** the same `…999` check as for new entities; these entities go to the manual list. |
| T9 | `SqlController.logger` is never initialized. | A crash if closing a connection fails (rare). | **Fixed:** the logger is initialized; errors go to the log file (O6). |
| T11 | **No automated tests.** | Changes to NIF validation or account numbering can break things unnoticed. | **Fixed:** unit tests (JUnit 5) for NIF validation, letter grouping, numbering, report names, the schema check and the password handling; they run with `mvn package`. Database reads and writes are not covered by tests. |

### Security

| ID | Risk | Impact | Treatment |
|---|---|---|---|
| S1 | The DB **password is stored in plain text** in `config.xml`. | Anyone with access to the user's profile can read it. | **Fixed:** the password is stored encrypted with Windows DPAPI (`dpapi:…`). When `<password>` is empty, the tool asks for it, saves it encrypted and closes. Only the Windows user and PC that saved it can decrypt it; on another user or PC, empty it and set it again. |
| S2 | `verboseOutput=true` **prints the password** to the console. | The password can end up in screenshots. | **Fixed:** the password is shown as `********`. |
| S3 | The connection uses `Encrypt=False;TrustServerCertificate=True`. | Traffic to SQL Server isn't encrypted. | **Accepted:** the SQL Server is on the office LAN; use the tool only on the office network/VPN. |
| S4 | The SQL login needs `INSERT`/`UPDATE` on `Terce` and `Conta`. | A login with more rights than that makes mistakes more costly. | **Procedural:** use a dedicated login with only the rights it needs. |

### Operational

| ID | Risk | Impact | Treatment |
|---|---|---|---|
| O2 | Needs **Java 23**, which isn't a long-term-support release. | It won't start on PCs with an older Java. | **Fixed:** compiled for Java 21 (LTS); runs on Java 21 or later. |
| O3 | Depends on the **Sage for Accountants database structure** (`Terce`, `Conta` and their columns). | A Sage update can break the inserts. | **Fixed:** at startup the tool compares the `Terce` and `Conta` columns it uses (name, type, length, nullability) with the database's `INFORMATION_SCHEMA`, using `sage-schema.sql` (an SSMS *Script Table as CREATE* export of both tables, packaged in the jar), and stops with the list of differences. When a Sage update changes those columns, export the tables again, remove the `USE [...]` line (it names a client database; the build refuses a file that has one), replace the file and release a new version. |
| O4 | **SAF-T (PT) format updates** by the tax authority. | A new SAF-T version may not be read correctly. | **Procedural:** when a new SAF-T version is announced, test with a sample file before using the tool. (How the file is read is covered by T3.) |
| O5 | **Order of operations**: the SAF-T must be imported only **after** the tool has run and the manual clients have been created. | If the SAF-T is imported first, the original problem comes back. | **Procedural:** follow the checklist. |
| O6 | **No log file**; errors only appear in the console window. | Hard to diagnose after the window is closed. | **Fixed:** a log file with the report's name and a `.log` extension is written next to the report, including stack traces. |

### Removed after review

- **B7, Consumidor Final:** not a risk (see the note in section 2).
- **T4, CSV/script mode incomplete** (and T7, T8, T10, merged into it): fixed by removing the CSV/script mode; the tool is SQL-only, with a dry run instead of the old preview mode.
- **O1, Windows only:** Sage for Accountants is Windows-only too; listed under Requirements instead.

---

## 7. Planned changes

No changes to this procedure are planned at the moment.
