# EntitiesCreator

> English: [README.md](README.md) · Procedimento passo a passo para utilizadores: [RUNBOOK-pt.md](RUNBOOK-pt.md)

O EntitiesCreator prepara uma base de dados do **Sage for Accountants** para a importação de um ficheiro SAF-T. Lê os clientes do ficheiro SAF-T (PT), identifica os que ainda não estão criados como clientes na base de dados da contabilidade e cria-os, cada um com a sua conta de cliente no sítio certo do plano de contas. Depois disso, o SAF-T pode ser importado e cada fatura é lançada na conta do cliente correto.

---

## 1. O problema

Quando um ficheiro SAF-T é importado no Sage for Accountants, cada fatura tem de ser lançada na conta do respetivo cliente. **Se o cliente ainda não existir na base de dados, o programa lança a fatura na conta de cliente genérica.** Depois, alguém tem de abrir cada uma dessas faturas e corrigi-la à mão.

Isto só acontece com clientes que ainda não existem na base de dados da empresa, mas:

- a correção manual é lenta e repetitiva, e tem de ser feita fatura a fatura;
- as contas de cliente têm de seguir a estrutura do plano de contas (um grupo por letra inicial dentro de `21111`, com numeração sequencial), por isso calcular à mão o próximo número livre é fácil de errar;
- um cliente pode já existir como **fornecedor**. Nesse caso a entidade não deve ser duplicada: só precisa de uma conta de cliente.

O Sage for Accountants tem **uma base de dados por cliente, por aplicação e por ano**, e o código do cliente (por exemplo `LEL`) identifica a base de dados. A ferramenta não é usada para todos os clientes: o contabilista decide quando vale a pena preparar assim a importação do SAF-T de um cliente, e corre-a na base de dados desse cliente para o ano em causa.

## 2. A solução proposta

Criar os clientes em falta **antes** de importar o SAF-T. O EntitiesCreator automatiza esse passo:

1. **Lê o ficheiro SAF-T** e recolhe todos os `Customer` (NIF e nome).
2. **Carrega as entidades existentes** (tabela `Terce`) e as **contas de cliente** (`21…` na tabela `Conta`) diretamente da base de dados.
3. **Classifica cada cliente do SAF-T:**

   | Situação | NIF PT válido | Ação |
   |---|---|---|
   | A entidade não existe | Sim | Cria a **entidade** e depois a **conta de cliente** |
   | A entidade existe (p. ex. como fornecedor) sem conta de cliente | Sim | Cria só a **conta de cliente** e associa-a à entidade |
   | A entidade existe e já tem conta de cliente | — | Nada a fazer |
   | NIF PT inválido (inclui **clientes estrangeiros**) | Não | Não é criado; aparece no relatório para criação **manual** |
   | O nome começa por uma letra sem grupo de contas, ou o grupo dessa letra está cheio (`…999`) | Sim | Não é criado; aparece no relatório para criação **manual** |

4. **Atribui o número de conta.** A primeira letra do nome do cliente escolhe o grupo dessa letra dentro de `21111` (p. ex. o grupo com a descrição `Clientes A`). A nova conta é a última conta do grupo + 1, ou `<grupo>001` se o grupo estiver vazio.
5. **Grava o resultado** diretamente na base de dados ou, num **teste (dry run)**, não grava nada e apenas mostra o plano no relatório (a ferramenta pergunta ao arrancar).
6. **Gera um relatório final** com o que foi criado, o que falhou e o que tem de ser feito à mão.

Depois, importa-se o ficheiro SAF-T no Sage for Accountants como habitualmente.

### Processo geral

```mermaid
flowchart LR
    S[Ficheiro SAF-T] --> R[Ler clientes]
    DB[(BD Sage<br/>Terce + Conta)] --> L[Carregar entidades<br/>e contas 21]
    R --> C[Classificar cada cliente]
    L --> C
    C --> N[Atribuir números de conta]
    N --> W[Gravar entidades e<br/>contas na BD]
    W --> REP[Relatório]
    REP --> MAN[Contabilista cria<br/>clientes manuais no Sage]
    MAN --> IMP[Contabilista importa<br/>o SAF-T no Sage]
```

### Decisão para cada cliente

```mermaid
flowchart TD
    A[Cliente do SAF-T] --> B{Existe em Terce?}
    B -- Não --> C{NIF PT válido?}
    C -- Não --> M[Relatório: criar manualmente]
    C -- Sim --> D{Grupo da letra existe e abaixo de 999?}
    D -- Não --> M
    D -- Sim --> E[Cria entidade + conta de cliente]
    B -- Sim --> F{Tem conta de cliente?}
    F -- Sim --> Z[Nada a fazer]
    F -- Não --> G{NIF PT válido?}
    G -- Não --> M
    G -- Sim --> H{Grupo da letra existe?}
    H -- Não --> M
    H -- Sim --> I[Cria só a conta de cliente]
```

