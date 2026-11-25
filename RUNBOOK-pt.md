# Sage-Saft-Entities-Creator: Manual de Operação

> English: [RUNBOOK.md](RUNBOOK.md) · Documentação técnica: [README-pt.md](README-pt.md) · Versão numa página: [QUICKSTART-pt.md](docs/QUICKSTART-pt.md) · Relatório explicado: [SAMPLE-REPORT-pt.md](docs/SAMPLE-REPORT-pt.md) · Todas as mensagens: [ERRORS-pt.md](docs/ERRORS-pt.md) · Glossário: [GLOSSARY-pt.md](docs/GLOSSARY-pt.md)

Este manual é para quem **executa** o Sage-Saft-Entities-Creator antes de importar um SAF-T no Sage for Accountants. As partes 1–4 são instruções passo a passo em linguagem simples. A parte 5 é a resolução de problemas técnicos, para a equipa de IT/desenvolvimento.

---

## 1. O problema

Quando um ficheiro SAF-T é importado no Sage for Accountants, cada fatura é lançada na conta do respetivo cliente. **Se o cliente ainda não existir na base de dados da empresa, o Sage lança a fatura na conta de cliente genérica.** Depois, cada uma dessas faturas tem de ser aberta e corrigida à mão.

Isto só acontece com clientes novos, mas é lento, repetitivo e dá azo a erros:

- as correções são feitas fatura a fatura;
- cada nova conta de cliente tem de ficar no sítio certo do plano de contas (o grupo da letra dentro de `21111`, com o próximo número livre);
- um cliente pode já existir como **fornecedor**, e não pode ser criado em duplicado.

O Sage tem **uma base de dados por cliente e por ano**. O código do cliente (p. ex. `LEL`) identifica a base de dados. A ferramenta não é usada para todos os clientes: o contabilista decide quando vale a pena preparar assim a importação do SAF-T de um cliente.

## 2. A solução

**Criar primeiro os clientes em falta e só depois importar o SAF-T.** O Sage-Saft-Entities-Creator faz a primeira parte:

| O cliente do SAF-T… | O que a ferramenta faz |
|---|---|
| não existe no Sage | Cria o **cliente** e depois a **conta de cliente** |
| existe como fornecedor mas não tem conta de cliente | Cria só a **conta de cliente** |
| já tem conta de cliente | Nada |
| tem NIF português inválido (inclui **clientes estrangeiros**) | Nada; aparece no relatório: **criar à mão** |
| tem nome começado por número, por letra acentuada, ou por uma letra cujo grupo está cheio | Nada; aparece no relatório: **criar à mão** |

Cada conta de cliente é criada no grupo da primeira letra do nome do cliente (p. ex. `Clientes A`), com o próximo número livre. No fim, a ferramenta grava um **relatório** com o que criou e o que ainda tem de ser feito à mão.

> O **Consumidor Final** (NIF `999999990`) já existe nas bases de dados com a sua conta de cliente (`…040`), por isso a ferramenta não lhe mexe.

---

## 3. Antes de começar (configuração inicial, uma só vez)

Cada PC precisa de:

- **Java 21** ou superior, disponível na linha de comandos (`java -version` numa Linha de Comandos mostra a versão);
- uma pasta com **`Sage-Saft-Entities-Creator.jar`** e **`Run.bat`**;
- o ficheiro de configuração **`%APPDATA%\Sage-Saft-Entities-Creator\config.xml`**.

Se o `config.xml` não existir, faça duplo clique no `Run.bat` uma vez. A ferramenta cria um ficheiro de exemplo, mostra uma mensagem a avisar e termina. Peça à equipa de IT/desenvolvimento para o preencher, ou preencha-o com estes valores:

| Parâmetro | Valor para uso normal |
|---|---|
| `correctEntitiesCapitalization` | `true` (converte `JOÃO SILVA LDA` em `João Silva Lda`) |
| `verboseOutput` | `false` |
| `loadFilesFromCfg` | `false` (escolhe o SAF-T numa janela) |
| `outputReportFilePath` | deixar vazio para gravar o relatório junto ao SAF-T |
| `database/url` | o endereço do SQL Server (fornecido pelo IT) |
| `database/clientCode` | o **código do cliente** (p. ex. `LEL`): muda para cada cliente (ver passo 2 abaixo) |
| `database/year` | o **ano** (p. ex. `2026`): com o código do cliente, escolhe a base de dados |
| `database/username` | utilizador SQL (fornecido pelo IT) |
| `database/password` | deixar **vazio** (ver abaixo) |

