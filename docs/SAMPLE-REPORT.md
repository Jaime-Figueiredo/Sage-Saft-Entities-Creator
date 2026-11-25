# Sage-Saft-Entities-Creator: Reading the report

> Português: [SAMPLE-REPORT-pt.md](SAMPLE-REPORT-pt.md) · Procedure: [RUNBOOK.md](../RUNBOOK.md) · Section reference: [README §7](../README.md#7-output) · Glossary: [GLOSSARY.md](GLOSSARY.md)

This page walks through a dry-run report and the real-run report that follows it, line by line, and says what to check and what to do. **All names, NIFs and accounts are made up.**

---

## The example company

Company `LEL`, year `2026` (database `LEL2026ACtb`). Its chart of accounts under `21111`:

| Group | Name | Last client account | Notes |
|---|---|---|---|
| `211111` | Clientes A | `211111002` | next is `211111003` |
| `211112` | Clientes B | none | empty: next is `211112001` |
| `211113` | Clientes C | `211113999` | **full** |
| `211119` | Clientes Diversos | — | not named `Clientes X`: not used |

The SAF-T has these customers:

| # | NIF | Name | Already in Sage? |
|---|---|---|---|
| 1 | `512345678` | Alfa Comércio, Lda | no |
| 2 | `234567899` | Bruno Costa | no |
| 3 | `501000003` | Atlas Serviços, SA | no |
| 4 | `505505509` | Beta Transportes, Lda | yes, as a supplier (no client account) |
| 5 | `123456789` | Cunha & Filhos, Lda | no |
| 6 | `ESB12345678` | Distribuciones Ibéricas SL | no |
| 7 | `212121219` | 4Ever Design, Lda | no |
| 8 | `300000006` | Óscar Martins | yes, as a supplier (no client account) |
| 9 | `123456780` | Delta Equipamentos | yes, as a supplier (no client account) |
| 10 | — | Cliente Sem NIF (`CustomerID` `C0042`) | — |
| 11 | `299999998` | Alves & Irmão | yes, with client account `211111001` |
| 12 | `999999990` | Consumidor Final | yes, with its client account |

## 1. The dry-run report

`Entities_Report_DryRun.txt`:

```text
DRY RUN - nothing was written to the database

Entities To Create

512345678 : 211111003 : Alfa Comércio, Lda
234567899 : 211112001 : Bruno Costa
501000003 : 211111004 : Atlas Serviços, SA

------------------------------------

Entities To Update (add client account)

505505509 : 211112002 : Beta Transportes, Lda

------------------------------------

Entities To Create External Market & Odd Letters

ESB12345678 : Distribuciones Ibéricas SL
123456789 : Cunha & Filhos, Lda
212121219 : 4Ever Design, Lda

------------------------------------

Entities To Create Client Accounts Manually

123456780 : Delta Equipamentos
300000006 : Óscar Martins

------------------------------------

SAF-T Customers Skipped (missing CustomerTaxID or CompanyName)

C0042 : (no CustomerTaxID) : Cliente Sem NIF

------------------------------------

Account Groups Under 21111 Not Named 'Clientes X' (not used)

211119 : Clientes Diversos
```

### What each part says, and what to check

**Entities To Create** (`NIF : planned account : name`): new clients a real run will create.
- Alfa and Atlas both start with **A**: they get `211111003` and `211111004`, following the last account `211111002`. ✔
- Bruno starts with **B**: the group is empty, so he gets `211112001`. ✔
- **Check:** in Sage, open each letter group and confirm the planned number is the next free one. A number that already exists, or a gap, means someone created an account the tool didn't see: stop and call IT.

**Entities To Update (add client account)**: entities that exist (here as suppliers) and only need a client account.
- Beta gets `211112002`: new clients are numbered first, then updates, so Bruno took `…001`. ✔
- **Check:** the same as above. The entity itself is not changed, only `CConC` is set.

**Entities To Create External Market & Odd Letters** (`NIF : name`): new clients the tool **won't** create. You create them by hand, client **and** account.
- Distribuciones Ibéricas: foreign VAT number, not a valid PT NIF.
- Cunha & Filhos: letter **C**, but group `Clientes C` is full (`…999`).
- 4Ever Design: the name starts with a digit; there is no group for it.

The order isn't the SAF-T order: customers with an invalid NIF are listed first (they are set aside before numbering), then those that got no account number.

**Entities To Create Client Accounts Manually** (`NIF : name`): entities that exist but need a client account the tool **won't** create. You create the account by hand.
- Delta Equipamentos: `123456780` fails the NIF check digit. Check the NIF in Sage: it may be a typo in the supplier record.
- Óscar Martins: starts with **Ó** (accented letter); there is no `Clientes Ó` group.

**SAF-T Customers Skipped**: SAF-T customers with no NIF or no name. The tool ignores them. Check the SAF-T; if the customer is real, create it by hand.

**Account Groups Under 21111 Not Named 'Clientes X'**: groups the tool won't use. `Clientes Diversos` is fine to leave alone. If a real letter group shows up here (e.g. `Cliente A` or `Clientes - A`), rename it to `Clientes A` in Sage and run again.

**Not in the report at all:** Alves & Irmão and Consumidor Final already have client accounts, so there is nothing to do.

## 2. The real-run report

After the checks, the real run. Suppose Atlas failed (for example, someone created `211111004` in Sage in the meantime). `Entities_Report.txt`:

```text
Entities created via SQL

Entities Created 

512345678 : 211111003 : Alfa Comércio, Lda
234567899 : 211112001 : Bruno Costa

 Entities NOT Created 

501000003 : 211111004 : Atlas Serviços, SA : SQL_ERROR

------------------------------------

Entities updated via SQL

Entities updated 

505505509 : 211112002 : Beta Transportes, Lda

 Entities NOT Updated 

(no data)

------------------------------------

Entities To Create External Market & Odd Letters
…
```

The last four sections are the same as in the dry run.

- **Entities Created / updated:** done. Spot-check one or two in Sage.
- **Entities NOT Created / NOT Updated:** the write failed and was **rolled back**, so nothing half-done is left. The `.log` file next to the report has the database error. Here Atlas must be created by hand (or run the tool again once the cause is fixed: clients that now have an account are skipped).
- **`(no data)`** means the section is empty. That is the result you want under `NOT Created` and `NOT Updated`.

## 3. Before importing the SAF-T

Every line in these sections must be handled first:

- [ ] Entities NOT Created
- [ ] Entities NOT Updated
- [ ] Entities To Create External Market & Odd Letters
- [ ] Entities To Create Client Accounts Manually
- [ ] SAF-T Customers Skipped (if the customer is real)

Then import the SAF-T, and check that the generic client account received no new invoices.
