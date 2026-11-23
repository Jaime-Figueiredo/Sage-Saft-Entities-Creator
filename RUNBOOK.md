# EntitiesCreator: Runbook

> Português: [RUNBOOK-pt.md](RUNBOOK-pt.md) · Technical documentation: [README.md](README.md)

This runbook is for the people who **run** EntitiesCreator before a SAF-T import into Sage for Accountants. Parts 1–4 are plain step-by-step instructions. Part 5 is technical troubleshooting for the IT/dev team.

---

## 1. The problem

When a SAF-T file is imported into Sage for Accountants, every invoice is posted to its customer's client account. **If the customer doesn't exist in the company's database yet, Sage posts the invoice to the generic client account.** Each of those invoices then has to be opened and corrected by hand.

This only happens for new customers, but it's slow, repetitive and error-prone:

- the corrections are made invoice by invoice;
- each new client account must go in the right place in the chart of accounts (the letter group under `21111`, with the next free number);
- a customer may already exist as a **supplier**, and must not be created twice.

Sage keeps **one database per client, per year**. The client code (e.g. `LEL`) identifies the database. The tool isn't used for every client: the accountant decides when a client's SAF-T import is worth preparing this way.

## 2. The solution

**Create the missing clients first, then import the SAF-T.** EntitiesCreator does the first part for you:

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

- **Java 23** or later, available on the command line (`java -version` in a Command Prompt shows the version);
- a folder containing **`EntitiesCreator.jar`** and **`Run.bat`**;
- the configuration file **`%APPDATA%\EntitiesCreator\config.xml`**.

If `config.xml` doesn't exist, double-click `Run.bat` once. The tool creates a sample file, shows a message saying so, and stops. Ask the IT/dev team to fill it in, or fill it in yourself using these values:

| Setting | Value for normal use |
|---|---|
| `correctEntitiesCapitalization` | `true` (turns `JOÃO SILVA LDA` into `João Silva Lda`) |
| `verboseOutput` | `false` |
| `loadFilesFromCfg` | `false` (you pick the SAF-T file in a window) |
| `outputReportFilePath` | leave empty to save the report next to the SAF-T file |
| `database/url` | the SQL Server address (provided by IT) |
| `database/name` | the **client + year** database: change it for every run (see step 2 below) |
| `database/username`, `database/password` | SQL login (provided by IT) |

An older `config.xml` may still contain `getDataViaSQL`, `insertViaSQL` and other file settings. They are no longer used and can stay or be deleted.

> To open the folder, press `Win + R`, type `%APPDATA%\EntitiesCreator` and press Enter. Edit `config.xml` with Notepad.

---

## 4. Procedure: every SAF-T import

### Checklist

- [ ] 1. SAF-T file exported and saved in a folder
- [ ] 2. `config.xml` points to the **right client and year**
- [ ] 3. **Backup** of the company made in Sage
- [ ] 4. Nobody else is working on that company's chart of accounts
- [ ] 5. Dry run done; planned account numbers checked
- [ ] 6. Real run done, no errors
- [ ] 7. Report checked; manual clients created in Sage
- [ ] 8. SAF-T imported into Sage
- [ ] 9. Generic client account checked

### Step by step