### Validação do NIF

Um NIF é aceite quando tem exatamente 9 dígitos e o dígito de controlo (módulo 11) está correto. Tudo o resto, incluindo números de IVA estrangeiros, é tratado como "NIF PT inválido". As entidades com NIF começado por `5`–`9` são criadas como coletivas (empresas: `TTer='C'`, com IVA); as restantes como singulares (`TTer='S'`).

**Consumidor Final.** O NIF genérico de consumidor final `999999990` passa na validação do dígito de controlo. Já existe nas bases de dados com a sua conta de cliente (`…040`), por isso a ferramenta ignora-o. Numa base de dados onde ainda não exista, seria criado como qualquer outro cliente.

---

## 3. Requisitos

- **Windows** (a configuração fica em `%APPDATA%`)
- **Java 23** ou superior (JRE para executar; JDK + Maven para compilar)
- Acesso **SQL Server** à base de dados do cliente no Sage for Accountants
- O plano de contas tem de seguir esta estrutura:
  - existe a conta `21111` (clientes do mercado nacional);
  - dentro dela há uma conta de grupo por letra, cuja descrição tem a letra na 10.ª posição, p. ex. `Clientes A`, `Clientes B`, …;
  - as contas de cliente são o número do grupo + 3 dígitos (`001`–`999`).

## 4. Compilação

```powershell
mvn package
```

Não acrescente `clean`: a pasta do projeto é sincronizada pelo OneDrive, que bloqueia ficheiros em `target/`, por isso o `mvn clean` falha.

Gera um jar autónomo (com as dependências incluídas): `target/EntitiesCreator-<versão>.jar`, em que `<versão>` é a `<version>` do `pom.xml` (p. ex. `EntitiesCreator-1.0.0.jar`).

## 5. Configuração

O ficheiro de configuração é `%APPDATA%\EntitiesCreator\config.xml`.

Na **primeira execução**, se o ficheiro não existir, o programa cria um ficheiro de exemplo e termina. Edite-o e execute o programa outra vez.

```xml
<?xml version="1.1" encoding="UTF-8"?>
<root>
    <program>
        <correctEntitiesCapitalization>true</correctEntitiesCapitalization>
        <verboseOutput>false</verboseOutput>
        <loadFilesFromCfg>false</loadFilesFromCfg>
    </program>
    <files>
        <inputSaftFilePath>src/Files/saft.xml</inputSaftFilePath>
        <outputReportFilePath>src/Files/</outputReportFilePath>
        <outputReportFileName>Entities_report.txt</outputReportFileName>
    </files>
    <database>
        <url>DataBaseURL</url>
        <name>DataBaseName</name>
        <username>DataBaseAccessUsername</username>
        <password>DataBaseAccessPassword</password>
    </database>
</root>
```

### `program`

| Parâmetro | Significado |
|---|---|
| `correctEntitiesCapitalization` | Converte os nomes para maiúsculas iniciais (p. ex. `JOÃO SILVA LDA` → `João Silva Lda`). Também renomeia o cliente "Consumidor Final" do SAF-T para `Consumidor Final - <NIF>`. |
| `verboseOutput` | Mostra na consola a configuração e todas as entidades lidas. |
| `loadFilesFromCfg` | `true`: usa o caminho do SAF-T indicado em `<files>`. `false`: pede o ficheiro SAF-T numa janela de seleção. |

### `files`

| Parâmetro | Significado |
|---|---|
| `inputSaftFilePath` | Ficheiro SAF-T (PT) em XML. |
| `outputReportFilePath` | Pasta do relatório. Se vazio, usa a pasta do SAF-T. É criada se não existir. |
| `outputReportFileName` | ⚠️ Atualmente **ignorado**: são sempre usados os nomes por omissão `Entities_Report.txt` (execução real) e `Entities_Report_DryRun.txt` (teste) (ver risco T1). |

### `database`

| Parâmetro | Significado |
|---|---|
| `url` | Servidor SQL Server (e instância/porta), p. ex. `SERVIDOR\SQLEXPRESS` ou `10.0.0.5:1433`. |
| `name` | Nome da base de dados. **É isto que escolhe o cliente e o ano.** Confirme-o antes de cada execução. |
| `username` / `password` | Utilizador SQL Server. |

A ligação é testada antes de começar o processamento.