**Definir a password.** Com `<password>` vazio, faça duplo clique no `Run.bat`: a ferramenta pede a password da base de dados duas vezes (não aparece nada enquanto escreve), guarda-a **cifrada** no `config.xml` e termina. A partir daí arranca normalmente. A password guardada só funciona para **o seu utilizador do Windows neste PC**: noutro PC ou utilizador, esvazie o `<password>` e defina-a outra vez. Se a password SQL mudar, faça o mesmo.

Um `config.xml` mais antigo pode ainda ter `getDataViaSQL`, `insertViaSQL` e outros parâmetros de ficheiros. Já não são usados e podem ficar ou ser apagados.

> Para abrir a pasta, carregue em `Win + R`, escreva `%APPDATA%\Sage-Saft-Entities-Creator` e carregue em Enter. Edite o `config.xml` com o Bloco de Notas.

---

## 4. Procedimento: em cada importação de SAF-T

### Lista de verificação

- [ ] 1. SAF-T exportado e guardado numa pasta
- [ ] 2. `config.xml` tem o **código do cliente e o ano certos**
- [ ] 3. **Cópia de segurança** da empresa feita no Sage
- [ ] 4. Mais ninguém está a mexer no plano de contas dessa empresa
- [ ] 5. Teste (dry run) feito; números de conta previstos verificados
- [ ] 6. Execução real feita, sem erros
- [ ] 7. Relatório verificado; clientes manuais criados no Sage
- [ ] 8. SAF-T importado no Sage
- [ ] 9. Conta de cliente genérica verificada

### Passo a passo