1. **Get the SAF-T file** for the client and period, and save it in a folder, e.g. `…\LEL\2026\SAFT\`. The report will be saved in the same folder.

2. **Point the tool to the right database.** Open `%APPDATA%\EntitiesCreator\config.xml` and set `<name>` inside `<database>` to the database for **this client and this year**. Save the file.
   > ⚠️ This is the most important step. With the wrong database, the clients are created in another client's or another year's books.

3. **Back up the company in Sage for Accountants.** The tool writes directly to the database, and there is no "undo".

4. **Make sure nobody else is creating clients or accounts** in that company while the tool runs.

5. **Do a dry run first.** Double-click `Run.bat`.
   1. In the window that opens, choose the SAF-T `.xml` file.
   2. The console asks `Dry run? Nothing will be written to the database. [Y/n]:`. Press **Enter**. Nothing is written to the database.
   3. Wait for the console to finish. It ends with `Successfully wrote dry-run report file.`, a summary that starts with `DRY RUN - nothing was written to the database`, and `Press any key to continue…`.
   4. Open `Entities_Report_DryRun.txt` in the SAF-T folder. Check the planned account numbers in **Entities To Create** and **Entities To Update (add client account)**: each one should be in the right letter group and follow on from the last existing account.
   5. If something looks wrong, or you see an error, **stop**: don't do the real run and don't import the SAF-T. Go to [Troubleshooting](#5-troubleshooting-itdev-team).

6. **Do the real run.** Double-click `Run.bat` again, choose the same SAF-T file, and this time type **`n`** and press Enter.
   1. Wait for the console to finish. It ends with `Successfully wrote SQL report file.`, a short summary, and `Press any key to continue…`.
   2. If you see an error instead, **don't import the SAF-T**: go to [Troubleshooting](#5-troubleshooting-itdev-team).

7. **Read the report.** Open `Entities_Report.txt` in the SAF-T folder. It has these sections:

   | Section | What it means | What to do |
   |---|---|---|
   | **Entities Created** | New clients created with their account (`NIF : account : name`) | Spot-check one or two in Sage |
   | **Entities NOT Created** | A database error stopped this client from being created | Create it by hand, and tell IT/dev |
   | **Entities updated** | Existing entities (e.g. suppliers) that got a client account | Spot-check one in Sage |
   | **Entities NOT Updated** | A database error stopped the client account from being added | Create the account by hand, and tell IT/dev |
   | **Entities To Create External Market & Odd Letters** | Foreign clients, invalid NIFs, names starting with digits or accented letters, or full letter groups | **Create by hand** in Sage |
   | **Entities To Create Client Accounts Manually** | Existing entities with an invalid NIF or with no letter group | **Create the client account by hand** |

   > The report is always called `Entities_Report.txt` and **overwrites** the previous one in the same folder. Rename it (e.g. `Entities_Report_LEL_2026-11.txt`) if you want to keep it. A planned change will stop this (see section 7). The dry-run report has its own name, `Entities_Report_DryRun.txt`, so it never overwrites this one.

8. **Create the manual clients in Sage** (from the last two lists, plus any "NOT Created/Updated").

9. **Import the SAF-T file** into Sage for Accountants as usual.

10. **Check the generic client account.** No new invoices should be posted to it. If some are, the matching client was missed: correct those invoices and tell IT/dev.

### Running it again

You can run the tool again on the same SAF-T. Clients that already have a client account are skipped, so only the missing ones are processed. A dry run can be repeated as often as you like: it never writes to the database.

---

## 5. Troubleshooting (IT/dev team)

The console shows the error message; Java errors also print a stack trace. There is no log file: select and copy the console text before pressing a key to close the window.

| Message / symptom | Cause | Fix |
|---|---|---|
| `Ficheiro Configuração Não Encontrado…` | First run; a sample `config.xml` was created | Fill in `config.xml` and run again |
| `Erro na leitura da configuração!` | `config.xml` isn't valid XML | Fix the XML (check for unescaped `&` and unclosed tags) |
| `NullPointerException` right after start, in `Config.readConfig` | A tag is missing from `config.xml` | Compare with the sample in the README; every tag must be present |
| `Can't open SAF-T File!.` | The file window was cancelled | Run again and pick the file |
| `Please answer y or n.` | The answer to the dry-run question wasn't Enter, `y`, `yes`, `n` or `no` | Answer again |
| `SAF-T file not correct` | The chosen file isn't `.xml` | Pick the SAF-T XML |
| `Connection is not valid`, `Login failed…`, `The TCP/IP connection … has failed` | Wrong server, database, user or password, or the server is unreachable | Check `database/*` in `config.xml`; check the network/VPN and the SQL Server service |
| `Cannot open database "…"` | The database name doesn't exist | Check `database/name` (client code + year) |
| `National Market Clients Account (21111) not found in account plan.` | Wrong database, or the chart of accounts has no `21111` | Check the database; check the chart of accounts |
| `StringIndexOutOfBoundsException` in `filterLastAccounts` | A group under `21111` has a description shorter than `Clientes X` | Fix the group description in Sage (risk T5) |
| `NullPointerException` in `hasClientAccount` | An entity in `Terce` that's also in the SAF-T has `CConC = NULL` | Set the client account in Sage, or fix the code (risk T2) |
| `NumberFormatException` | A `21…` account number isn't numeric | Check the chart of accounts |
| Report lists clients as `SQL_ERROR` | The insert/update failed for that client (e.g. duplicate account, invalid data). The stack trace is in the console | Read the trace; create the client by hand |
| SAF-T import still posts invoices to the generic account | A client was in a manual list and wasn't created, or the SAF-T was imported before the tool ran | Create the client, then correct the invoices |
| NIFs/names in the report look wrong | The SAF-T layout isn't what the tool expects (risk T3) | Send the SAF-T to IT/dev |

To build and deploy a new version:

```powershell
mvn package
```

Copy `target\EntitiesCreator-<version>.jar` (the version from `pom.xml`, e.g. `EntitiesCreator-1.0.0.jar`) into the users' folder as `EntitiesCreator.jar`. `Run.bat` contains:

```bat
java -jar EntitiesCreator.jar
pause
```

---

## 6. Risks

The IDs are the same as in the [README](README.md#8-risks).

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
- **T4, CSV/script mode incomplete** (and T7, T8, T10, merged into it): fixed by removing the CSV/script mode; the tool is SQL-only, with a dry run instead of the old preview mode.
- **O1, Windows only:** Sage for Accountants is Windows-only too; listed under Requirements instead.

---

## 7. Planned changes

These are on the backlog and will change this procedure once they're released:

- the database setting will be split into **client code** and **year**;
- the tool will **check the database is valid** before it starts;
- it will **show the client and year** and ask you to confirm;
- it will **warn you if the year isn't the current year**;
- it will **ask whether the Sage backup has been made**, and stop if it hasn't;
- the report will **keep earlier reports**: a new one is named `Entities_Report (1).txt`, `(2)`… and empty sections will say "no data";
- it will **check the Sage database structure** before starting, and stop if it has changed;
- the password will no longer be shown in the console.