Os parâmetros de versões anteriores (`getDataViaSQL`, `insertViaSQL`, `inputEntitiesFilePath`, `inputAccountPlanFilePath`, `skipInputFilesFirstLine`, `outputScriptFilePath`, `outputScriptFileName`) já não são usados. Se ainda estiverem no seu `config.xml`, são ignorados.

## 6. Utilização

1. Exporte o ficheiro SAF-T do cliente e do período.
2. Defina `database/name` com a base de dados desse cliente **para o ano certo**.
3. Execute:

   ```powershell
   java -jar target\EntitiesCreator-<versão>.jar
   ```

4. Se `loadFilesFromCfg=false`, escolha o ficheiro SAF-T na janela de seleção.
5. Responda à pergunta inicial (em inglês):

   ```text
   Dry run? Nothing will be written to the database. [Y/n]:
   ```

   Enter, `y` ou `yes` → **teste** (não grava nada). `n` ou `no` → **execução real**. Se não for possível ler a resposta, a ferramenta faz um teste.
6. Leia o resumo na consola e o relatório. Depois de um teste, confirme os números de conta previstos e volte a executar respondendo `n`.
7. Crie à mão os clientes indicados como "manuais".
8. **Importe o ficheiro SAF-T** no Sage for Accountants.

A ferramenta lê e grava sempre na base de dados (SQL). A leitura de exportações CSV e a geração do ficheiro de script foram removidas (risco T4).

## 7. Resultados

### Relatório (`Entities_Report.txt`, execução real)

O relatório tem estas secções, por esta ordem (títulos tal como aparecem no ficheiro, em inglês):

| Secção | Cada linha | Significado | O que fazer |
|---|---|---|---|
| Entities Created | `NIF : conta : nome` | Entidades novas criadas com a respetiva conta de cliente | Confirmar uma ou duas no Sage |
| Entities NOT Created | `NIF : conta : nome : erro` | A inserção falhou e foi revertida (p. ex. `SQL_ERROR`) | Criar o cliente à mão; ver o erro na consola |
| Entities updated | `NIF : conta : nome` | Entidades existentes (p. ex. fornecedores) a que foi acrescentada conta de cliente | Confirmar uma no Sage |
| Entities NOT Updated | `NIF : conta : nome : erro` | Não foi possível acrescentar a conta de cliente; revertido | Criar a conta à mão; ver a consola |
| Entities To Create External Market & Odd Letters | `NIF : nome` | Clientes novos com NIF PT inválido (inclui estrangeiros), nome começado por número ou letra acentuada, ou grupo de letra cheio | Criar o cliente e a conta à mão |
| Entities To Create Client Accounts Manually | `NIF : nome` | Entidades existentes com NIF inválido ou sem grupo de letra correspondente | Criar a conta de cliente à mão |

### Relatório do teste (`Entities_Report_DryRun.txt`)

A primeira linha é `DRY RUN - nothing was written to the database` (o resumo na consola começa pela mesma linha). Seguem-se estas secções, por esta ordem (títulos em inglês):

| Secção | Cada linha | Significado |
|---|---|---|
| Entities To Create | `NIF : conta prevista : nome` | Entidades novas que uma execução real criaria, com o número de conta que receberiam |
| Entities To Update (add client account) | `NIF : conta prevista : nome` | Entidades existentes (p. ex. fornecedores) a que uma execução real acrescentaria conta de cliente |
| Entities To Create External Market & Odd Letters | `NIF : nome` | Igual ao relatório da execução real |
| Entities To Create Client Accounts Manually | `NIF : nome` | Igual ao relatório da execução real |

O relatório do teste tem um nome próprio, por isso nunca substitui o relatório de uma execução real.

### O que é gravado na base de dados (execução real)

- **Entidade nova:** `INSERT` em `Terce` (NIF, nome cortado a 50 caracteres, conta de cliente, país `PT`, tipo, indicador de IVA) **e** `INSERT` em `Conta` (conta de movimento de grau 6, com a conta de grupo como conta-mãe). As duas operações correm numa transação por entidade.
- **Entidade existente sem conta de cliente:** `UPDATE Terce SET CConC` **e** `INSERT` em `Conta`, numa só transação.

Se uma entidade falhar, só essa é revertida e aparece no relatório; as restantes não são afetadas.

---

## 8. Riscos

Cada risco tem um **tratamento**:

- **Correção prevista**: uma alteração ao código que está no backlog;
- **Procedimento**: resolvido pela forma como a ferramenta é usada (ver o procedimento);
- **Aceite**: conhecido e aceite, normalmente porque é assim por desenho.

As falhas na numeração são riscos removidos após revisão (listados no fim).