1. **Obtenha o ficheiro SAF-T** do cliente e do período, e guarde-o numa pasta, p. ex. `…\LEL\2026\SAFT\`. O relatório fica gravado nessa mesma pasta.

2. **Aponte a ferramenta para a base de dados certa.** Abra `%APPDATA%\Sage-Saft-Entities-Creator\config.xml` e, dentro de `<database>`, altere o `<clientCode>` para **este cliente** e o `<year>` para **este ano**. Grave o ficheiro.
   > ⚠️ Este é o passo mais importante. Com a base de dados errada, os clientes são criados na contabilidade de outro cliente ou de outro ano.

3. **Faça uma cópia de segurança da empresa no Sage for Accountants.** A ferramenta grava diretamente na base de dados e não há "anular". Uma execução real pergunta se a fez e não começa se responder que não.

4. **Garanta que mais ninguém está a criar clientes ou contas** nessa empresa enquanto a ferramenta corre.

5. **Faça primeiro um teste (dry run).** Faça duplo clique no `Run.bat`.
   1. Na janela que abre, escolha o ficheiro SAF-T `.xml`.
   2. A ferramenta verifica a base de dados e mostra `Client:`, `Year:` e `Database:`. Se mostrar também `WARNING: the database year … is not the current year …`, confirme que é mesmo esse o ano pretendido. Se o cliente e o ano estiverem certos, escreva **`y`** e carregue em Enter em `Is this the right client and year? [y/N]:`. Caso contrário, carregue em Enter para cancelar e corrija o passo 2.
   3. A consola pergunta `Dry run? Nothing will be written to the database. [Y/n]:`. Carregue em **Enter**. Nada é gravado na base de dados.
   4. Espere que a consola termine. Acaba com `Successfully wrote dry-run report file: …`, um resumo que começa por `DRY RUN - nothing was written to the database` e `Prima qualquer tecla para continuar…`.
   5. Abra o relatório do teste na pasta do SAF-T: `Entities_Report_DryRun.txt` (ou `Entities_Report_DryRun (1).txt`, `(2)`… se fez mais do que um teste; a consola mostra o nome exato a seguir a `Report file:`). Verifique os números de conta previstos em **Entities To Create** e **Entities To Update (add client account)**: cada um deve estar no grupo de letra certo e seguir a última conta existente.
   6. Se algo parecer errado, ou aparecer um erro, **pare**: não faça a execução real nem importe o SAF-T. Vá a [Resolução de problemas](#5-resolução-de-problemas-equipa-de-itdesenvolvimento).

6. **Faça a execução real.** Faça outra vez duplo clique no `Run.bat`, escolha o mesmo SAF-T, confirme o cliente e o ano com **`y`** e, desta vez, responda à pergunta do teste com **`n`**.
   1. A consola pergunta `Was a Sage backup of this company made before this run? [y/N]:`. Escreva **`y`** só se fez a cópia de segurança no passo 3; qualquer outra resposta cancela a execução.
   2. Espere que a consola termine. Acaba com `Successfully wrote SQL report file: …`, um resumo e `Prima qualquer tecla para continuar…`.
   3. Se aparecer um erro, **não importe o SAF-T**: vá a [Resolução de problemas](#5-resolução-de-problemas-equipa-de-itdesenvolvimento).

7. **Leia o relatório.** Abra o relatório na pasta do SAF-T: `Entities_Report.txt`, ou `Entities_Report (1).txt`, `(2)`… quando já lá estão relatórios anteriores (a consola mostra o nome). Tem estas secções; uma secção vazia mostra `(no data)`:

   | Secção | O que significa | O que fazer |
   |---|---|---|
   | **Entities Created** | Clientes novos criados com a sua conta (`NIF : conta : nome`) | Confirmar um ou dois no Sage |
   | **Entities NOT Created** | Um erro na base de dados impediu a criação deste cliente | Criá-lo à mão e avisar o IT/desenvolvimento |
   | **Entities updated** | Entidades existentes (p. ex. fornecedores) a que foi acrescentada conta de cliente | Confirmar uma no Sage |
   | **Entities NOT Updated** | Um erro na base de dados impediu que a conta de cliente fosse acrescentada | Criar a conta à mão e avisar o IT/desenvolvimento |
   | **Entities To Create External Market & Odd Letters** | Clientes estrangeiros, NIFs inválidos, nomes começados por números ou letras acentuadas, ou grupos de letra cheios | **Criar à mão** no Sage |
   | **Entities To Create Client Accounts Manually** | Entidades existentes com NIF inválido, sem grupo de letra, ou com o grupo da letra cheio | **Criar a conta de cliente à mão** |
   | **SAF-T Customers Skipped (missing CustomerTaxID or CompanyName)** | Clientes do SAF-T sem NIF ou sem nome | Verificar o SAF-T; criar o cliente à mão se for preciso |
   | **Account Groups Under 21111 Not Named 'Clientes X' (not used)** | Grupos dentro de `21111` que a ferramenta não usou, porque o nome não é `Clientes X` | Se for um grupo de letra, corrigir o nome no Sage e executar outra vez |

   > Um exemplo dos dois relatórios, com o que verificar em cada linha, está em [SAMPLE-REPORT-pt.md](docs/SAMPLE-REPORT-pt.md).
   >
   > Os relatórios anteriores nunca são substituídos: um relatório novo fica com ` (1)`, ` (2)`… acrescentado ao nome. O relatório do teste tem um nome próprio, por isso nunca substitui o de uma execução real. Junto a cada relatório há um ficheiro `.log` com o mesmo nome; envie-o ao IT/desenvolvimento se algo correr mal.

8. **Crie no Sage os clientes manuais** (das duas últimas listas, e os que aparecem em "NOT Created/Updated").

9. **Importe o ficheiro SAF-T** no Sage for Accountants como habitualmente.

10. **Verifique a conta de cliente genérica.** Não deve ter faturas novas. Se tiver, faltou criar o cliente correspondente: corrija essas faturas e avise o IT/desenvolvimento.

### Executar outra vez

Pode correr a ferramenta outra vez com o mesmo SAF-T. Os clientes que já têm conta de cliente são ignorados, por isso só os que faltam são tratados. O teste pode ser repetido as vezes que quiser: nunca grava na base de dados.

---

## 5. Resolução de problemas (equipa de IT/desenvolvimento)

A consola mostra a mensagem de erro. A partir do momento em que o nome do relatório é conhecido, tudo é também gravado no **ficheiro de log** junto ao relatório (mesmo nome, `.log`), com os stack traces. Os erros antes disso (configuração, ligação, verificação da base de dados) só aparecem na consola: copie o texto antes de carregar numa tecla para fechar a janela.

A tabela abaixo tem as mensagens mais comuns. Todas as mensagens que a ferramenta pode mostrar, incluindo as normais, estão em [ERRORS-pt.md](docs/ERRORS-pt.md). O funcionamento do código está em [ARCHITECTURE-pt.md](docs/ARCHITECTURE-pt.md).

| Mensagem / sintoma | Causa | Solução |
|---|---|---|
| `Ficheiro Configuração Não Encontrado…` | Primeira execução; foi criado um `config.xml` de exemplo | Preencher o `config.xml` e executar outra vez |
| `Erro na leitura da configuração!` | O `config.xml` não é XML válido, ou um parâmetro está errado; a linha seguinte indica qual | Corrigir o XML (verificar `&` sem escape e tags por fechar) ou o parâmetro indicado |
| `config.xml uses the old <name> setting…` | `config.xml` de uma versão anterior | Substituir `<name>` por `<clientCode>` e `<year>` |
| `<clientCode> in <database> must be…` / `<year> in <database> must be…` | Código do cliente em falta ou com caracteres que não são letras/dígitos, ou ano sem 4 dígitos | Corrigir o valor |
| `The <password> in config.xml is not encrypted…` | Foi escrita uma password em texto simples no `config.xml` | Esvaziar o `<password>` e executar a ferramenta para a definir |
| `The <password> in config.xml can't be decrypted…` | A password foi guardada por outro utilizador do Windows ou noutro PC | Esvaziar o `<password>` e executar a ferramenta para a definir outra vez |
| `Password setup: config.xml has no database password.` | O `<password>` está vazio | Escrever a password duas vezes; a ferramenta guarda-a e termina. Executar outra vez |
| `NullPointerException` logo no arranque, em `Config.readConfig` | Falta uma tag no `config.xml` | Comparar com o exemplo do README; todas as tags têm de existir |
| `Can't open SAF-T File!.` | A janela de seleção foi cancelada | Executar outra vez e escolher o ficheiro |
| `Please answer y or n.` | A resposta a uma pergunta não foi Enter, `y`, `yes`, `n` nem `no` | Responder outra vez |
| `Cancelled. Set <clientCode> and <year>…` | A confirmação do cliente/ano não foi respondida com `y` | Corrigir o `config.xml` se for preciso e executar outra vez |
| `Cancelled. Make a Sage backup…` | A pergunta da cópia de segurança não foi respondida com `y` | Fazer a cópia de segurança no Sage e executar outra vez |
| `SAF-T file not correct` | O ficheiro escolhido não é `.xml` | Escolher o SAF-T em XML |
| `Connection is not valid`, `Login failed…`, `The TCP/IP connection … has failed` | Servidor, base de dados, utilizador ou password errados, ou servidor inacessível | Verificar `database/*` no `config.xml`; verificar a rede/VPN e o serviço SQL Server |
| `Cannot open database "…"` | A base de dados `<clientCode><year>ACtb` não existe | Verificar `database/clientCode` e `database/year` |
| `Database <nome> can't be used:` seguido de uma lista | A verificação da base de dados no arranque encontrou um problema | Ver **Erros da verificação da base de dados** abaixo |
| `Can't check database <nome>: …` | Não foi possível fazer a verificação | Ver **Erros da verificação da base de dados** abaixo |
| O relatório lista grupos em **Account Groups Under 21111 Not Named 'Clientes X'** | A descrição de um grupo não é `Clientes X` | Corrigir a descrição no Sage se for um grupo de letra (risco T5) |
| `NumberFormatException` | Um número de conta `21…` não é numérico | Verificar o plano de contas |
| O relatório mostra clientes com `SQL_ERROR` | A inserção/atualização desse cliente falhou (p. ex. conta duplicada, dados inválidos). O stack trace está no ficheiro de log e na consola | Ler o stack trace; criar o cliente à mão |
| `The run stopped with an error: …` | Um erro inesperado durante o processamento; nada a seguir a esse ponto foi feito | Ler o ficheiro de log junto ao relatório |
| A importação do SAF-T continua a lançar faturas na conta genérica | Um cliente estava numa lista manual e não foi criado, ou o SAF-T foi importado antes de correr a ferramenta | Criar o cliente e depois corrigir as faturas |
| NIFs/nomes errados no relatório, ou clientes em **SAF-T Customers Skipped** | O SAF-T tem clientes sem `CustomerTaxID`/`CompanyName`, ou uma estrutura que a ferramenta não espera | Enviar o SAF-T ao IT/desenvolvimento |

