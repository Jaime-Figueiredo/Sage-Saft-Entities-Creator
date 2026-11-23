# Remove File Mode + Startup Dry Run Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Make EntitiesCreator SQL-only (remove the CSV-in / script-out file mode) and add a dry run chosen by a startup question.

**Architecture:** The pipeline in `Main` already plans everything before writing. A `boolean dryRun` from a startup prompt is passed to `EntitiesProcessing.generateEntities` (skips writes) and `Reporting.writeReport` (writes the dry-run report). All file-mode branches collapse to the SQL path.

**Tech Stack:** Java 23+, Maven (IntelliJ-bundled `mvn`), mssql-jdbc, xercesImpl.

**Spec:** `docs/superpowers/specs/2026-11-23-remove-file-mode-design.md`

## Global Constraints

- Branch `feature/remove-file-mode`. **No commits during execution**: CLAUDE.md requires a human to review the diff first; commit at the end with `/commit`.
- Build: `"/c/Program Files/JetBrains/IntelliJ IDEA 2024.3.2.2/plugins/maven/lib/maven3/bin/mvn" -q -o package` (no `clean`). Never run the jar against a real Sage database.
- Keep package `EntitiesCreator` and class names. Console/report text in English.
- Report titles kept verbatim: `Entities To Create External Market & Odd Letters`, `Entities To Create Client Accounts Manually`. Real-run report unchanged.
- No test framework exists (risk T11, out of scope); verification is the build plus the checks listed per task.
- Generic examples only in docs (client `LEL`, NIF `123456789`).

## Review Focus

1. No console attached / `System.in` at EOF → must be a dry run, not an exception or a real run.
2. Answer with spaces or capitals (` Y `, `NO`) → trimmed, case-insensitive.
3. Old `config.xml` still containing `getDataViaSQL`, `outputScriptFilePath`, … → loads without error.
4. Name with multiple spaces / empty name in capitalization helper → same result as `WordUtils.capitalize(s.toLowerCase())` (whitespace preserved, no crash on empty).
5. Dry run where nothing is planned → report still written with all four titles.

Each is checked in the owning task's verification step (by code reading, since there is no test harness).

---

### Task 1: Remove file mode from Config, processing and Main; drop opencsv

**Files:**
- Modify: `src/main/java/EntitiesCreator/FileAccess/Config.java`
- Modify: `src/main/java/EntitiesCreator/Processing/EntitiesProcessing.java`
- Modify: `src/main/java/EntitiesCreator/Processing/AccountsProcessing.java`
- Modify: `src/main/java/EntitiesCreator/Main.java`
- Modify: `pom.xml`

**Interfaces:**
- Produces: `EntitiesProcessing.readExistingEntities() throws SQLException`; `AccountsProcessing.processAccounts() throws SQLException`; private `EntitiesProcessing.capitalizeWords(String s): String`.

- [ ] **Step 1:** `Config`: delete fields, accessors, XML reads, `toString` lines and example-config lines for `getDataViaSQL`, `insertViaSQL`, `inputEntitiesFilePath`, `inputAccountPlanFilePath`, `skipInputFilesFirstLine`, `outputScriptFilePath`, `outputScriptFileName`. Keep `outputReportFileName` as is (T1 is separate).
- [ ] **Step 2:** `EntitiesProcessing`: delete `readExistingEntitiesFile`, `writeScriptFile`; `readExistingEntities` calls the SQL read only; replace `WordUtils.capitalize(x.toLowerCase())` with `capitalizeWords(x)` — lower-case, then upper-case each character that is first or follows a whitespace character (same as WordUtils default delimiters). Remove opencsv/commons-text imports and `CsvValidationException` from signatures.
- [ ] **Step 3:** `AccountsProcessing`: delete `readExistingAccounts(File)`; `processAccounts` calls the SQL read only; drop opencsv imports.
- [ ] **Step 4:** `Main`: delete the commented-out args block and the commented `File` lines; CSV choosers and checks; script path/name block; `DEFAULT_SCRIPT_FILENAME`; the `if` around the connection check (always check); `CsvValidationException` from the catch. In the `loadFilesFromCfg` branch keep only `inputSaftFile`.
- [ ] **Step 5:** `pom.xml`: remove the `opencsv` dependency (and its comment).
- [ ] **Step 6:** Verify: `grep -rniE "opencsv|WordUtils|csv|script|getDataViaSQL|insertViaSQL" src/main/java` → no matches except unrelated words (none expected). Build will be run after Task 2 (signature change in progress).

