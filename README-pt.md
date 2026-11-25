# Sage-Saft-Entities-Creator

> English: [README.md](README.md) · Procedimento passo a passo para utilizadores: [RUNBOOK-pt.md](RUNBOOK-pt.md) · Toda a documentação: [secção 10](#10-documentação) · Glossário: [GLOSSARY-pt.md](docs/GLOSSARY-pt.md)

O Sage-Saft-Entities-Creator prepara uma base de dados do **Sage for Accountants** para a importação de um ficheiro SAF-T. Lê os clientes do ficheiro SAF-T (PT), identifica os que ainda não estão criados como clientes na base de dados da contabilidade e cria-os, cada um com a sua conta de cliente no sítio certo do plano de contas. Depois disso, o SAF-T pode ser importado e cada fatura é lançada na conta do cliente correto.

---

## 1. O problema

Quando um ficheiro SAF-T é importado no Sage for Accountants, cada fatura tem de ser lançada na conta do respetivo cliente. **Se o cliente ainda não existir na base de dados, o programa lança a fatura na conta de cliente genérica.** Depois, alguém tem de abrir cada uma dessas faturas e corrigi-la à mão.

Isto só acontece com clientes que ainda não existem na base de dados da empresa, mas:

- a correção manual é lenta e repetitiva, e tem de ser feita fatura a fatura;
- as contas de cliente têm de seguir a estrutura do plano de contas (um grupo por letra inicial dentro de `21111`, com numeração sequencial), por isso calcular à mão o próximo número livre é fácil de errar;
- um cliente pode já existir como **fornecedor**. Nesse caso a entidade não deve ser duplicada: só precisa de uma conta de cliente.

O Sage for Accountants tem **uma base de dados por cliente, por aplicação e por ano**, e o código do cliente (por exemplo `LEL`) identifica a base de dados. A ferramenta não é usada para todos os clientes: o contabilista decide quando vale a pena preparar assim a importação do SAF-T de um cliente, e corre-a na base de dados desse cliente para o ano em causa.

## 2. A solução proposta

Criar os clientes em falta **antes** de importar o SAF-T. O Sage-Saft-Entities-Creator automatiza esse passo:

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

   Antes do passo 1, a ferramenta verifica que a base de dados é uma base de dados de empresa do Sage onde pode gravar, mostra o cliente e o ano e pede confirmação; uma execução real pergunta também se a cópia de segurança no Sage foi feita.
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
- **Java 21** ou superior (JRE para executar; JDK + Maven para compilar)
- Acesso **SQL Server** à base de dados do cliente no Sage for Accountants
- O plano de contas tem de seguir esta estrutura:
  - existe a conta `21111` (clientes do mercado nacional);
  - dentro dela há uma conta de grupo por letra, com a descrição `Clientes X` (X = uma letra), p. ex. `Clientes A`, `Clientes B`, …; os grupos com outro nome não são usados e aparecem no relatório;
  - as contas de cliente são o número do grupo + 3 dígitos (`001`–`999`).

## 4. Compilação

```powershell
mvn package
```

Não acrescente `clean`: a pasta do projeto é sincronizada pelo OneDrive, que bloqueia ficheiros em `target/`, por isso o `mvn clean` falha.

O `mvn package` corre também os testes unitários (`src/test/java`); a compilação falha se algum falhar.

Gera um jar autónomo (com as dependências incluídas): `target/Sage-Saft-Entities-Creator-<versão>.jar`, em que `<versão>` é a `<version>` do `pom.xml` (p. ex. `Sage-Saft-Entities-Creator-1.0.0.jar`).

Para gerar a documentação do código (Javadoc em HTML, em `target\reports\apidocs\index.html`):

```powershell
powershell -ExecutionPolicy Bypass -File scripts\build-javadoc.ps1
```

O script é necessário porque o plugin de Javadoc falha com a vírgula do caminho OneDrive deste projeto; numa pasta sem vírgula, `mvn javadoc:javadoc` funciona diretamente. Ver [docs/ARCHITECTURE-pt.md](docs/ARCHITECTURE-pt.md#9-referência-do-código-javadoc).

Para gerar o zip da versão (`target\release\Sage-Saft-Entities-Creator-<versão>.zip`: o jar com o nome `Sage-Saft-Entities-Creator.jar`, o `Run.bat` e uma pasta `Documentation` com as subpastas `EN` e `PT`, que têm os documentos para utilizadores em PDF e a página explicativa):

```powershell
powershell -ExecutionPolicy Bypass -File scripts\build-release.ps1
```

Corre o `mvn package` e o `scripts\docs_to_pdf.py`, que imprime os documentos em PDF com o Microsoft Edge (ou o Chrome), incluindo os fluxogramas (desenhados com o Mermaid, por isso precisa de acesso à internet). Precisa do [uv](https://docs.astral.sh/uv/) para correr o script Python. Ver o [RUNBOOK-pt.md](RUNBOOK-pt.md) para lançar uma versão.

## 5. Configuração

O ficheiro de configuração é `%APPDATA%\Sage-Saft-Entities-Creator\config.xml`.

Na **primeira execução**, se o ficheiro não existir, o programa cria um ficheiro de exemplo (uma cópia do `config-example.xml`, incluído no jar) e termina. Edite-o e execute o programa outra vez.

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
        <outputReportFileName>Entities_Report.txt</outputReportFileName>
    </files>
    <database>
        <url>DataBaseURL</url>
        <clientCode>LEL</clientCode>
        <year>2026</year>
        <username>DataBaseAccessUsername</username>
        <!-- Leave empty: the tool asks for the password and saves it here encrypted -->
        <password></password>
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
| `outputReportFileName` | Nome do relatório. Se vazio, `Entities_Report.txt`. Um teste acrescenta `_DryRun` antes da extensão. Se o ficheiro já existir, acrescenta ` (1)`, ` (2)`…. O ficheiro de log fica com o mesmo nome e extensão `.log`. |

### `database`

| Parâmetro | Significado |
|---|---|
| `url` | Servidor SQL Server (e instância/porta), p. ex. `SERVIDOR\SQLEXPRESS` ou `10.0.0.5:1433`. |
| `clientCode` | Código do cliente no Sage, letras e dígitos (p. ex. `LEL`). |
| `year` | Ano, 4 dígitos (p. ex. `2026`). **O código do cliente e o ano escolhem a base de dados**: `<clientCode><year>ACtb`, p. ex. `LEL2026ACtb`. Confirme-os antes de cada execução. |
| `username` | Utilizador SQL Server. |
| `password` | Deixe **vazio** da primeira vez: a ferramenta pede a password (duas vezes), guarda-a cifrada com o DPAPI do Windows (`dpapi:…`) e termina. Execute outra vez para começar. O valor cifrado só funciona para o mesmo utilizador do Windows no mesmo PC. Uma password em texto simples é recusada. |

O antigo parâmetro `<name>` já não é usado: se o `config.xml` ainda o tiver em vez de `<clientCode>` e `<year>`, a ferramenta para e indica-o.

Antes de começar o processamento, a ferramenta testa a ligação e depois verifica a base de dados: as colunas de `Terce` e `Conta` têm de corresponder ao `sage-schema.sql` (uma exportação das duas tabelas feita no SSMS, incluída no jar; só são comparadas as colunas que a ferramenta usa) e a conta `21111` tem de existir. Se algo estiver errado, lista os problemas e para.

Os parâmetros de versões anteriores (`getDataViaSQL`, `insertViaSQL`, `inputEntitiesFilePath`, `inputAccountPlanFilePath`, `skipInputFilesFirstLine`, `outputScriptFilePath`, `outputScriptFileName`) já não são usados. Se ainda estiverem no seu `config.xml`, são ignorados.

## 6. Utilização

1. Exporte o ficheiro SAF-T do cliente e do período.
2. Defina `database/clientCode` e `database/year` com esse cliente e **o ano certo**.
3. Execute:

   ```powershell
   java -jar target\Sage-Saft-Entities-Creator-<versão>.jar
   ```

4. Se `loadFilesFromCfg=false`, escolha o ficheiro SAF-T na janela de seleção.
5. Confirme o cliente, o ano e a base de dados que a ferramenta mostra (e o aviso, se o ano não for o atual), e responda (em inglês):

   ```text
   Is this the right client and year? [y/N]:
   ```

   `y` ou `yes` continua; Enter, `n` ou `no` cancela.
6. Responda à pergunta do teste:

   ```text
   Dry run? Nothing will be written to the database. [Y/n]:
   ```

   Enter, `y` ou `yes` → **teste** (não grava nada). `n` ou `no` → **execução real**, que pergunta depois:

   ```text
   Was a Sage backup of this company made before this run? [y/N]:
   ```

   Só `y` ou `yes` continua; qualquer outra resposta cancela. Se não for possível ler a resposta, as perguntas de confirmação e da cópia de segurança cancelam e a pergunta do teste faz um teste.
7. Leia o resumo na consola e o relatório. Depois de um teste, confirme os números de conta previstos e volte a executar respondendo `n`.
8. Crie à mão os clientes indicados como "manuais".
9. **Importe o ficheiro SAF-T** no Sage for Accountants.

A ferramenta lê e grava sempre na base de dados (SQL). A leitura de exportações CSV e a geração do ficheiro de script foram removidas (risco T4).

## 7. Resultados

### Relatório (`Entities_Report.txt`, execução real)

O nome do ficheiro vem de `outputReportFileName` (por omissão `Entities_Report.txt`); se o ficheiro já existir, acrescenta ` (1)`, ` (2)`…, por isso os relatórios anteriores são mantidos. O relatório tem estas secções, por esta ordem (títulos tal como aparecem no ficheiro, em inglês). Uma secção sem conteúdo mostra `(no data)`.

| Secção | Cada linha | Significado | O que fazer |
|---|---|---|---|
| Entities Created | `NIF : conta : nome` | Entidades novas criadas com a respetiva conta de cliente | Confirmar uma ou duas no Sage |
| Entities NOT Created | `NIF : conta : nome : erro` | A inserção falhou e foi revertida (p. ex. `SQL_ERROR`) | Criar o cliente à mão; ver o erro na consola |
| Entities updated | `NIF : conta : nome` | Entidades existentes (p. ex. fornecedores) a que foi acrescentada conta de cliente | Confirmar uma no Sage |
| Entities NOT Updated | `NIF : conta : nome : erro` | Não foi possível acrescentar a conta de cliente; revertido | Criar a conta à mão; ver a consola |
| Entities To Create External Market & Odd Letters | `NIF : nome` | Clientes novos com NIF PT inválido (inclui estrangeiros), nome começado por número ou letra acentuada, ou grupo de letra cheio | Criar o cliente e a conta à mão |
| Entities To Create Client Accounts Manually | `NIF : nome` | Entidades existentes com NIF inválido, sem grupo de letra correspondente, ou com o grupo da letra cheio | Criar a conta de cliente à mão |
| SAF-T Customers Skipped (missing CustomerTaxID or CompanyName) | `CustomerID : NIF : nome` | Clientes do SAF-T sem NIF ou sem nome; não são tratados | Verificar o SAF-T; criar o cliente à mão se for preciso |
| Account Groups Under 21111 Not Named 'Clientes X' (not used) | `conta : descrição` | Grupos dentro de `21111` cujo nome não é `Clientes X`; não são criadas contas neles | Corrigir o nome do grupo no Sage se for um grupo de letra |

### Relatório do teste (`Entities_Report_DryRun.txt`)

A primeira linha é `DRY RUN - nothing was written to the database` (o resumo na consola começa pela mesma linha). Seguem-se estas secções, por esta ordem (títulos em inglês):

| Secção | Cada linha | Significado |
|---|---|---|
| Entities To Create | `NIF : conta prevista : nome` | Entidades novas que uma execução real criaria, com o número de conta que receberiam |
| Entities To Update (add client account) | `NIF : conta prevista : nome` | Entidades existentes (p. ex. fornecedores) a que uma execução real acrescentaria conta de cliente |
| Entities To Create External Market & Odd Letters | `NIF : nome` | Igual ao relatório da execução real |
| Entities To Create Client Accounts Manually | `NIF : nome` | Igual ao relatório da execução real |
| SAF-T Customers Skipped (missing CustomerTaxID or CompanyName) | `CustomerID : NIF : nome` | Igual ao relatório da execução real |
| Account Groups Under 21111 Not Named 'Clientes X' (not used) | `conta : descrição` | Igual ao relatório da execução real |

O relatório do teste tem um nome próprio (`_DryRun` acrescentado ao nome configurado), por isso nunca substitui o relatório de uma execução real.

### Ficheiro de log

Junto ao relatório, com o mesmo nome e extensão `.log` (p. ex. `Entities_Report.log`). Regista a execução (teste ou real, ficheiro SAF-T, nome do relatório) e todos os erros com o stack trace, incluindo cada inserção ou atualização que falhou.

### O que é gravado na base de dados (execução real)

- **Entidade nova:** `INSERT` em `Terce` (NIF, nome cortado a 50 caracteres, conta de cliente, país `PT`, tipo, indicador de IVA) **e** `INSERT` em `Conta` (conta de movimento de grau 6, com a conta de grupo como conta-mãe). As duas operações correm numa transação por entidade.
- **Entidade existente sem conta de cliente:** `UPDATE Terce SET CConC` **e** `INSERT` em `Conta`, numa só transação.

Se uma entidade falhar, só essa é revertida e aparece no relatório; as restantes não são afetadas.

---

## 8. Riscos

Cada risco tem um **tratamento**:

- **Correção prevista**: uma alteração ao código que está no backlog;
- **Procedimento**: resolvido pela forma como a ferramenta é usada (ver o procedimento);
- **Aceite**: conhecido e aceite, normalmente porque é assim por desenho;
- **Corrigido**: resolvido no código; a linha fica para que o ID e o seu histórico continuem rastreáveis.

As falhas na numeração são riscos removidos após revisão (listados no fim).

### Negócio / dados

| ID | Risco | Impacto | Tratamento |
|---|---|---|---|
| B1 | **Base de dados errada** (cliente ou ano errado: há uma BD por cliente por ano). | Entidades e contas criadas na contabilidade de outro cliente ou de outro ano. **Alto.** | **Corrigido** + **Procedimento:** o nome da base de dados é construído a partir de `<clientCode>` e `<year>`. Antes de começar, a ferramenta verifica que é uma base de dados de empresa do Sage (as colunas de `Terce`/`Conta` e a conta `21111`), mostra o cliente, o ano e a base de dados, avisa quando o ano não é o atual, e pede confirmação. Confirme o cliente e o ano antes de responder. |
| B2 | **Escrita direta na base de dados de produção, sem anular.** | Registos errados têm de ser apagados à mão; a cópia de segurança do Sage é a única forma de voltar atrás. | **Procedimento:** fazer cópia de segurança da empresa no Sage antes de cada execução. **Corrigido:** antes de uma execução real a ferramenta pergunta se a cópia foi feita, e cancela se não tiver sido. |
| B3 | **Outra pessoa cria contas de cliente ao mesmo tempo** (no Sage ou noutra execução). | Números de conta duplicados ou inserções falhadas. | **Procedimento:** mais ninguém mexe no plano de contas dessa empresa durante a execução. |
| B4 | **Grupo da letra cheio (`…999`) ou inexistente** (nomes começados por número ou por letra acentuada como `Á`). | O cliente não é criado e aparece na lista para criação manual. Se o SAF-T for importado mesmo assim, as faturas vão para a conta genérica. | **Aceite** (por desenho): criar os clientes manuais antes de importar o SAF-T. |
| B5 | **Clientes estrangeiros e NIFs PT inválidos** nunca são criados automaticamente. | Igual a B4. | **Aceite** (por desenho): igual a B4. |
| B6 | **O mesmo NIF duas vezes no SAF-T** com nomes diferentes é junto num só; fica o último nome lido. | Cliente criado com o nome errado. | **Aceite:** verificar esses clientes no relatório. |
| B8 | A **correção de maiúsculas** altera o aspeto dos nomes (`ABC LDA` → `Abc Lda`, `S.A.` → `S.a.`). | Nomes que precisam de ser corrigidos depois. | **Aceite:** desligar `correctEntitiesCapitalization` se os nomes exatos forem importantes. |

### Técnicos

| ID | Problema | Impacto | Tratamento |
|---|---|---|---|
| T1 | O nome do relatório definido na configuração é ignorado, e o relatório **substitui** sempre o `Entities_Report.txt`. | O relatório anterior perde-se. | **Corrigido:** é usado o nome configurado (por omissão `Entities_Report.txt`); um teste acrescenta `_DryRun`, por isso nunca substitui o relatório de uma execução real; se o ficheiro já existir, acrescenta ` (1)`, ` (2)`… como faz o Windows. As secções vazias mostram `(no data)`. |
| T2 | **Falha** (`NullPointerException`) quando um cliente do SAF-T que existe em `Terce` tem `CConC = NULL`. **Alto.** | A execução para durante a classificação, antes de gravar o que quer que seja, por isso nada é criado até essa entidade ser corrigida. | **Corrigido:** um `CConC` `NULL` ou vazio conta como "sem conta de cliente", e a entidade recebe uma. |
| T3 | Os clientes do SAF-T são lidos por **posição fixa dos elementos** (5.º = NIF, 7.º = nome). | NIFs/nomes errados se o SAF-T não estiver indentado ou tiver outra ordem de elementos. | **Corrigido:** `CustomerTaxID` e `CompanyName` são lidos pelo nome da tag. Um cliente sem um deles é ignorado e aparece na secção do relatório `SAF-T Customers Skipped (missing CustomerTaxID or CompanyName)`. |
| T5 | A letra de cada grupo dentro de `21111` é obtida do **10.º carácter da sua descrição**. | Um grupo com outra descrição fica com a letra errada ou faz falhar a execução. | **Corrigido:** cada grupo tem de se chamar `Clientes X` (X = uma letra) e a letra é obtida desse nome. Os grupos que não cumprem não são usados e aparecem na secção do relatório `Account Groups Under 21111 Not Named 'Clientes X' (not used)`. |
| T6 | **Sem verificação de `…999`** quando uma entidade existente (p. ex. fornecedor) recebe conta de cliente. **Alto.** | A conta pode ficar no grupo da letra seguinte (`211111999 + 1 = 211112000`). | **Corrigido:** a mesma verificação de `…999` das entidades novas; estas entidades vão para a lista manual. |
| T9 | `SqlController.logger` nunca é inicializado. | Falha se fechar uma ligação der erro (raro). | **Corrigido:** o logger é inicializado; os erros vão para o ficheiro de log (O6). |
| T11 | **Não há testes automáticos.** | Alterações à validação do NIF ou à numeração de contas podem estragar algo sem ninguém notar. | **Corrigido:** testes unitários (JUnit 5) para a validação do NIF, o agrupamento por letra, a numeração, os nomes do relatório, a verificação da estrutura e o tratamento da password; correm com `mvn package`. As leituras e gravações na base de dados não estão cobertas por testes. |

### Segurança

| ID | Risco | Impacto | Tratamento |
|---|---|---|---|
| S1 | A **password da BD está em texto simples** no `config.xml`. | Quem tiver acesso ao perfil do utilizador consegue lê-la. | **Corrigido:** a password é guardada cifrada com o DPAPI do Windows (`dpapi:…`). Com `<password>` vazio, a ferramenta pede-a, guarda-a cifrada e termina. Só o utilizador do Windows e o PC que a guardaram a conseguem decifrar; noutro utilizador ou PC, esvazie-a e defina-a outra vez. |
| S2 | Com `verboseOutput=true` a **password aparece na consola**. | A password pode acabar em capturas de ecrã. | **Corrigido:** a password aparece como `********`. |
| S3 | A ligação usa `Encrypt=False;TrustServerCertificate=True`. | O tráfego para o SQL Server não é cifrado. | **Aceite:** o SQL Server está na rede do escritório; usar a ferramenta só na rede do escritório/VPN. |
| S4 | O utilizador SQL precisa de `INSERT`/`UPDATE` em `Terce` e `Conta`. | Um utilizador com mais permissões do que isso torna os erros mais graves. | **Procedimento:** usar um utilizador dedicado só com as permissões necessárias. |

### Operacionais

| ID | Risco | Impacto | Tratamento |
|---|---|---|---|
| O2 | Precisa de **Java 23**, que não é uma versão de suporte prolongado. | Não arranca em PCs com Java mais antigo. | **Corrigido:** compilado para Java 21 (LTS); corre em Java 21 ou superior. |
| O3 | Depende da **estrutura da base de dados do Sage for Accountants** (`Terce`, `Conta` e as suas colunas). | Uma atualização do Sage pode estragar as inserções. | **Corrigido:** no arranque a ferramenta compara as colunas de `Terce` e `Conta` que usa (nome, tipo, tamanho, nulos) com o `INFORMATION_SCHEMA` da base de dados, usando o `sage-schema.sql` (uma exportação *Script Table as CREATE* das duas tabelas feita no SSMS, incluída no jar), e para com a lista das diferenças. Quando uma atualização do Sage mudar essas colunas, exporte de novo as tabelas, retire a linha `USE [...]` (indica uma base de dados de cliente; a compilação recusa um ficheiro que a tenha), substitua o ficheiro e lance uma nova versão. |
| O4 | **Atualizações do formato SAF-T (PT)** pela Autoridade Tributária. | Uma nova versão do SAF-T pode não ser lida corretamente. | **Procedimento:** quando for anunciada uma nova versão do SAF-T, testar com um ficheiro de exemplo antes de usar a ferramenta. (A forma como o ficheiro é lido está coberta pelo T3.) |
| O5 | **Ordem dos passos**: o SAF-T só deve ser importado **depois** de correr a ferramenta e de criar os clientes manuais. | Se o SAF-T for importado antes, o problema original volta a acontecer. | **Procedimento:** seguir a lista de verificação. |
| O6 | **Não há ficheiro de log**; os erros só aparecem na janela da consola. | Difícil diagnosticar depois de fechar a janela. | **Corrigido:** é gravado junto ao relatório um ficheiro de log com o mesmo nome e extensão `.log`, com os stack traces. |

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
│   ├── DatabaseCheck.java            # Verificação no arranque: colunas de Terce/Conta vs sage-schema.sql, conta 21111
│   ├── EntitiesInteraction.java      # Terce: leitura, inserção, atualização (+ inserção em Conta)
│   └── AccountsInteraction.java      # Conta: leitura das contas 21*
├── FileAccess/
│   ├── Config.java                   # Leitura/criação do config.xml (singleton)
│   ├── LogFile.java                  # Ficheiro de log junto ao relatório
│   └── PasswordProtection.java       # Cifra DPAPI da password da base de dados
└── Processing/
    ├── EntitiesProcessing.java       # Leitura do SAF-T, classificação, validação do NIF, gravação na base de dados
    ├── AccountsProcessing.java       # Plano de contas, grupos por letra, atribuição de números
    └── Reporting.java                # Relatórios (execução real e teste), nome do relatório, resumo na consola
src/main/resources/
├── config-example.xml                # config.xml de exemplo criado na primeira execução (incluído no jar)
└── sage-schema.sql                   # Exportação CREATE TABLE de Terce/Conta feita no SSMS, sem linha USE (incluída no jar)
src/test/java/EntitiesCreator/        # Testes unitários (JUnit 5)
docs/                                 # Arquitetura, guia rápido, relatório de exemplo, mensagens e erros, glossário (EN + PT); páginas HTML em explainer/
scripts/build-javadoc.ps1             # Gera o Javadoc em HTML (contorna a vírgula do caminho OneDrive)
scripts/build-release.ps1             # Gera o zip da versão (jar, Run.bat, documentação para utilizadores em EN e PT)
scripts/docs_to_pdf.py                # Imprime a documentação em PDF (usado pelo build-release.ps1)
CHANGELOG-pt.md                       # Alterações por versão
```

Cada pacote tem um `package-info.java` com a sua descrição Javadoc.

**Dependências:** `mssql-jdbc` (SQL Server), `xercesImpl` (XML), `jna-platform` (DPAPI do Windows). Testes: `junit-jupiter`.

---

## 10. Documentação

| Documento | Para | O que cobre |
|---|---|---|
| [README-pt.md](README-pt.md) (este ficheiro) | todos | Problema, solução, configuração, resultados, riscos |
| [RUNBOOK-pt.md](RUNBOOK-pt.md) | operadores, IT | Procedimento completo para cada importação de SAF-T, resolução de problemas |
| [docs/QUICKSTART-pt.md](docs/QUICKSTART-pt.md) | operadores | Uma página para imprimir: configuração e a lista de verificação de cada importação |
| [docs/SAMPLE-REPORT-pt.md](docs/SAMPLE-REPORT-pt.md) | operadores | Um relatório de teste e um de execução real explicados linha a linha |
| [docs/explainer/](docs/explainer/sage-saft-entities-creator-explainer-pt.html) | operadores, contabilistas | Página explicativa visual (abrir num browser): a execução, o percurso de um cliente na decisão, a numeração, as verificações, o relatório. Um ficheiro HTML por língua (`-en`, `-pt`) |
| [docs/ERRORS-pt.md](docs/ERRORS-pt.md) | operadores, IT | Todas as mensagens da consola e linhas do relatório: significado, o que fazer, quem |
| [docs/GLOSSARY-pt.md](docs/GLOSSARY-pt.md) | todos | Os termos usados: Sage, SAF-T, a ferramenta, e os nomes da base de dados como `Terce` |
| [docs/ARCHITECTURE-pt.md](docs/ARCHITECTURE-pt.md) | programadores | Pacotes, fluxo da execução, classificação, numeração, gravações, testes, regras para alterações |
| Javadoc (`scripts\build-javadoc.ps1`) | programadores | Todas as classes e métodos (em inglês) |
| [CHANGELOG-pt.md](CHANGELOG-pt.md) | todos | O que mudou em cada versão, e o que fazer ao atualizar |

Cada documento tem uma versão em inglês (sem `-pt`). O zip da versão tem os documentos para utilizadores em `Documentation\EN` (em inglês) e `Documentation\PT`: LEIA-ME, MANUAL-DE-OPERACAO, GUIA-RAPIDO, COMO-LER-O-RELATORIO, MENSAGENS-E-ERROS e GLOSSARIO em PDF, e a página explicativa COMO-FUNCIONA.html.