### Erros da verificação da base de dados

Logo a seguir ao teste da ligação, antes de qualquer pergunta e antes de gravar o que quer que seja, a ferramenta verifica a base de dados. Só faz leituras: compara as colunas de `Terce` e `Conta` que a ferramenta usa com o `sage-schema.sql` (incluído no jar) através do `INFORMATION_SCHEMA.COLUMNS`, e verifica que a conta `21111` existe. O `<nome>` nas mensagens é a base de dados construída a partir do `config.xml` (`<clientCode><year>ACtb`). Se a verificação falhar, a ferramenta mostra os problemas e termina; nada foi gravado. Exemplo:

```
Database LEL2026ACtb can't be used:
  - Terce.Nome: length is 40, expected 60
  - Conta.Grau: type is smallint, expected tinyint
```

| Linha da lista | Causa | Solução |
|---|---|---|
| `Tables Terce and Conta not found: this is not a Sage for Accountants company database.` | A base de dados não tem as tabelas `Terce`/`Conta`: base de dados errada (p. ex. outra aplicação do Sage), ou o utilizador SQL não as vê | Verificar `<clientCode>` e `<year>`; verificar que o utilizador SQL consegue ler a base de dados |
| `<tabela>.<coluna>: column not found` | Uma coluna que a ferramenta usa não existe nesta base de dados | A estrutura do Sage mudou (risco O3): ver *Depois de uma atualização do Sage* abaixo |
| `<tabela>.<coluna>: type is <x>, expected <y>` | O tipo de dados da coluna é diferente do da exportação | Como acima |
| `<tabela>.<coluna>: length is <x>, expected <y>` | O tamanho da coluna de texto é diferente (p. ex. um `Nome` mais comprido) | Como acima |
| `<tabela>.<coluna>: nullable is <x>, expected <y>` | A coluna passou a aceitar (`YES`) ou a recusar (`NO`) NULL, ao contrário da exportação | Como acima |
| `Account 21111 (national market clients) not found in Conta.` | O plano de contas não tem a `21111` | Verificar que é a empresa certa; criar a `21111` no Sage se o plano não a tiver mesmo |

