# Sage-Saft-Entities-Creator: Mensagens e erros

> English: [ERRORS.md](ERRORS.md) · Procedimento: [RUNBOOK-pt.md](../RUNBOOK-pt.md) · Código: [ARCHITECTURE-pt.md](ARCHITECTURE-pt.md) · Glossário: [GLOSSARY-pt.md](GLOSSARY-pt.md)

Todas as mensagens que a ferramenta pode mostrar, pela ordem em que surgem numa execução: o que significam e o que fazer. As mensagens estão em inglês, tal como aparecem no ecrã (exceto as duas primeiras da configuração). **Quem** indica quem resolve: *você* (quem executa a ferramenta) ou o *IT* (equipa de IT/desenvolvimento).

Onde encontrar o texto:

- **Janela da consola:** tudo. Copie o texto antes de carregar numa tecla, porque a janela fecha.
- **Ficheiro de log** (`<nome do relatório>.log`, junto ao relatório): tudo a partir da linha `Report file:`, com stack traces. As mensagens anteriores (configuração, password, ligação, verificação da base de dados) estão **só** na consola.

Nada é gravado na base de dados antes de a última pergunta (a da cópia de segurança) ser respondida com `y`. Qualquer erro até aí é seguro: corrija e execute outra vez.

---

## 1. Configuração (`config.xml`)

