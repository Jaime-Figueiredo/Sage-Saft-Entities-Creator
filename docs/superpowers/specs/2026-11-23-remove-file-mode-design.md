# Remove the CSV/script file mode, add a startup dry run

Branch: `feature/remove-file-mode` (from `main`). Size: a small change.

## Why

SQL mode is the intended way to use EntitiesCreator. The file mode (CSV exports in, script file out) is incomplete
(risk T4: crashes when a SAF-T customer already exists, skips account-only updates, reads CSV columns by fixed
position, doesn't cut names to 50 characters, mixes up `.csv`/`.txt`). Removing it makes the tool SQL-only and
closes T4 (and T7, T8, T10, which were merged into it).

Removing it also removes the only way to see what would happen without writing to the database
(`getDataViaSQL=true` + `insertViaSQL=false`). A dry run replaces that.

## Goals

- Remove all file-mode code: reading the entities / chart-of-accounts CSV exports, writing `Entities_Script.txt`,
  the CSV file choosers, and their config settings.
- Ask at startup whether this is a dry run. A dry run reads the database, plans everything, writes nothing to the
  database, and writes a report that shows the planned account numbers.
- Drop the `opencsv` dependency.

## Non-goals

- The other backlog items (T1 report name, T2, T3, T5, T6, confirmation/backup prompts, config split). They stay
  for their own passes.
- Changing how a real run writes to the database.

## Anti-goals

- A dry run must never write to the database, including when the question can't be answered (no console input).
- Old `config.xml` files must keep working.

## Approaches

1. **Plan-only dry run** (chosen). The pipeline already computes every planned entity and account number before
   writing; a dry run stops before the writes and reports the plan.
2. Run the real inserts inside a transaction and roll back at the end. It would exercise the real SQL, but it
   writes to the production database during the run, holds locks while it runs, breaks the "one transaction per
   entity" rule, and a crash at the wrong moment could leave writes behind. Rejected.
3. Keep the file mode behind a flag. Defeats the purpose of removing it. Rejected.

## Decided with the user

- The dry run is a **question at startup**, not a config tag.
- The dry-run report **shows the planned account numbers**.
- Branch from `main`.

## Design

**Startup question** (`Main`): asked after the SAF-T file is chosen and the database connection is checked:

```
Dry run? Nothing will be written to the database. [Y/n]:
```

- Enter, `y` or `yes` (any case) → dry run. `n` or `no` → real run. Anything else → ask again.
- No console input (end of stream) → dry run.

The answer is passed as a `boolean dryRun` to `EntitiesProcessing.generateEntities(dryRun)` (skips the inserts and
updates when true) and `Reporting.writeReport(file, dryRun)`. It is not stored in `Config`.

**Dry-run report** (`Entities_Report_DryRun.txt`, same folder as the real report, so a real report is never
overwritten):

```
DRY RUN - nothing was written to the database

Entities To Create
<nif> : <planned account> : <name>

Entities To Update (add client account)
<nif> : <planned account> : <name>

Entities To Create External Market & Odd Letters
<nif> : <name>

Entities To Create Client Accounts Manually
<nif> : <name>
```

The last two titles are the same as in the real report. The console summary also starts with the
`DRY RUN - nothing was written to the database` line. The real-run report is unchanged.

**Removed:**

- `Config`: `getDataViaSQL`, `insertViaSQL`, `inputEntitiesFilePath`, `inputAccountPlanFilePath`,
  `skipInputFilesFirstLine`, `outputScriptFilePath`, `outputScriptFileName` (fields, accessors, reading, `toString`,
  example config). Old config files that still contain these tags keep working; the tags are ignored silently.
- `Main`: CSV file choosers and checks, script output path/name handling, `DEFAULT_SCRIPT_FILENAME`, the commented-out
  command-line argument block (it is dead code and mostly about script/file options; this also closes the backlog
  item "Remove the dead command-line argument code"). The connection check always runs.
- `EntitiesProcessing.readExistingEntitiesFile`, `writeScriptFile`; `AccountsProcessing.readExistingAccounts`;
  `Reporting.writeReportFile` (the old file-mode report).
- `pom.xml`: `opencsv`. `WordUtils.capitalize` (which came in through `opencsv` via `commons-text`) is replaced by a
  small private helper with the same behaviour: lower-case the name, then upper-case the first letter of each
  whitespace-separated word.
- `src/Files/EntidadesSage.ahk` and its `.gitignore` exception; references to it in `CLAUDE.md` and the commit skill.

`loadFilesFromCfg` / `inputSaftFilePath` stay: they pick the SAF-T file, not the file mode.

**Docs:** `README.md`, `README-pt.md`, `RUNBOOK.md`, `RUNBOOK-pt.md` in sync: remove the file-mode settings, modes
table and script-file section; describe the dry run and its report; close T4 (and T7/T8/T10) in the risk register;
update "Planned changes" and the dependencies line. Backlog: mark "Remove the CSV/script mode" and "Remove the dead
command-line argument code" done.

## Left to the builder

- Exact wording of console messages (English), as long as the report titles above stay as written.
- Where the dry-run prompt helper lives (a small private method in `Main` is fine).
