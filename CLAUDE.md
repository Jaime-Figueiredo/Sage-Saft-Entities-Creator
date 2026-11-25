# Sage-Saft-Entities-Creator

Java command-line tool that prepares a **Sage for Accountants** company database for a SAF-T (PT) import. It reads
the customers in a SAF-T file and creates the missing ones in SQL Server, each with a client account in the right
place of the chart of accounts, so that the SAF-T import doesn't post their invoices to the generic client account.

- Sage keeps one database per client, per application, per year; the client code identifies the database
  (e.g. `LEL2026ACtb`). The accountant decides which clients' imports are prepared with this tool.
- Tables: `Terce` (entities), `Conta` (chart of accounts). Client accounts: `21111` → letter group `Clientes X` →
  group number + 3 digits (`001`–`999`).
- Full description, configuration and risk register: `README.md` (EN) / `README-pt.md` (PT).
  Operator procedure: `RUNBOOK.md` / `RUNBOOK-pt.md`.

## Layout

```
src/main/java/EntitiesCreator/
  Main.java            entry point: config, file selection, validation, pipeline
  Classes/             Account (chart-of-accounts tree), EntityClass, OpResult
  DataBaseAccess/      SqlController (JDBC), EntitiesInteraction (Terce + Conta), AccountsInteraction (Conta),
                       DatabaseCheck (startup schema/validity check)
  FileAccess/          Config (%APPDATA%\Sage-Saft-Entities-Creator\config.xml, singleton), LogFile, PasswordProtection (DPAPI)
  Processing/          EntitiesProcessing, AccountsProcessing, Reporting
src/main/resources/    sage-schema.sql: SSMS CREATE TABLE export of Terce/Conta (no USE line), packaged in the jar
                       config-example.xml: sample config.xml written on the first run
src/test/java/         JUnit 5 unit tests (no database access)
docs/                  ARCHITECTURE, QUICKSTART, SAMPLE-REPORT, ERRORS, GLOSSARY (each with a -pt.md twin)
scripts/               build-javadoc.ps1 (Javadoc HTML via a SUBST drive: the plugin breaks on the comma in the path)
src/Files/             LOCAL DATA ONLY (real SAF-T files, exports, reports). Only Run.bat is tracked.
```

## Commands

Java 21+ (compiled with `release` 21; the PC has JDK 25). Maven is not on PATH; use the copy bundled with IntelliJ:

```
"/c/Program Files/JetBrains/IntelliJ IDEA 2024.3.2.2/plugins/maven/lib/maven3/bin/mvn" -q package
```

- Don't use `clean`: the folder is synced by OneDrive, which locks `target/test-classes`, so `mvn clean` fails.
  Add `-o` (offline) when the dependencies are already in `~/.m2`.
- Output: `target/Sage-Saft-Entities-Creator-<version>.jar`, with `<version>` from `pom.xml` (e.g. `Sage-Saft-Entities-Creator-1.0.0.jar`; shaded, all dependencies included). Users run it as
  `Sage-Saft-Entities-Creator.jar` through `Run.bat`.
- `package` runs the unit tests; they don't touch the database. Before saying a change is done, run the build above
  and report the result. After changing the compiler target, delete `target/classes` first (incremental builds keep
  stale class files).
- **Never run the tool itself against a real Sage database.** It writes directly to production data. Running it
  is the user's call, on a database they choose, after a Sage backup.

## Data and secrets

- Never commit, print or send real client data: SAF-T files, entity/account exports, reports (`src/Files/**`
  except `Run.bat`), or database names/contents.
- Never read or commit `%APPDATA%\Sage-Saft-Entities-Creator\config.xml` (it holds the DB password) or `.idea/dataSources*`.
- Use generic examples in docs and code (client code `LEL`, NIFs like `123456789`).

## Git workflow

- `main` holds released code. Work happens on `feature/<slug>` branches (e.g. `feature/remove-file-mode`), created
  from `main` and merged back through a pull request on GitHub.
- Each final version is released from `main`: bump `<version>` in `pom.xml`, tag `vX.Y.Z`, and create a GitHub
  release with the built jar attached. Ask before tagging or publishing a release.
- Commit messages are in English. Subject: imperative summary starting with a capital letter, **no type prefix**
  (no `feat:`, `fix:`, `chore:`), ≤ 72 characters, no trailing period, e.g. `Treat a NULL client account as missing`.
  Body: written in the **first person** ("I added…", "I removed…"), explaining what changed and why. Use `/commit`.
- **No AI attribution anywhere**: no `Co-Authored-By: Claude`, no "Generated with Claude Code", in commits or PRs.
- Never force-push or rewrite pushed history; never skip hooks. Ask before `git push`.

## Definition of done

1. The build passes.
2. `README.md`, `README-pt.md`, `RUNBOOK.md` and `RUNBOOK-pt.md` are updated together, EN and PT kept in sync,
   including the risk register (section 8 / 6: IDs and treatments) and the "Planned changes" list. The `docs/`
   files, `CHANGELOG.md`/`CHANGELOG-pt.md` and the Javadoc are updated when the change touches them.
3. The code-fix backlog is updated (done/dropped/new items).
4. A human reviews the diff before it is committed.

## Code conventions

- Keep the existing package `EntitiesCreator` and class names (the product is named Sage-Saft-Entities-Creator, the Java
  package keeps its old name); small, reviewable changes.
- All database writes go through prepared statements, one transaction per entity (`EntitiesInteraction`).
- Names are cut to 50 characters before writing to `Terce`/`Conta`.
- Console and report messages are in English; keep the report section titles stable (the runbook quotes them).

## Backlog

Planned code changes are tracked in the claude-mem work-state list `code-fix-backlog` (risk IDs B/T/S/O from the
README). The user wants them done in grouped passes on feature branches, not piecemeal.