| Mensagem | Significado | O que fazer | Quem |
|---|---|---|---|
| `Ficheiro Configuração Não Encontrado. Foi criado um ficheiro de demonstração no diretorio: …` | Primeira execução: não havia `config.xml`, foi criado um exemplo na pasta indicada | Preencha o `config.xml` ([README §5](../README-pt.md#5-configuração)) e execute outra vez | você / IT |
| `Erro na leitura da configuração!` + uma linha | Não foi possível ler o `config.xml`. A linha seguinte diz porquê (uma das mensagens abaixo, ou um erro de XML) | Corrija o que a linha seguinte indica | você / IT |
| `… The markup in the document following the root element must be well-formed` / `… must be terminated by the matching end-tag` (ou texto semelhante do leitor de XML) | O `config.xml` não é XML válido | Procure um `&` sem escape (escreva `&amp;`), uma tag por fechar, ou um `<` / `>` em falta | você / IT |
| `config.xml uses the old <name> setting. Replace <name> in <database> with <clientCode> … and <year> …` | O `config.xml` é de uma versão antiga | Substitua `<name>` por `<clientCode>` e `<year>` | você |
| `<clientCode> in <database> must be the Sage client code (letters and digits), e.g. LEL.` | O `<clientCode>` está vazio ou tem espaços ou símbolos | Escreva o código do cliente, ex.: `LEL` | você |
| `<year> in <database> must be a 4-digit year, e.g. 2026.` | O `<year>` está vazio ou não tem 4 dígitos | Escreva o ano, ex.: `2026` | você |
| `The <password> in config.xml is not encrypted. Clear it …` | Alguém escreveu a password em texto simples | Deixe `<password></password>` vazio e execute: a ferramenta pede-a | você |
| `The <password> in config.xml can't be decrypted. It only works for the Windows user and PC that saved it. …` | O `config.xml` foi copiado de outro PC ou utilizador, ou o perfil do Windows mudou | Deixe `<password></password>` vazio e execute para a definir outra vez | você |
| `Example config /config-example.xml not found in the jar.` | O jar está danificado (compilado sem os recursos) | Compile ou descarregue o jar outra vez | IT |
| `NullPointerException` logo no arranque, em `Config.readConfig` | Falta uma tag obrigatória no `config.xml` (ex.: `<verboseOutput>` ou `<username>`) | Compare com o `config-example.xml` / o exemplo do README: todas as tags têm de existir, mesmo vazias | IT |

## 2. Definição da password

Aparece quando `<password>` está vazia. A ferramenta **fecha a seguir**; execute outra vez para começar.

| Mensagem | Significado | O que fazer | Quem |
|---|---|---|---|
| `Password setup: config.xml has no database password.` | Normal: primeira vez, ou a password foi apagada | Escreva a password do SQL duas vezes | você |
| `Database password: (input will be visible)` | Não há consola verdadeira (ex.: arrancou a partir de um IDE), por isso o que escreve fica visível | Garanta que ninguém está a ver, ou arranque pelo `Run.bat` | você |
| `No password entered. Nothing was saved.` | Carregou em Enter sem password | Execute outra vez | você |
| `The passwords don't match. Nothing was saved.` | As duas entradas são diferentes | Execute outra vez | você |
| `Password saved encrypted in … Run the tool again to start.` | Feito | Execute outra vez | — |
| `Can't save the password: No <password> element found in …` | O `config.xml` não tem a tag `<password>` | Acrescente `<password></password>` dentro de `<database>` e execute outra vez | você / IT |
| `Can't save the password: …` (outro texto) | Não foi possível gravar o ficheiro (só de leitura, bloqueado) | Feche o ficheiro no Bloco de Notas; verifique as permissões da pasta | você / IT |

## 3. Ficheiro SAF-T e pasta do relatório

| Mensagem | Significado | O que fazer | Quem |
|---|---|---|---|
| `Can't open SAF-T File!.` | A janela de escolha do ficheiro foi fechada ou cancelada | Execute outra vez e escolha o ficheiro | você |
| `Can't find SAF-T file: …` | `loadFilesFromCfg=true` e o `inputSaftFilePath` aponta para um ficheiro que não existe | Corrija o caminho, ou ponha `loadFilesFromCfg` a `false` para escolher o ficheiro | você |
| `SAF-T file not correct: …` | O ficheiro não é `.xml` | Escolha o XML do SAF-T (não um `.zip` nem um `.pdf`) | você |
| `Report Output File directory not specified, using input SAF-T directory.` | Normal: o `outputReportFilePath` está vazio | — | — |
| `Report Output directory doesn't exist, will be created.` / `… created.` | Normal: a pasta do relatório foi criada | — | — |
| `Report Output directory could not be created.` | Sem permissão, ou caminho inválido em `outputReportFilePath` | Corrija o caminho, ou deixe-o vazio | você / IT |
| `Report Output path not a directory` | O `outputReportFilePath` aponta para um ficheiro | Indique uma pasta | você |

## 4. Ligação

| Mensagem | Significado | O que fazer | Quem |
|---|---|---|---|
| `Login failed for user '…'` | `username` ou password errados, ou a password mudou | Verifique o `<username>`; apague a `<password>` e defina-a outra vez | você / IT |
| `Cannot open database "…" requested by the login` | A base de dados `<clientCode><year>ACtb` não existe, ou o login não tem acesso | Verifique `<clientCode>` e `<year>`; peça acesso ao IT | você / IT |
| `The TCP/IP connection to the host … has failed` | Não é possível chegar ao servidor | Verifique o `<url>`, a rede/VPN e se o serviço SQL Server está a correr | IT |
| `Connection is not valid` | Ligou, mas a ligação não respondeu em 2 segundos | Tente outra vez; verifique a carga do servidor e a rede | IT |

Depois de um erro de ligação a consola mostra também um stack trace de Java. Copie as primeiras linhas para o IT.

## 5. Verificação da base de dados

Corre logo a seguir à ligação e **só lê**. A lista começa com `Database <name> can't be used:`.

| Linha | Significado | O que fazer | Quem |
|---|---|---|---|
| `Tables Terce and Conta not found: this is not a Sage for Accountants company database.` | Base de dados errada (ex.: de outra aplicação Sage) ou o login não vê as tabelas | Verifique `<clientCode>` e `<year>`; verifique os direitos de leitura do login | você / IT |
| `Account 21111 (national market clients) not found in Conta.` | O plano de contas não tem a `21111` | Confirme que é a empresa certa; crie a `21111` no Sage se faltar mesmo | você |
| `<table>.<column>: column not found` | Uma coluna usada pela ferramenta não existe | A estrutura do Sage mudou (risco O3): ver [RUNBOOK §5](../RUNBOOK-pt.md#erros-da-verificação-da-base-de-dados) | IT |
| `<table>.<column>: type is <x>, expected <y>` | O tipo da coluna mudou | Como acima | IT |
| `<table>.<column>: length is <x>, expected <y>` | O comprimento de uma coluna de texto mudou | Como acima | IT |
| `<table>.<column>: precision is …` / `scale is …` | Uma coluna decimal mudou | Como acima | IT |
| `<table>.<column>: nullable is <x>, expected <y>` | A coluna passou a aceitar ou a recusar NULL | Como acima | IT |
| `Can't check database <name>: The SELECT permission was denied …` | O login não consegue ler o `INFORMATION_SCHEMA` ou a `Conta` | Dar direitos de leitura ao login | IT |
| `Can't check database <name>: Schema file /sage-schema.sql not found in the jar.` | O jar foi compilado sem o ficheiro | Compilar a partir do repositório | IT |
| `Can't check database <name>: Schema file … has no column …` / `… is a USE statement …` | Entrou no jar um `sage-schema.sql` inválido | Corrigir o ficheiro e compilar | IT |

## 6. Perguntas

| Mensagem | Resposta | O que acontece |
|---|---|---|
| `WARNING: the database year (…) is not the current year (…).` | — | Só um aviso: confirme que é o ano pretendido (ex.: fecho do ano anterior) |
| `Is this the right client and year? [y/N]:` | `y` / `yes` | Continua. Enter, `n` ou `no` → `Cancelled. Set <clientCode> and <year> in config.xml and run again.` |
| `Dry run? Nothing will be written to the database. [Y/n]:` | Enter / `y` → teste; `n` → execução real | `Dry run: nothing will be written …` ou `Real run: entities and accounts will be written …` |
| `Was a Sage backup of this company made before this run? [y/N]:` | `y` / `yes` | Continua. Qualquer outra resposta → `Cancelled. Make a Sage backup of the company first, then run again.` |
| `Please answer y or n.` | — | A resposta não foi Enter, `y`, `yes`, `n` nem `no`: responda outra vez |

Se não for possível ler a consola (sem entrada), as perguntas de confirmação e da cópia de segurança cancelam e a pergunta do teste faz um teste: nada é gravado por engano.

## 7. Processamento e relatório

| Mensagem | Significado | O que fazer | Quem |
|---|---|---|---|
| `No report output file name specified, using default file name.` | Normal: o `outputReportFileName` está vazio | — | — |
| `Report file: …` / `Log file: …` | Normal: onde vão ficar o relatório e o log | — | — |
| `Can't open log file …` | Não foi possível criar o log; a execução continua sem ele | Verifique as permissões da pasta do relatório | IT |
| `The run stopped with an error: …` | Erro inesperado durante o processamento. Nada depois desse ponto foi feito. Numa execução real, as entidades já gravadas **ficam** na base de dados | Leia o ficheiro de log e envie-o ao IT. Depois de corrigido, execute outra vez: os clientes que já têm conta são ignorados | IT |
| `… Content is not allowed in prolog` / outro texto de XML a seguir a `The run stopped with an error:` | O ficheiro SAF-T não é XML válido (ficheiro errado, danificado, ou não é um SAF-T) | Exporte o SAF-T outra vez | você |
| `… For input string: "…"` (`NumberFormatException`) | Um número de conta abaixo de `21` não é numérico, ou é demasiado longo | Verifique essa conta no plano de contas | IT |
| `National Market Clients Account (21111) not found in account plan.` | Falta a `21111` (normalmente apanhado antes, pela verificação da base de dados) | Como na secção 5 | você |
| `An error occurred writing the report file: …` | Não foi possível escrever o relatório (pasta só de leitura, ficheiro aberto noutro programa). **O trabalho na base de dados já está feito** | Não repita a execução real às cegas. Leia o resumo da consola e o log; peça ao IT para comparar com o Sage | IT |
| `Successfully wrote dry-run report file: …` / `Successfully wrote SQL report file: …` | Normal: terminou | Leia o relatório ([exemplo](SAMPLE-REPORT-pt.md)) | você |
| `DRY RUN - nothing was written to the database` | Normal: primeira linha do resumo e do relatório de um teste | — | — |

## 8. No relatório

| O que vê | Significado | O que fazer | Quem |
|---|---|---|---|
| Uma linha terminada em `: SQL_ERROR` em **Entities NOT Created** ou **Entities NOT Updated** | A gravação dessa entidade falhou e foi anulada; as outras não são afetadas. O log tem o erro da base de dados (ex.: conta duplicada, valor demasiado longo) | Crie esse cliente ou conta à mão; avise o IT se voltar a acontecer | você / IT |
| Linhas em **Entities To Create External Market & Odd Letters** | NIF PT inválido (incl. estrangeiros), nome começado por dígito ou letra acentuada, ou grupo de letra cheio | Crie o cliente e a conta à mão | você |
| Linhas em **Entities To Create Client Accounts Manually** | Entidade existente com NIF inválido, sem grupo de letra, ou com o grupo cheio | Crie a conta de cliente à mão | você |
| Linhas em **SAF-T Customers Skipped** | Cliente do SAF-T sem `CustomerTaxID` ou `CompanyName` | Verifique o SAF-T; crie à mão se for real | você |
| Linhas em **Account Groups Under 21111 Not Named 'Clientes X'** | Esses grupos não são usados na numeração | Mude o nome do grupo no Sage se for um grupo de letra | você |
| `(no data)` | A secção está vazia | — | — |

## 9. Depois da importação do SAF-T

| Sintoma | Causa | O que fazer | Quem |
|---|---|---|---|
| Ainda há faturas na conta genérica de clientes | Um cliente de uma lista manual não foi criado, ou o SAF-T foi importado antes de a ferramenta correr | Crie o cliente e corrija essas faturas | você |
| Um cliente ficou com um nome estranho (`S.a.`, `Abc Lda`) | O `correctEntitiesCapitalization` está ligado (risco B8) | Corrija o nome no Sage; desligue a opção se os nomes exatos forem importantes | você |
| Um cliente ficou com o nome errado | O mesmo NIF aparece duas vezes no SAF-T com nomes diferentes; fica o último (risco B6) | Corrija o nome no Sage | você |
| Dois clientes com o mesmo número de conta, ou um insert falhou por duplicado | Alguém criou contas no Sage durante a execução (risco B3) | Corrija no Sage; da próxima vez garanta que mais ninguém trabalha nessa empresa durante a execução | você |
