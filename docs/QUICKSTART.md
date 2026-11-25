# Sage-Saft-Entities-Creator: Quick start

> Português: [QUICKSTART-pt.md](QUICKSTART-pt.md) · Full procedure: [RUNBOOK.md](../RUNBOOK.md) · Messages: [ERRORS.md](ERRORS.md) · Glossary: [GLOSSARY.md](GLOSSARY.md)

One page to keep next to the PC. It creates the clients that are missing from a Sage for Accountants company **before** you import its SAF-T, so no invoice lands in the generic client account.

---

## Once per PC

1. Java 21 or later installed (`java -version` in a Command Prompt).
2. A folder with `Sage-Saft-Entities-Creator.jar` and `Run.bat` (extract the release zip there).
3. Double-click `Run.bat`. It creates `%APPDATA%\Sage-Saft-Entities-Creator\config.xml` and stops.
4. Fill in `config.xml` (Notepad): `url` and `username` from IT, `loadFilesFromCfg` = `false`, `<password>` **left empty**.
5. Double-click `Run.bat` again, type the database password twice. It is saved encrypted and the tool closes.

## Every SAF-T import

| ✓ | Step | What to type / check |
|---|---|---|
| ☐ | **1. SAF-T** exported and saved in a folder (the report goes there too) | |
| ☐ | **2. Right database:** in `config.xml`, `<clientCode>` = this client, `<year>` = this year | e.g. `LEL` and `2026` → `LEL2026ACtb` |
| ☐ | **3. Sage backup** of the company | No backup, no real run |
| ☐ | **4. Nobody else** is creating clients or accounts in that company | |
| ☐ | **5. Dry run:** `Run.bat` → pick the SAF-T | |
| | `Is this the right client and year? [y/N]:` | **`y`** if `Client:`, `Year:` and `Database:` are right; otherwise Enter and fix step 2 |
| | `Dry run? Nothing will be written to the database. [Y/n]:` | **Enter** |
| ☐ | **6. Check** `Entities_Report_DryRun.txt`: each planned account is in the right letter group and follows the last existing account | Anything odd → **stop**, call IT |
| ☐ | **7. Real run:** `Run.bat` → same SAF-T → **`y`** | |
| | `Dry run? …` | **`n`** |
| | `Was a Sage backup of this company made before this run? [y/N]:` | **`y`** (only if step 3 is done) |
| ☐ | **8. Read** `Entities_Report.txt`: every `NOT Created`, `NOT Updated`, `Manually`, `External` and `Skipped` line is work for you | See [the sample report](SAMPLE-REPORT.md) |
| ☐ | **9. Create by hand** in Sage the clients and accounts listed in step 8 | |
| ☐ | **10. Import the SAF-T** in Sage for Accountants | |
| ☐ | **11. Check** the generic client account: no new invoices in it | Some there → a client was missed, call IT |

## Stop and call IT when

- the console shows an error instead of `Successfully wrote … report file`;
- the dry-run numbers look wrong (wrong letter, a gap, a number that already exists);
- the report has lines under **Entities NOT Created** or **Entities NOT Updated**.

Send them the report **and** the `.log` file with the same name, from the SAF-T folder.

> **Golden rules:** right client and year · backup first · dry run first · SAF-T import **last**.