### Negócio / dados

| ID | Risco | Impacto | Tratamento |
|---|---|---|---|
| B1 | **Base de dados errada** (cliente ou ano errado: há uma BD por cliente por ano). | Entidades e contas criadas na contabilidade de outro cliente ou de outro ano. **Alto.** | **Procedimento** hoje: confirmar `database/name` antes de cada execução. **Correção prevista:** parâmetros separados para código do cliente e ano, verificação da validade da base de dados, aviso quando o ano não é o atual, e confirmação do cliente e do ano antes de começar. |
| B2 | **Escrita direta na base de dados de produção, sem anular.** | Registos errados têm de ser apagados à mão; a cópia de segurança do Sage é a única forma de voltar atrás. | **Procedimento:** fazer cópia de segurança da empresa no Sage antes de cada execução. **Correção prevista:** a ferramenta pergunta se a cópia foi feita, e cancela se não tiver sido. |
| B3 | **Outra pessoa cria contas de cliente ao mesmo tempo** (no Sage ou noutra execução). | Números de conta duplicados ou inserções falhadas. | **Procedimento:** mais ninguém mexe no plano de contas dessa empresa durante a execução. |
| B4 | **Grupo da letra cheio (`…999`) ou inexistente** (nomes começados por número ou por letra acentuada como `Á`). | O cliente não é criado e aparece na lista para criação manual. Se o SAF-T for importado mesmo assim, as faturas vão para a conta genérica. | **Aceite** (por desenho): criar os clientes manuais antes de importar o SAF-T. |
| B5 | **Clientes estrangeiros e NIFs PT inválidos** nunca são criados automaticamente. | Igual a B4. | **Aceite** (por desenho): igual a B4. |
| B6 | **O mesmo NIF duas vezes no SAF-T** com nomes diferentes é junto num só; fica o último nome lido. | Cliente criado com o nome errado. | **Aceite:** verificar esses clientes no relatório. |
| B8 | A **correção de maiúsculas** altera o aspeto dos nomes (`ABC LDA` → `Abc Lda`, `S.A.` → `S.a.`). | Nomes que precisam de ser corrigidos depois. | **Aceite:** desligar `correctEntitiesCapitalization` se os nomes exatos forem importantes. |

### Técnicos

| ID | Problema | Impacto | Tratamento |
|---|---|---|---|
| T1 | O nome do relatório definido na configuração é ignorado, e o relatório **substitui** sempre o `Entities_Report.txt`. | O relatório anterior perde-se. | **Correção prevista:** usar o nome configurado; se o ficheiro já existir, acrescentar ` (1)`, ` (2)`… como faz o Windows. As secções vazias passam também a mostrar uma linha "sem dados". Até lá, mudar o nome do relatório depois de cada execução. |
| T2 | **Falha** (`NullPointerException`) quando um cliente do SAF-T que existe em `Terce` tem `CConC = NULL`. **Alto.** | A execução para durante a classificação, antes de gravar o que quer que seja, por isso nada é criado até essa entidade ser corrigida. | **Correção prevista:** tratar `NULL` como "sem conta de cliente". Alternativa: definir a conta de cliente no Sage. |
| T3 | Os clientes do SAF-T são lidos por **posição fixa dos elementos** (5.º = NIF, 7.º = nome). | NIFs/nomes errados se o SAF-T não estiver indentado ou tiver outra ordem de elementos. | **Correção prevista:** ler `CustomerTaxID` e `CompanyName` pelo nome da tag. |
| T5 | A letra de cada grupo dentro de `21111` é obtida do **10.º carácter da sua descrição**. | Um grupo com outra descrição fica com a letra errada ou faz falhar a execução. | **Correção prevista:** verificar que cada grupo se chama `Clientes X` (X = uma letra), obter a letra daí, e indicar no relatório os grupos que não cumprem em vez de falhar. |
| T6 | **Sem verificação de `…999`** quando uma entidade existente (p. ex. fornecedor) recebe conta de cliente. **Alto.** | A conta pode ficar no grupo da letra seguinte (`211111999 + 1 = 211112000`). | **Correção prevista:** aplicar a mesma verificação das entidades novas e enviá-las para a lista manual. Até lá, verificar a secção "Entities updated". |
| T9 | `SqlController.logger` nunca é inicializado. | Falha se fechar uma ligação der erro (raro). | **Correção prevista**, juntamente com o ficheiro de log (O6). |
| T11 | **Não há testes automáticos.** | Alterações à validação do NIF ou à numeração de contas podem estragar algo sem ninguém notar. | **Correção prevista:** testes unitários para validação do NIF, agrupamento por letra e numeração, feitos com as alterações do backlog. |