`Can't check database <nome>: <motivo>` significa que não foi possível fazer a verificação:

| Motivo | Causa | Solução |
|---|---|---|
| Um erro do SQL Server (p. ex. `The SELECT permission was denied…`, um erro de ligação) | O utilizador SQL não consegue ler o `INFORMATION_SCHEMA` ou a `Conta`, ou a ligação caiu | Dar ao utilizador permissões de leitura na base de dados; verificar a rede e executar outra vez |
| `Schema file /sage-schema.sql not found in the jar.` | O jar foi compilado sem o ficheiro | Compilar de novo a partir do repositório; o ficheiro é `src/main/resources/sage-schema.sql` |
| `Schema file … has no column …` / `… is a USE statement …` | Entrou no jar um `sage-schema.sql` inválido (normalmente os testes unitários impedem essa compilação) | Corrigir o ficheiro como abaixo e compilar de novo |

Só são comparadas as colunas que a ferramenta lê ou grava: as outras colunas, e as colunas novas acrescentadas por uma atualização do Sage, não impedem a ferramenta de correr. Os tamanhos só são comparados nas colunas de texto.

**Depois de uma atualização do Sage** que mude estas colunas: primeiro confirmar que a ferramenta continua a gravar dados válidos com a nova estrutura (p. ex. os nomes continuam a ser cortados a 50 caracteres). Depois, no SSMS, selecionar `Terce` e `Conta` → *Script Table as → CREATE To → File* (as duas tabelas num só ficheiro), apagar a linha `USE [...]` no início (indica uma base de dados de cliente e não pode ir para o jar; a compilação recusa-a), substituir o `src/main/resources/sage-schema.sql`, correr `mvn package` e lançar uma nova versão.

Para compilar e instalar uma nova versão (corre também os testes unitários):

```powershell
mvn package
```

Copie `target\Sage-Saft-Entities-Creator-<versão>.jar` (a versão do `pom.xml`, p. ex. `Sage-Saft-Entities-Creator-2.0.0.jar`) para a pasta dos utilizadores com o nome `Sage-Saft-Entities-Creator.jar`. O `Run.bat` contém:

```bat
java -jar Sage-Saft-Entities-Creator.jar
pause
```

**Lançar uma versão.** Defina a `<version>` no `pom.xml` e atualize o `CHANGELOG.md`/`CHANGELOG-pt.md`; depois gere o zip da versão:

```powershell
powershell -ExecutionPolicy Bypass -File scripts\build-release.ps1
```

Cria `target\release\Sage-Saft-Entities-Creator-<versão>.zip` com o `Sage-Saft-Entities-Creator.jar`, o `Run.bat` e uma pasta `Documentation` com as subpastas `EN` e `PT` (na `PT`: LEIA-ME, MANUAL-DE-OPERACAO, GUIA-RAPIDO, COMO-LER-O-RELATORIO, MENSAGENS-E-ERROS e GLOSSARIO em PDF, e a página explicativa COMO-FUNCIONA.html; na `EN`, os mesmos documentos em inglês). Precisa do [uv](https://docs.astral.sh/uv/), do Microsoft Edge ou do Google Chrome, e de acesso à internet (para os fluxogramas). Depois de o pull request entrar no `main`, marque `vX.Y.Z` e anexe o zip à release no GitHub. Os utilizadores extraem o zip para a sua pasta, substituindo o jar e o `Run.bat`; o `config.xml` não está no zip e fica como está.

---

## 6. Riscos

Os IDs são os mesmos do [README](README-pt.md#8-riscos).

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

## 7. Alterações previstas

De momento não há alterações previstas a este procedimento.
