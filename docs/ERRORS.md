# Sage-Saft-Entities-Creator: Messages and errors

> Português: [ERRORS-pt.md](ERRORS-pt.md) · Procedure: [RUNBOOK.md](../RUNBOOK.md) · Code: [ARCHITECTURE.md](ARCHITECTURE.md) · Glossary: [GLOSSARY.md](GLOSSARY.md)

Every message the tool can print, in the order a run meets them: what it means and what to do. **Who** says who fixes it: *you* (the person running the tool) or *IT* (the IT/dev team).

Where to find the text:

- **Console window:** everything. Copy it before pressing a key, because the window closes.
- **Log file** (`<report name>.log`, next to the report): everything from the `Report file:` line on, with stack traces. Messages before that line (config, password, connection, database check) are **only** in the console.

Nothing is written to the database before the last question (the backup question) is answered with `y`. Every error up to that point is safe: fix it and run again.

---

## 1. Configuration (`config.xml`)

| Message | Meaning | What to do | Who |
|---|---|---|---|
| `Ficheiro Configuração Não Encontrado. Foi criado um ficheiro de demonstração no diretorio: …` | First run: there was no `config.xml`, so a sample was created in the folder shown | Fill in `config.xml` ([README §5](../README.md#5-configuration)) and run again | you / IT |
| `Erro na leitura da configuração!` + a line | `config.xml` couldn't be read. The next line says why (one of the messages below, or an XML error) | Fix what the next line says | you / IT |
| `… The markup in the document following the root element must be well-formed` / `… must be terminated by the matching end-tag` (or similar XML parser text) | `config.xml` is not valid XML | Check for an unescaped `&` (write `&amp;`), an unclosed tag, or a missing `<` / `>` | you / IT |
| `config.xml uses the old <name> setting. Replace <name> in <database> with <clientCode> … and <year> …` | `config.xml` comes from an older version | Replace `<name>` with `<clientCode>` and `<year>` | you |
| `<clientCode> in <database> must be the Sage client code (letters and digits), e.g. LEL.` | `<clientCode>` is empty or has spaces or symbols | Type the client code, e.g. `LEL` | you |
| `<year> in <database> must be a 4-digit year, e.g. 2026.` | `<year>` is empty or not 4 digits | Type the year, e.g. `2026` | you |
| `The <password> in config.xml is not encrypted. Clear it …` | Someone typed the password in plain text | Leave `<password></password>` empty and run: the tool asks for it | you |
| `The <password> in config.xml can't be decrypted. It only works for the Windows user and PC that saved it. …` | `config.xml` was copied from another PC or user, or the Windows profile changed | Leave `<password></password>` empty and run to set it again | you |
| `Example config /config-example.xml not found in the jar.` | The jar is broken (built without its resources) | Rebuild or download the jar again | IT |
| `NullPointerException` right at the start, in `Config.readConfig` | A required tag is missing from `config.xml` (e.g. `<verboseOutput>` or `<username>`) | Compare with `config-example.xml` / the README sample: every tag must be there, even if empty | IT |

## 2. Password setup

Shown when `<password>` is empty. The tool **closes after this**; run it again to start.

| Message | Meaning | What to do | Who |
|---|---|---|---|
| `Password setup: config.xml has no database password.` | Normal: first time, or the password was cleared | Type the SQL password twice | you |
| `Database password: (input will be visible)` | No real console (e.g. started from an IDE), so what you type is shown | Make sure nobody is watching, or start it with `Run.bat` | you |
| `No password entered. Nothing was saved.` | Enter was pressed with no password | Run again | you |
| `The passwords don't match. Nothing was saved.` | The two entries differ | Run again | you |
| `Password saved encrypted in … Run the tool again to start.` | Done | Run again | — |
| `Can't save the password: No <password> element found in …` | `config.xml` has no `<password>` tag at all | Add `<password></password>` inside `<database>` and run again | you / IT |
| `Can't save the password: …` (other text) | The file couldn't be written (read-only, locked) | Close the file in Notepad; check the folder permissions | you / IT |

## 3. SAF-T file and report folder

| Message | Meaning | What to do | Who |
|---|---|---|---|
| `Can't open SAF-T File!.` | The file window was closed or cancelled | Run again and pick the file | you |
| `Can't find SAF-T file: …` | `loadFilesFromCfg=true` and `inputSaftFilePath` points to a file that doesn't exist | Fix the path, or set `loadFilesFromCfg` to `false` to pick the file | you |
| `SAF-T file not correct: …` | The file isn't `.xml` | Pick the SAF-T XML (not a `.zip` or `.pdf`) | you |
| `Report Output File directory not specified, using input SAF-T directory.` | Normal: `outputReportFilePath` is empty | — | — |
| `Report Output directory doesn't exist, will be created.` / `… created.` | Normal: the report folder was created | — | — |
| `Report Output directory could not be created.` | No permission, or an invalid path in `outputReportFilePath` | Fix the path, or leave it empty | you / IT |
| `Report Output path not a directory` | `outputReportFilePath` points to a file | Point it to a folder | you |

## 4. Connection

| Message | Meaning | What to do | Who |
|---|---|---|---|
| `Login failed for user '…'` | Wrong `username` or password, or the password changed | Check `<username>`; clear `<password>` and set it again | you / IT |
| `Cannot open database "…" requested by the login` | The database `<clientCode><year>ACtb` doesn't exist, or the login has no access to it | Check `<clientCode>` and `<year>`; ask IT for access | you / IT |
| `The TCP/IP connection to the host … has failed` | The server can't be reached | Check `<url>`, the network/VPN, and that the SQL Server service is running | IT |
| `Connection is not valid` | Connected, but the connection didn't answer within 2 seconds | Try again; check the server load and network | IT |

After a connection error the console also shows a Java stack trace. Copy the first lines for IT.

## 5. Database check

Runs right after the connection, **reads only**. The list starts with `Database <name> can't be used:`.

| Line | Meaning | What to do | Who |
|---|---|---|---|
| `Tables Terce and Conta not found: this is not a Sage for Accountants company database.` | Wrong database (e.g. another Sage application) or the login can't see the tables | Check `<clientCode>` and `<year>`; check the login's read rights | you / IT |
| `Account 21111 (national market clients) not found in Conta.` | The chart of accounts has no `21111` | Check it is the right company; create `21111` in Sage if it really is missing | you |
| `<table>.<column>: column not found` | A column the tool uses doesn't exist | The Sage structure changed (risk O3): see [RUNBOOK §5](../RUNBOOK.md#database-check-errors) | IT |
| `<table>.<column>: type is <x>, expected <y>` | The column's type changed | As above | IT |
| `<table>.<column>: length is <x>, expected <y>` | A text column's length changed | As above | IT |
| `<table>.<column>: precision is …` / `scale is …` | A decimal column changed | As above | IT |
| `<table>.<column>: nullable is <x>, expected <y>` | The column now allows or refuses NULL | As above | IT |
| `Can't check database <name>: The SELECT permission was denied …` | The login can't read `INFORMATION_SCHEMA` or `Conta` | Give the login read rights | IT |
| `Can't check database <name>: Schema file /sage-schema.sql not found in the jar.` | The jar was built without the file | Rebuild from the repository | IT |
| `Can't check database <name>: Schema file … has no column …` / `… is a USE statement …` | A bad `sage-schema.sql` got into the jar | Fix the file and rebuild | IT |

## 6. Questions

| Message | Answer | What happens |
|---|---|---|
| `WARNING: the database year (…) is not the current year (…).` | — | Only a warning: make sure that year is what you meant (e.g. closing last year) |
| `Is this the right client and year? [y/N]:` | `y` / `yes` | Goes on. Enter, `n` or `no` → `Cancelled. Set <clientCode> and <year> in config.xml and run again.` |
| `Dry run? Nothing will be written to the database. [Y/n]:` | Enter / `y` → dry run; `n` → real run | `Dry run: nothing will be written …` or `Real run: entities and accounts will be written …` |
| `Was a Sage backup of this company made before this run? [y/N]:` | `y` / `yes` | Goes on. Anything else → `Cancelled. Make a Sage backup of the company first, then run again.` |
| `Please answer y or n.` | — | The answer wasn't Enter, `y`, `yes`, `n` or `no`: answer again |

If the console can't be read (no input), the confirmation and backup questions cancel and the dry-run question means a dry run, so nothing is ever written by accident.

## 7. Processing and report

| Message | Meaning | What to do | Who |
|---|---|---|---|
| `No report output file name specified, using default file name.` | Normal: `outputReportFileName` is empty | — | — |
| `Report file: …` / `Log file: …` | Normal: where the report and the log will be written | — | — |
| `Can't open log file …` | The log file couldn't be created; the run goes on without it | Check the report folder permissions | IT |
| `The run stopped with an error: …` | An unexpected error during processing. Nothing after that point was done. In a real run, entities already committed **stay** in the database | Read the log file; send it to IT. Run again once fixed: clients that already have an account are skipped | IT |
| `… Content is not allowed in prolog` / other XML text after `The run stopped with an error:` | The SAF-T file isn't valid XML (wrong file, damaged, or not a SAF-T) | Export the SAF-T again | you |
| `… For input string: "…"` (`NumberFormatException`) | An account number under `21` isn't numeric, or is too long | Check that account in the chart of accounts | IT |
| `National Market Clients Account (21111) not found in account plan.` | `21111` is missing (normally caught earlier by the database check) | As in section 5 | you |
| `An error occurred writing the report file: …` | The report couldn't be written (folder read-only, file open in another program). **The database work is already done** | Don't run the real run again blindly. Read the console summary and the log; ask IT to compare with Sage | IT |
| `Successfully wrote dry-run report file: …` / `Successfully wrote SQL report file: …` | Normal: finished | Read the report ([sample](SAMPLE-REPORT.md)) | you |
| `DRY RUN - nothing was written to the database` | Normal: first line of a dry-run summary and report | — | — |

## 8. In the report

| What you see | Meaning | What to do | Who |
|---|---|---|---|
| A line ending in `: SQL_ERROR` under **Entities NOT Created** or **Entities NOT Updated** | That entity's write failed and was rolled back; the others are not affected. The log has the database error (e.g. a duplicate account, a value too long) | Create that client or account by hand; tell IT if it happens again | you / IT |
| Lines under **Entities To Create External Market & Odd Letters** | Invalid PT NIF (incl. foreign), name starting with a digit or accented letter, or full letter group | Create the client and its account by hand | you |
| Lines under **Entities To Create Client Accounts Manually** | Existing entity with an invalid NIF, no letter group, or a full group | Create the client account by hand | you |
| Lines under **SAF-T Customers Skipped** | SAF-T customer without `CustomerTaxID` or `CompanyName` | Check the SAF-T; create by hand if real | you |
| Lines under **Account Groups Under 21111 Not Named 'Clientes X'** | Those groups aren't used for numbering | Rename the group in Sage if it is a letter group | you |
| `(no data)` | The section is empty | — | — |

## 9. After the SAF-T import

| Symptom | Cause | What to do | Who |
|---|---|---|---|
| Invoices still posted to the generic client account | A client from a manual list wasn't created, or the SAF-T was imported before the tool ran | Create the client, then correct those invoices | you |
| A client was created with an odd name (`S.a.`, `Abc Lda`) | `correctEntitiesCapitalization` is on (risk B8) | Fix the name in Sage; turn the setting off if exact names matter | you |
| A client was created with the wrong name | The same NIF appears twice in the SAF-T with different names; the last one wins (risk B6) | Fix the name in Sage | you |
| Two clients got the same account number, or an insert failed with a duplicate | Someone created accounts in Sage during the run (risk B3) | Fix in Sage; next time make sure nobody else works on that company during the run | you |
