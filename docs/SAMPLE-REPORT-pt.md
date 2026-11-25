# Sage-Saft-Entities-Creator: Como ler o relatório

> English: [SAMPLE-REPORT.md](SAMPLE-REPORT.md) · Procedimento: [RUNBOOK-pt.md](../RUNBOOK-pt.md) · Referência das secções: [README §7](../README-pt.md#7-resultados) · Glossário: [GLOSSARY-pt.md](GLOSSARY-pt.md)

Esta página percorre um relatório de teste (dry run) e o relatório da execução real que se segue, linha a linha, e diz o que verificar e o que fazer. **Todos os nomes, NIFs e contas são fictícios.** Os títulos das secções e as linhas do relatório estão em inglês, tal como a ferramenta os escreve.

---

## A empresa de exemplo

Empresa `LEL`, ano `2026` (base de dados `LEL2026ACtb`). O plano de contas abaixo de `21111`:

| Grupo | Nome | Última conta de cliente | Notas |
|---|---|---|---|
| `211111` | Clientes A | `211111002` | a seguinte é `211111003` |
| `211112` | Clientes B | nenhuma | vazio: a seguinte é `211112001` |
| `211113` | Clientes C | `211113999` | **cheio** |
| `211119` | Clientes Diversos | — | não se chama `Clientes X`: não é usado |

O SAF-T tem estes clientes:

| # | NIF | Nome | Já existe no Sage? |
|---|---|---|---|
| 1 | `512345678` | Alfa Comércio, Lda | não |
| 2 | `234567899` | Bruno Costa | não |
| 3 | `501000003` | Atlas Serviços, SA | não |
| 4 | `505505509` | Beta Transportes, Lda | sim, como fornecedor (sem conta de cliente) |
| 5 | `123456789` | Cunha & Filhos, Lda | não |
| 6 | `ESB12345678` | Distribuciones Ibéricas SL | não |
| 7 | `212121219` | 4Ever Design, Lda | não |
| 8 | `300000006` | Óscar Martins | sim, como fornecedor (sem conta de cliente) |
| 9 | `123456780` | Delta Equipamentos | sim, como fornecedor (sem conta de cliente) |
| 10 | — | Cliente Sem NIF (`CustomerID` `C0042`) | — |
| 11 | `299999998` | Alves & Irmão | sim, com a conta de cliente `211111001` |
| 12 | `999999990` | Consumidor Final | sim, com a sua conta de cliente |

## 1. O relatório do teste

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

### O que diz cada parte e o que verificar

**Entities To Create** (`NIF : conta prevista : nome`): clientes novos que a execução real vai criar.
- Alfa e Atlas começam por **A**: recebem `211111003` e `211111004`, a seguir à última conta `211111002`. ✔
- Bruno começa por **B**: o grupo está vazio, por isso recebe `211112001`. ✔
- **Verificar:** no Sage, abrir cada grupo de letra e confirmar que o número previsto é o seguinte livre. Um número que já existe, ou um salto, significa que alguém criou uma conta que a ferramenta não viu: parar e chamar o IT.

**Entities To Update (add client account)**: entidades que já existem (aqui como fornecedores) e só precisam de conta de cliente.
- Beta recebe `211112002`: primeiro são numerados os clientes novos, depois as atualizações, por isso o Bruno ficou com o `…001`. ✔
- **Verificar:** o mesmo que acima. A entidade em si não muda, só o `CConC` é preenchido.

**Entities To Create External Market & Odd Letters** (`NIF : nome`): clientes novos que a ferramenta **não** cria. Cria-os à mão, cliente **e** conta.
- Distribuciones Ibéricas: número de IVA estrangeiro, não é um NIF PT válido.
- Cunha & Filhos: letra **C**, mas o grupo `Clientes C` está cheio (`…999`).
- 4Ever Design: o nome começa por um dígito; não há grupo para ele.

A ordem não é a do SAF-T: primeiro aparecem os clientes com NIF inválido (são separados antes da numeração), depois os que não receberam número de conta.

**Entities To Create Client Accounts Manually** (`NIF : nome`): entidades que existem mas precisam de uma conta de cliente que a ferramenta **não** cria. Cria a conta à mão.
- Delta Equipamentos: `123456780` falha o dígito de controlo do NIF. Verifique o NIF no Sage: pode ser um erro na ficha do fornecedor.
- Óscar Martins: começa por **Ó** (letra acentuada); não há grupo `Clientes Ó`.

**SAF-T Customers Skipped**: clientes do SAF-T sem NIF ou sem nome. A ferramenta ignora-os. Verifique o SAF-T; se o cliente for real, crie-o à mão.

**Account Groups Under 21111 Not Named 'Clientes X'**: grupos que a ferramenta não usa. `Clientes Diversos` pode ficar como está. Se aparecer aqui um grupo de letra verdadeiro (ex.: `Cliente A` ou `Clientes - A`), mude o nome para `Clientes A` no Sage e execute outra vez.

**Não aparecem no relatório:** Alves & Irmão e Consumidor Final já têm conta de cliente, por isso não há nada a fazer.

## 2. O relatório da execução real

Depois das verificações, a execução real. Suponha que o Atlas falhou (por exemplo, alguém criou a `211111004` no Sage entretanto). `Entities_Report.txt`:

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

As últimas quatro secções são iguais às do teste.

- **Entities Created / updated:** feito. Confirme um ou dois no Sage.
- **Entities NOT Created / NOT Updated:** a gravação falhou e foi **anulada (rollback)**, por isso não fica nada a meio. O ficheiro `.log` junto ao relatório tem o erro da base de dados. Aqui o Atlas tem de ser criado à mão (ou execute a ferramenta outra vez depois de corrigida a causa: os clientes que já têm conta são ignorados).
- **`(no data)`** significa que a secção está vazia. É o que se quer ver em `NOT Created` e `NOT Updated`.

## 3. Antes de importar o SAF-T

Todas as linhas destas secções têm de ser tratadas primeiro:

- [ ] Entities NOT Created
- [ ] Entities NOT Updated
- [ ] Entities To Create External Market & Odd Letters
- [ ] Entities To Create Client Accounts Manually
- [ ] SAF-T Customers Skipped (se o cliente for real)

Depois importe o SAF-T e confirme que a conta genérica de clientes não recebeu faturas novas.
