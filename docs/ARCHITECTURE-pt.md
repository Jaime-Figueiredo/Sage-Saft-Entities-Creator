# Sage-Saft-Entities-Creator: Arquitetura

> English: [ARCHITECTURE.md](ARCHITECTURE.md) · Visão geral e configuração: [README-pt.md](../README-pt.md) · Referência do código: Javadoc (ver [Referência do código](#9-referência-do-código-javadoc))

Este documento é para quem desenvolve. Explica como o código está organizado, como uma execução passa por ele, o que lê e escreve na base de dados do Sage e as regras que uma alteração deve respeitar. *O que* a ferramenta faz e *porquê* está no [README](../README-pt.md).

---

## 1. Forma do programa

O Sage-Saft-Entities-Creator é um programa de linha de comandos de execução única: arranca, processa **um ficheiro SAF-T** contra **uma base de dados de empresa**, escreve um relatório e termina. Não há servidor, não há interface além de uma janela de escolha de ficheiro e perguntas na consola, e não guarda estado entre execuções (além do `config.xml`).

| Pacote | Responsabilidade | Classes |
|---|---|---|
| `EntitiesCreator` | Ponto de entrada: configuração, escolha do ficheiro, verificações iniciais, perguntas ao operador, pipeline | `Main` |
| `Classes` | Dados simples | `EntityClass` (NIF, nome, conta de cliente), `Account` (nó da árvore do plano de contas), `OpResult<T>` (tipo de resultado + valor ou exceção) |
| `DataBaseAccess` | SQL Server | `SqlController` (ligações), `DatabaseCheck` (verificação do esquema no arranque), `EntitiesInteraction` (leitura/insert/update em `Terce` + insert em `Conta`), `AccountsInteraction` (leitura de `Conta`) |
| `FileAccess` | Ficheiros locais | `Config` (`config.xml`, singleton), `PasswordProtection` (DPAPI), `LogFile` (log da execução) |
| `Processing` | O pipeline | `EntitiesProcessing` (SAF-T, classificação, escritas), `AccountsProcessing` (numeração), `Reporting` (relatório e resumo na consola) |

```mermaid
flowchart LR
    Main --> Config
    Main --> PasswordProtection
    Main --> DatabaseCheck
    Main --> EntitiesProcessing
    Main --> AccountsProcessing
    Main --> Reporting
    Main --> LogFile
    Config --> PasswordProtection
    EntitiesProcessing --> EntitiesInteraction
    AccountsProcessing --> AccountsInteraction
    AccountsProcessing --> EntitiesProcessing
    Reporting --> EntitiesProcessing
    Reporting --> AccountsProcessing
    EntitiesInteraction --> SqlController
    AccountsInteraction --> SqlController
    DatabaseCheck --> SqlController
    SqlController --> DB[(SQL Server<br/>Terce, Conta)]
```

**O estado é estático.** As classes de processamento guardam as listas em campos `static`, preenchidos passo a passo e lidos pelo `Reporting`. Funciona para uma execução por processo, mas significa que o pipeline não pode correr duas vezes na mesma JVM, e os testes unitários que usam estas listas têm de as limpar primeiro.

## 2. Uma execução, passo a passo

```mermaid
sequenceDiagram
    actor Op as Operador
    participant M as Main
    participant C as Config
    participant DB as SQL Server
    participant P as Processing
    participant R as Reporting

    M->>C: readConfig(%APPDATA%\Sage-Saft-Entities-Creator)
    alt sem config.xml
        C-->>M: CONFIG_CREATED (exemplo escrito) → sai
    else <password> vazia
        M->>Op: password duas vezes → DPAPI → guardada → sai
    end
    M->>Op: janela de ficheiro (ou caminho da configuração)
    M->>DB: teste de ligação, DatabaseCheck (só leitura)
    M->>Op: cliente / ano / base de dados certos? teste? cópia de segurança feita?
    M->>P: processSaft, readExistingEntities, filterEntities
    M->>P: processAccounts, filterLastAccounts, matchAccountsToClients
    M->>P: generateEntities(dryRun)
    P->>DB: só execução real: uma transação por entidade
    M->>R: writeReport, resumo na consola
```

| # | Chamada | Lê | Preenche |
|---|---|---|---|
| 1 | `Config.readConfig` | `config.xml` | singleton `Config` (password desencriptada) |
| 2 | `DatabaseCheck.check` | `INFORMATION_SCHEMA.COLUMNS`, `Conta` | lista de problemas (vazia = OK) |
| 3 | `EntitiesProcessing.processSaft` | elementos `Customer` do SAF-T | `EntitiesSaft`, `CustomersSkipped` |
| 4 | `EntitiesProcessing.readExistingEntities` | `Terce` | `EntitiesExisting` |
| 5 | `EntitiesProcessing.filterEntities` | os dois mapas acima | `EntitiesInternal`, `EntitiesExternal`, `EntitiesToAddClientAccounts`, `EntitiesToAddClientAccountsManually` |
| 6 | `AccountsProcessing.processAccounts` | `Conta` (`21…`) | árvore de `Account` |
| 7 | `AccountsProcessing.filterLastAccounts` | a árvore | última conta por letra, `InvalidClientGroups` |
| 8 | `AccountsProcessing.matchAccountsToClients` | passos 5 + 7 | `EntitiesToCreateAccounts`, `EntitiesToUpdateAccounts` (com números); o resto passa para as listas manuais |
| 9 | `EntitiesProcessing.generateEntities` | passo 8 | `sqlInsertResult`, `sqlUpdateResult` (só execução real) |
| 10 | `Reporting.writeReport` | tudo o que está acima | o ficheiro de relatório |

Todos os mapas são `LinkedHashMap` com o **NIF** como chave: o relatório mantém a ordem do SAF-T e um NIF que aparece duas vezes no SAF-T é processado uma só vez (risco B6).

## 3. Classificação

O `filterEntities` coloca cada cliente do SAF-T num único sítio:

| Existe em `Terce`? | Tem conta de cliente? | NIF PT válido? | Vai para |
|---|---|---|---|
| Não | — | Sim | `EntitiesInternal` → numeração |
| Não | — | Não | `EntitiesExternal` (manual) |
| Sim | Sim | — | nenhum (nada a fazer) |
| Sim | Não (`CConC` `NULL` ou vazio) | Sim | `EntitiesToAddClientAccounts` → numeração |
| Sim | Não | Não | `EntitiesToAddClientAccountsManually` (manual) |

**Validação do NIF** (`validateNIF`): 9 dígitos; pesos 9…2 nos primeiros 8 dígitos; resto da soma módulo 11; dígito de controlo = 0 se o resto for 0 ou 1, senão 11 − resto. Um NIF começado por 5–9 é uma pessoa coletiva (`TTer='C'`, `TemIVA=1`); os outros são pessoas singulares (`TTer='S'`).

## 4. Numeração das contas

O `AccountsInteraction` lê todas as linhas de `Conta` cujo `CConta` começa por `21` (exceto o próprio `21`), por ordem de número, e o `Account.addSubAccount` constrói uma árvore por prefixo:

```text
21  Clientes
└── 211 / 2111 / 21111  (clientes mercado nacional)
    ├── 211111  Clientes A
    │   ├── 211111001  Alfa, Lda
    │   └── 211111002  Atlas, SA        ← última conta do grupo "a"
    ├── 211112  Clientes B               (vazio → a seguinte é 211112001)
    └── 211119  Outros                   ← não é "Clientes X": reportado, não usado
```

- **Letra de um grupo:** o nome tem de ser `Clientes X` (uma letra, sem distinguir maiúsculas, espaços ignorados). Qualquer outro nome vai para `InvalidClientGroups` (risco T5).
- **Letra de uma entidade:** o primeiro carácter do nome, em minúscula. Um dígito ou uma letra acentuada (`Á`) só encontra grupo se houver um com esse nome exato, por isso normalmente não tem.
- **Número seguinte:** última conta + 1; um grupo vazio começa em grupo + `001`. Uma última conta terminada em `999` significa grupo cheio: não há número (risco T6).
- Os números são atribuídos em memória, pela ordem do SAF-T: dois clientes novos com a mesma letra recebem números seguidos.
- Uma entidade sem número passa para `EntitiesExternal` (nova) ou `EntitiesToAddClientAccountsManually` (existente).

## 5. O que é escrito na base de dados

Só numa execução real, só através do `EntitiesInteraction`, sempre com prepared statements e **uma transação por entidade** (`setAutoCommit(false)` → duas instruções → `commit`, ou `rollback` em qualquer `SQLException`).

| Caso | Instrução 1 | Instrução 2 |
|---|---|---|
| Entidade nova | `INSERT INTO Terce (CIFis, Nome, CConC, CPais='PT', TTer, TemIVA, DBTS=agora)` | `INSERT INTO Conta (Cntb='G', CConta, Grau=6, NDigLastGrau=3, CContaMae=<grupo>, SAFTCTax=10, Descr=<nome>, EdeMov='true', EStandard='N', DBTS=agora)` |
| Entidade existente sem conta de cliente | `UPDATE Terce SET CConC, DBTS=agora WHERE CIFis=?` | o mesmo `INSERT INTO Conta` |

- Os nomes são cortados a **50 caracteres** (`EntityClass.trimName`) antes de cada escrita: `Terce.Nome` e `Conta.Descr`.
- `CContaMae` é o número da conta sem os últimos 3 dígitos, ou seja, o grupo da letra.
- Uma entidade que falha fica no log com o stack trace, é devolvida como `OpResult.Type.SQL_ERROR` e aparece em **Entities NOT Created / NOT Updated**. A execução continua com a entidade seguinte.
- Nada mais é escrito: não há apagamentos nem alterações a contas existentes.

## 6. Verificações antes de escrever

| Verificação | Onde | Risco |
|---|---|---|
| Nome da base de dados construído com `<clientCode>` + `<year>` + `ACtb`; ambos validados | `Config` | B1 |
| Teste de ligação (`isValid(2)`) | `Main` | — |
| As colunas de `Terce`/`Conta` usadas coincidem com `sage-schema.sql`; `21111` existe | `DatabaseCheck` | O3, B1 |
| O operador confirma cliente, ano e base de dados; aviso quando o ano não é o atual | `Main.askYesNo` | B1 |
| O teste (dry run) é a resposta por omissão; uma execução real exige "cópia de segurança feita? y" | `Main.askDryRun` | B2 |

**Detalhe da verificação do esquema.** O `sage-schema.sql` é uma exportação SSMS *Script Table as CREATE* de `Terce` e `Conta`, incluída no jar. O `DatabaseCheck` descodifica-a (UTF-16 com BOM, ou UTF-8), recusa uma linha `USE` (indicaria a base de dados de um cliente), lê as linhas de coluna de cada `CREATE TABLE`, guarda só as colunas de `USED_COLUMNS` e compara tipo, comprimento (tipos de texto), precisão/escala (decimal) e se aceita NULL com o `INFORMATION_SCHEMA.COLUMNS`. Colunas a mais na base de dados não contam.

## 7. Configuração, password e log

- **`config.xml`** fica em `%APPDATA%\Sage-Saft-Entities-Creator\`. Se não existir, o `Config` copia o `config-example.xml` do jar e a execução para. A definição antiga `<name>` é recusada com uma mensagem.
- **Password (S1):** guardada como `dpapi:` + Base64 de `CryptProtectData` (DPAPI do Windows, utilizador atual, via JNA). Com `<password>` vazia, o `Main.runPasswordSetup` pede-a duas vezes, encripta-a, escreve-a no ficheiro com uma substituição por expressão regular (o resto do ficheiro fica igual) e termina. Um valor em texto simples é recusado. O `Config.toString` esconde qualquer campo cujo nome contenha `password` (S2).
- **Log (O6):** o `LogFile` acrescenta um `FileHandler` ao logger `EntitiesCreator`, junto ao relatório, com o nome do relatório e `.log`. As mensagens anteriores ao nome do relatório (configuração, ligação, verificação da base de dados) só aparecem na consola.
- **Mensagens** ao operador em inglês, exceto as duas mensagens de `Config` escritas pelo `Main` quando a configuração falta ou não se lê (em português, código antigo).

## 8. Testes

O `mvn package` corre os testes JUnit 5 de `src/test/java`. Nunca usam uma base de dados.

| Classe de teste | Cobre |
|---|---|
| `AccountAndEntityTest` | árvore de contas, última subconta, NIF coletivo, conta de cliente NULL/vazia, corte do nome |
| `EntitiesProcessingTest` | validação do NIF; campos do SAF-T lidos pelo nome da tag, seja qual for a ordem e a formatação; campos em falta ou vazios |
| `AccountsProcessingTest` | letra do grupo, letra da entidade, número seguinte, grupo cheio |
| `ReportingTest` | nome do relatório, `_DryRun`, sufixo ` (n)`, nome base |
| `DatabaseCheckTest` | leitura da exportação do esquema, codificações, `USE` recusado, mensagens de comparação; o `sage-schema.sql` incluído é válido |
| `ConfigAndPasswordTest` | validação de código de cliente/ano, nome da base de dados, configuração de exemplo escrita a partir do jar, substituição do elemento password, ida e volta DPAPI, password em texto simples ou corrompida recusada, `toString` com password escondida |

Sem testes: as leituras e escritas na base de dados e o `Main` (perguntas na consola). Teste-os com um teste (dry run) e depois uma execução real numa cópia de teste de uma base de dados de empresa.

## 9. Referência do código (Javadoc)

Todas as classes e métodos públicos têm Javadoc, incluindo os auxiliares de pacote. Para gerar o HTML:

```powershell
powershell -ExecutionPolicy Bypass -File scripts\build-javadoc.ps1
```

Abre em `target\reports\apidocs\index.html`. O script existe porque o plugin de Javadoc falha com a vírgula do caminho OneDrive deste projeto: liga o projeto a uma letra de unidade livre com `subst` e corre `mvn javadoc:javadoc` aí. Numa pasta sem vírgula, `mvn javadoc:javadoc` funciona diretamente.

## 10. Regras para alterações

- Manter o pacote `EntitiesCreator` e os nomes das classes; alterações pequenas.
- Escritas na base de dados só no `EntitiesInteraction`, só com prepared statements, uma transação por entidade.
- Cortar os nomes a 50 caracteres antes de escrever em `Terce` ou `Conta`.
- Manter os títulos das secções do relatório: o runbook e o [catálogo de erros](ERRORS-pt.md) citam-nos. Se um tiver de mudar, atualizar todos os documentos na mesma alteração.
- Quando uma atualização do Sage altera `Terce` ou `Conta`: exportar de novo as duas tabelas no SSMS, apagar a linha `USE`, substituir `src/main/resources/sage-schema.sql`, acrescentar a `DatabaseCheck.USED_COLUMNS` qualquer coluna nova que a ferramenta escreva, compilar e publicar.
- Atualizar `README`, `RUNBOOK`, estes documentos e o `CHANGELOG.md` em conjunto, EN e PT.
- **Nunca correr a ferramenta contra uma base de dados Sage real para testar.** Usar um teste (dry run), ou uma cópia de uma base de dados de empresa.
