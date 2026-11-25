# Glossary

> Português: [GLOSSARY-pt.md](GLOSSARY-pt.md) · Overview: [README.md](../README.md) · Procedure: [RUNBOOK.md](../RUNBOOK.md)

The terms used in this documentation and in the tool's messages. Database names (`Terce`, `Conta`, `CConC`…) are the names Sage for Accountants uses in SQL Server; they appear in the technical sections and in some messages.

## Sage and accounting

| Term | Meaning |
|---|---|
| **Sage for Accountants** | The accounting software. It keeps one database per client, per application, per year. |
| **Company database** | The Sage database of one client for one year, named `<clientCode><year>ACtb` (e.g. `LEL2026ACtb`). The tool works on one at a time. |
| **Client code** | The code Sage gives each client (e.g. `LEL`). With the year, it picks the company database (`<clientCode>` in `config.xml`). |
| **Entity** | A person or company registered in Sage: a client, a supplier, or both. Stored in the table `Terce`. |
| **`Terce`** | The Sage table of **entities** (Sage's list of clients, suppliers and other third parties). "Exists in `Terce`" means "already registered in Sage as an entity". |
| **`Conta`** | The Sage table of the **chart of accounts**: every account, including the client accounts. |
| **`CConC`** | The column of `Terce` that holds an entity's **client account**. Empty (`NULL`) means the entity has no client account. |
| **`TTer`** | The column of `Terce` with the entity type: `C` collective (companies, NIF starting with `5`–`9`), `S` individual. |
| **Chart of accounts** | The list of accounts of the company. Client accounts are under `21111`. |
| **`21111`** | The account "national market clients". The tool only creates client accounts under it. |
| **Letter group** | An account under `21111` named `Clientes X` (X = one letter), e.g. `Clientes A`. A client goes into the group of the first letter of its name. Groups with another name aren't used. |
| **Client account** | The account of one client, inside its letter group: the group number + 3 digits (`001`–`999`), e.g. `211111003`. Invoices of that client are posted to it. |
| **Full group** | A letter group whose last account is `…999`: no new account fits, so the client is listed for manual creation. |
| **Generic client account** | The account Sage posts an invoice to when the SAF-T customer doesn't exist yet. Avoiding that is the reason for the tool. |
| **Supplier** | An entity the company buys from. When a SAF-T customer is already registered as a supplier, the tool only adds its client account and doesn't duplicate the entity. |

## SAF-T and NIF

| Term | Meaning |
|---|---|
| **SAF-T (PT)** | The standard Portuguese audit file (XML) exported from the invoicing software. The tool reads its customers; Sage then imports its invoices. |
| **SAF-T customer** | A `Customer` in the SAF-T file, with its `CustomerTaxID` (NIF) and `CompanyName` (name). Customers without one of them are skipped and listed in the report. |
| **NIF** | Portuguese tax number: 9 digits. |
| **Valid PT NIF** | A NIF with 9 digits and a correct check digit (mod 11). Anything else, foreign VAT numbers included, is an "invalid PT NIF". |
| **External market** | Customers with an invalid PT NIF (usually foreign clients), plus names starting with a digit or accented letter. They are listed for manual creation. |
| **Consumidor Final** | The generic final-consumer NIF `999999990`. It usually already exists with its own client account, so it is skipped. |

## The tool

| Term | Meaning |
|---|---|
| **Dry run** | A run that writes nothing to the database and only reports what a real run would do (`Entities_Report_DryRun.txt`). The default answer at startup. |
| **Real run** | A run that writes the entities and client accounts to the database. It asks first whether a Sage backup was made. |
| **Sage backup** | A backup of the company database made in Sage before a real run. Without it, a real run can't be undone. |
| **Report** | The text file the tool writes at the end (`Entities_Report.txt`): what was created, what failed, what to create by hand. |
| **Manual creation** | Clients the tool doesn't create (invalid NIF, no letter group, full group, failed insert): listed in the report for you to create in Sage. |
| **Log file** | The file next to the report, same name with `.log`, with every error in detail. For IT. |
| **`config.xml`** | The tool's settings, in `%APPDATA%\Sage-Saft-Entities-Creator\`: database server, client code, year, login, report folder. |
| **Encrypted password** | The database password, saved in `config.xml` encrypted for your Windows user on this PC (Windows DPAPI). |
| **Database check** | The check at startup that the company database has the `Terce` and `Conta` columns the tool needs and account `21111`. If not, the tool stops before writing anything. |
| **Rolled back** | When writing one entity fails, everything written for that entity is undone; the others are not affected. |
| **SSMS** | SQL Server Management Studio, the tool IT uses to look at the database. |