### Segurança

| ID | Risco | Impacto | Tratamento |
|---|---|---|---|
| S1 | A **password da BD está em texto simples** no `config.xml`. | Quem tiver acesso ao perfil do utilizador consegue lê-la. | **Correção prevista:** autenticação integrada do Windows, ou password cifrada com o DPAPI do Windows. |
| S2 | Com `verboseOutput=true` a **password aparece na consola**. | A password pode acabar em capturas de ecrã. | **Correção prevista:** ocultá-la como `****`. Até lá, manter `verboseOutput` a `false`. |
| S3 | A ligação usa `Encrypt=False;TrustServerCertificate=True`. | O tráfego para o SQL Server não é cifrado. | **Aceite:** o SQL Server está na rede do escritório; usar a ferramenta só na rede do escritório/VPN. |
| S4 | O utilizador SQL precisa de `INSERT`/`UPDATE` em `Terce` e `Conta`. | Um utilizador com mais permissões do que isso torna os erros mais graves. | **Procedimento:** usar um utilizador dedicado só com as permissões necessárias. |

### Operacionais

| ID | Risco | Impacto | Tratamento |
|---|---|---|---|
| O2 | Precisa de **Java 23**, que não é uma versão de suporte prolongado. | Não arranca em PCs com Java mais antigo. | **Correção prevista:** compilar para Java 21 (LTS), ou incluir um runtime com `jpackage`. |
| O3 | Depende da **estrutura da base de dados do Sage for Accountants** (`Terce`, `Conta` e as suas colunas). | Uma atualização do Sage pode estragar as inserções. | **Correção prevista:** no arranque, comparar as colunas essenciais de `Terce` e `Conta` (nome, tipo, tamanho) com o `INFORMATION_SCHEMA` da base de dados, e parar com uma mensagem clara se forem diferentes. Até lá, depois de uma atualização do Sage, testar primeiro numa cópia de uma base de dados. |
| O4 | **Atualizações do formato SAF-T (PT)** pela Autoridade Tributária. | Uma nova versão do SAF-T pode não ser lida corretamente. | **Procedimento:** quando for anunciada uma nova versão do SAF-T, testar com um ficheiro de exemplo antes de usar a ferramenta. (A forma como o ficheiro é lido está coberta pelo T3.) |
| O5 | **Ordem dos passos**: o SAF-T só deve ser importado **depois** de correr a ferramenta e de criar os clientes manuais. | Se o SAF-T for importado antes, o problema original volta a acontecer. | **Procedimento:** seguir a lista de verificação. |
| O6 | **Não há ficheiro de log**; os erros só aparecem na janela da consola. | Difícil diagnosticar depois de fechar a janela. | **Correção prevista:** gravar um ficheiro de log junto ao relatório, com os stack traces. Até lá, copiar o texto da consola antes de a fechar. |

### Removidos após revisão

- **B7, Consumidor Final:** não é um risco (ver a nota na secção 2).
- **T4, modo CSV/script incompleto** (e T7, T8, T10, juntos nele): resolvido com a remoção do modo CSV/script; a ferramenta passa a ser só SQL, com um teste (dry run) em vez da antiga pré-visualização.
- **O1, só Windows:** o Sage for Accountants também só funciona em Windows; passou para os Requisitos.

---

## 9. Estrutura do projeto

```text
src/main/java/EntitiesCreator/
├── Main.java                         # Ponto de entrada: configuração, seleção de ficheiros, validação, pergunta do teste, processamento
├── Classes/
│   ├── Account.java                  # Nó da árvore do plano de contas
│   ├── EntityClass.java              # Entidade (NIF, nome, conta de cliente)
│   └── OpResult.java                 # Resultado de uma operação (SUCCESS, SQL_ERROR, ...)
├── DataBaseAccess/
│   ├── SqlController.java            # Ligação JDBC ao SQL Server
│   ├── EntitiesInteraction.java      # Terce: leitura, inserção, atualização (+ inserção em Conta)
│   └── AccountsInteraction.java      # Conta: leitura das contas 21*
├── FileAccess/
│   └── Config.java                   # Leitura/criação do config.xml (singleton)
└── Processing/
    ├── EntitiesProcessing.java       # Leitura do SAF-T, classificação, validação do NIF, gravação na base de dados
    ├── AccountsProcessing.java       # Plano de contas, grupos por letra, atribuição de números
    └── Reporting.java                # Relatórios (execução real e teste) e resumo na consola
```

**Dependências:** `mssql-jdbc` (SQL Server), `xercesImpl` (XML).