### Task 2: Startup dry-run question and dry-run report

**Files:**
- Modify: `src/main/java/EntitiesCreator/Main.java`
- Modify: `src/main/java/EntitiesCreator/Processing/EntitiesProcessing.java`
- Modify: `src/main/java/EntitiesCreator/Processing/Reporting.java`

**Interfaces:**
- Consumes: Task 1 signatures.
- Produces: `private static boolean askDryRun()` in `Main`; `EntitiesProcessing.generateEntities(boolean dryRun) throws SQLException`; `Reporting.writeReport(File outputFile, boolean dryRun)`; `Reporting.printShortOutput(boolean dryRun)`, `Reporting.printFullOutput(boolean dryRun)`.

- [ ] **Step 1:** `Main.askDryRun()`: prompt `Dry run? Nothing will be written to the database. [Y/n]: ` via `BufferedReader(new InputStreamReader(System.in))`; loop: `null` (EOF) or IOException → `true`; trimmed lower-case `""`, `y`, `yes` → `true`; `n`, `no` → `false`; else print `Please answer y or n.` and ask again. Print `Dry run: nothing will be written to the database.` or `Real run: entities and accounts will be written to the database.` after.
- [ ] **Step 2:** Call it after the connection check. Report file name: `Entities_Report_DryRun.txt` when dry run and no config report name, otherwise current logic (add constant `DEFAULT_DRYRUN_REPORT_FILENAME`).
- [ ] **Step 3:** `generateEntities(boolean dryRun)`: if `dryRun` return without calling `insertEntitiesSQL`.
- [ ] **Step 4:** `Reporting.writeReport(file, dryRun)`: dry run → new private `writeDryRunReportFile(File)` with exactly the layout in the spec (header line, blank line, four titled sections; first two list `nif : account : name` from `getEntitiesToCreateAccounts()` / `getEntitiesToUpdateAccounts()`, last two `nif : name` from `getEntitiesExternal()` / `getEntitiesToAddClientAccountsManually()`). Real run → existing `writeSQLReportFile`. Delete old `writeReportFile` and the `config.isInsertViaSQL()` check.
- [ ] **Step 5:** `printShortOutput/printFullOutput(boolean dryRun)`: when true, first print `DRY RUN - nothing was written to the database`. Update the calls in `Main`.
- [ ] **Step 6:** Build: run the Maven command above. Expected: exit 0, `target/EntitiesCreator-1.0-SNAPSHOT.jar` updated. `jar tf` the jar | grep -i opencsv → nothing.
- [ ] **Step 7:** Review Focus check by reading: items 1, 2, 4, 5 hold in the code; item 3 holds because `Config` reads tags by name only.

### Task 3: Remove the AHK script and update docs and backlog

**Files:**
- Delete: `src/Files/EntidadesSage.ahk`
- Modify: `.gitignore`, `CLAUDE.md`, `.claude/skills/commit/SKILL.md`
- Modify: `README.md`, `README-pt.md`, `RUNBOOK.md`, `RUNBOOK-pt.md`

- [ ] **Step 1:** `git rm src/Files/EntidadesSage.ahk`; remove its `.gitignore` exception and mentions in `CLAUDE.md` and the commit skill.
- [ ] **Step 2:** READMEs (EN + PT together): steps 2 and 5 of "how it works" become SQL-only; remove file-mode rows from the config example and table, the modes table, "file mode" import step, script-file section; add the dry-run question and the `Entities_Report_DryRun.txt` layout; risk register: T4 marked done (and T7/T8/T10 with it); "Planned changes" list updated; dependencies line drops `opencsv`.
- [ ] **Step 3:** RUNBOOKs (EN + PT together): procedure includes the dry-run question (recommend a dry run first, check the report, then a real run); risk table T4 done; T7/T8/T10 note updated.
- [ ] **Step 4:** Backlog: `work_state_write` list `code-fix-backlog` → "Remove the CSV/script mode entirely" and "Remove dead command-line argument code" status `done`.
- [ ] **Step 5:** Verify: `grep -rniE "insertViaSQL|getDataViaSQL|Entities_Script|EntidadesSage|opencsv" --exclude-dir=target --exclude-dir=docs .` → no matches. Build once more. Hand the diff to the user for review; commit only on their go-ahead with `/commit`.
