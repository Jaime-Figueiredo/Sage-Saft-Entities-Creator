# Changelog

> Português: [CHANGELOG-pt.md](CHANGELOG-pt.md)

Every change that affects users or the build, newest first. The IDs in brackets (B1, T2, S1…) are the risks in the [README](README.md#8-risks). Releases are tagged `vX.Y.Z` on `main`, with a zip attached to the GitHub release (the jar, `Run.bat` and the documentation as PDF).

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/): **Added**, **Changed**, **Removed**, **Fixed**, **Security**. Changes that need action when upgrading are marked **⚠ Upgrade**.

## [Unreleased]

## [2.0.0] - 2026-11-25

### ⚠ Upgrade

- `config.xml` moved to `%APPDATA%\Sage-Saft-Entities-Creator\` (it was `%APPDATA%\EntitiesCreator\`). The old folder isn't read: create the new file on the first run.
- In `<database>`, replace `<name>` with `<clientCode>` (e.g. `LEL`) and `<year>` (e.g. `2026`). The tool stops with a message while `<name>` is still there.
- Empty `<password>` once: the tool asks for it and saves it encrypted. A plain-text password is refused.
- Java 21 or later is enough (Java 23 was required).
- The tool is now called **Sage-Saft-Entities-Creator**. The jar is `Sage-Saft-Entities-Creator-<version>.jar` (deployed as `Sage-Saft-Entities-Creator.jar`) and `Run.bat` runs that name: replace **both** files in the users' folder and delete the old `EntitiesCreator.jar`.

### Added

- **Dry run** at startup (the default answer): writes nothing, and saves `Entities_Report_DryRun.txt` with the account numbers a real run would use.
- **Startup database check:** the `Terce` and `Conta` columns the tool uses must match `sage-schema.sql` (an SSMS export packaged in the jar), and account `21111` must exist. Otherwise the tool lists the problems and stops before anything is written (O3).
- Shows the client, year and database and asks for confirmation; warns when the year isn't the current one (B1). A real run asks whether a Sage backup was made, and cancels if not (B2).
- **Log file** next to the report, same name with `.log`, with every error and stack trace (O6).
- Report sections **SAF-T Customers Skipped (missing CustomerTaxID or CompanyName)** (T3) and **Account Groups Under 21111 Not Named 'Clientes X' (not used)** (T5). Empty sections show `(no data)`.
- Unit tests (JUnit 5), run by `mvn package` (T11).
- Documentation: Javadoc on all classes and `scripts\build-javadoc.ps1` to build the HTML; [architecture](docs/ARCHITECTURE.md), [quick start](docs/QUICKSTART.md), [sample report](docs/SAMPLE-REPORT.md) and [messages and errors](docs/ERRORS.md), [glossary](docs/GLOSSARY.md), in English and Portuguese; this changelog.
- **Release zip** `Sage-Saft-Entities-Creator-<version>.zip`: the jar, `Run.bat` and a `Documentation` folder with `EN` and `PT` subfolders: README, RUNBOOK, QUICKSTART, SAMPLE-REPORT, ERRORS and GLOSSARY as PDF, and the explainer page (Portuguese file names in `PT`, e.g. `LEIA-ME.pdf`). Built by `scripts\build-release.ps1`.

### Changed

- The database name is built from `<clientCode>` + `<year>` + `ACtb` (e.g. `LEL2026ACtb`) (B1).
- The report name comes from `outputReportFileName` (default `Entities_Report.txt`); existing reports are never overwritten: ` (1)`, ` (2)`… is added (T1).
- SAF-T customers are read by tag name (`CustomerTaxID`, `CompanyName`), not by position (T3).
- A letter group must be named `Clientes X`; its letter comes from that name (T5).
- Compiled for Java 21 LTS (O2).
- The sample `config.xml` is a file in the jar (`config-example.xml`).
- Renamed from EntitiesCreator to Sage-Saft-Entities-Creator (Maven `artifactId`, jar, `Run.bat`, docs). The Java package is still `EntitiesCreator`.

### Removed

- The CSV/script file mode (CSV exports in, `Entities_Script.txt` and the AutoHotkey script out) and the old preview mode. The tool is SQL-only (T4, T7, T8, T10). The settings `getDataViaSQL`, `insertViaSQL`, `inputEntitiesFilePath`, `inputAccountPlanFilePath`, `skipInputFilesFirstLine`, `outputScriptFilePath` and `outputScriptFileName` are ignored.
- The `opencsv` dependency.

### Fixed

- A SAF-T customer that exists in `Terce` with `CConC = NULL` no longer stops the run: it gets a client account (T2).
- An existing entity no longer gets an account outside its letter group when the group is full (`…999`): it goes to the manual list (T6).
- The name is cut to 50 characters when a client account is added to an existing entity (it becomes the `Conta` description).
- `SqlController` logger initialised (T9).

### Security

- The database password is stored encrypted with Windows DPAPI for the current user (S1).
- The password is masked in the verbose output (S2).

## [1.0.0] - 2026-11-23

First release.

- Reads the customers of a SAF-T (PT) file and creates the missing ones in a Sage for Accountants company database (`Terce`), each with a client account in its letter group under `21111` (`Conta`).
- Existing entities (e.g. suppliers) without a client account get one.
- Invalid PT NIFs (incl. foreign clients), names without a letter group, and full groups are listed in the report for manual creation.
- Reads from and writes to SQL Server directly, or works from CSV exports and writes a script file.

[Unreleased]: https://github.com/Jaime-Figueiredo/Sage-Saft-Entities-Creator/compare/v2.0.0...HEAD
[2.0.0]: https://github.com/Jaime-Figueiredo/Sage-Saft-Entities-Creator/releases/tag/v2.0.0
[1.0.0]: https://github.com/Jaime-Figueiredo/Sage-Saft-Entities-Creator/releases/tag/v1.0.0
