# EntitiesCreator: Manual de Operação

> English: [RUNBOOK.md](RUNBOOK.md) · Documentação técnica: [README-pt.md](README-pt.md)

Este manual é para quem **executa** o EntitiesCreator antes de importar um SAF-T no Sage for Accountants. As partes 1–4 são instruções passo a passo em linguagem simples. A parte 5 é a resolução de problemas técnicos, para a equipa de IT/desenvolvimento.

---

## 1. O problema

Quando um ficheiro SAF-T é importado no Sage for Accountants, cada fatura é lançada na conta do respetivo cliente. **Se o cliente ainda não existir na base de dados da empresa, o Sage lança a fatura na conta de cliente genérica.** Depois, cada uma dessas faturas tem de ser aberta e corrigida à mão.

Isto só acontece com clientes novos, mas é lento, repetitivo e dá azo a erros:

- as correções são feitas fatura a fatura;
- cada nova conta de cliente tem de ficar no sítio certo do plano de contas (o grupo da letra dentro de `21111`, com o próximo número livre);
- um cliente pode já existir como **fornecedor**, e não pode ser criado em duplicado.

O Sage tem **uma base de dados por cliente e por ano**. O código do cliente (p. ex. `LEL`) identifica a base de dados. A ferramenta não é usada para todos os clientes: o contabilista decide quando vale a pena preparar assim a importação do SAF-T de um cliente.

## 2. A solução

**Criar primeiro os clientes em falta e só depois importar o SAF-T.** O EntitiesCreator faz a primeira parte:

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

- **Java 23** ou superior, disponível na linha de comandos (`java -version` numa Linha de Comandos mostra a versão);
- uma pasta com **`EntitiesCreator.jar`** e **`Run.bat`**;
- o ficheiro de configuração **`%APPDATA%\EntitiesCreator\config.xml`**.

Se o `config.xml` não existir, faça duplo clique no `Run.bat` uma vez. A ferramenta cria um ficheiro de exemplo, mostra uma mensagem a avisar e termina. Peça à equipa de IT/desenvolvimento para o preencher, ou preencha-o com estes valores:

| Parâmetro | Valor para uso normal |
|---|---|
| `correctEntitiesCapitalization` | `true` (converte `JOÃO SILVA LDA` em `João Silva Lda`) |
| `verboseOutput` | `false` |
| `loadFilesFromCfg` | `false` (escolhe o SAF-T numa janela) |
| `outputReportFilePath` | deixar vazio para gravar o relatório junto ao SAF-T |
| `database/url` | o endereço do SQL Server (fornecido pelo IT) |
| `database/name` | a base de dados do **cliente + ano**: muda em cada execução (ver passo 2 abaixo) |
| `database/username`, `database/password` | utilizador SQL (fornecido pelo IT) |

Um `config.xml` mais antigo pode ainda ter `getDataViaSQL`, `insertViaSQL` e outros parâmetros de ficheiros. Já não são usados e podem ficar ou ser apagados.

> Para abrir a pasta, carregue em `Win + R`, escreva `%APPDATA%\EntitiesCreator` e carregue em Enter. Edite o `config.xml` com o Bloco de Notas.

---

## 4. Procedimento: em cada importação de SAF-T

### Lista de verificação

- [ ] 1. SAF-T exportado e guardado numa pasta
- [ ] 2. `config.xml` aponta para o **cliente e ano certos**
- [ ] 3. **Cópia de segurança** da empresa feita no Sage
- [ ] 4. Mais ninguém está a mexer no plano de contas dessa empresa
- [ ] 5. Teste (dry run) feito; números de conta previstos verificados
- [ ] 6. Execução real feita, sem erros
- [ ] 7. Relatório verificado; clientes manuais criados no Sage
- [ ] 8. SAF-T importado no Sage
- [ ] 9. Conta de cliente genérica verificada

### Passo a passo

1. **Obtenha o ficheiro SAF-T** do cliente e do período, e guarde-o numa pasta, p. ex. `…\LEL\2026\SAFT\`. O relatório fica gravado nessa mesma pasta.

2. **Aponte a ferramenta para a base de dados certa.** Abra `%APPDATA%\EntitiesCreator\config.xml` e altere o `<name>` dentro de `<database>` para a base de dados **deste cliente e deste ano**. Grave o ficheiro.
   > ⚠️ Este é o passo mais importante. Com a base de dados errada, os clientes são criados na contabilidade de outro cliente ou de outro ano.

3. **Faça uma cópia de segurança da empresa no Sage for Accountants.** A ferramenta grava diretamente na base de dados e não há "anular".

4. **Garanta que mais ninguém está a criar clientes ou contas** nessa empresa enquanto a ferramenta corre.

5. **Faça primeiro um teste (dry run).** Faça duplo clique no `Run.bat`.
   1. Na janela que abre, escolha o ficheiro SAF-T `.xml`.
   2. A consola pergunta `Dry run? Nothing will be written to the database. [Y/n]:`. Carregue em **Enter**. Nada é gravado na base de dados.
   3. Espere que a consola termine. Acaba com `Successfully wrote dry-run report file.`, um resumo que começa por `DRY RUN - nothing was written to the database` e `Prima qualquer tecla para continuar…`.
   4. Abra o `Entities_Report_DryRun.txt` na pasta do SAF-T. Verifique os números de conta previstos em **Entities To Create** e **Entities To Update (add client account)**: cada um deve estar no grupo de letra certo e seguir a última conta existente.
   5. Se algo parecer errado, ou aparecer um erro, **pare**: não faça a execução real nem importe o SAF-T. Vá a [Resolução de problemas](#5-resolução-de-problemas-equipa-de-itdesenvolvimento).

6. **Faça a execução real.** Faça outra vez duplo clique no `Run.bat`, escolha o mesmo SAF-T e, desta vez, escreva **`n`** e carregue em Enter.
   1. Espere que a consola termine. Acaba com `Successfully wrote SQL report file.`, um resumo e `Prima qualquer tecla para continuar…`.
   2. Se aparecer um erro, **não importe o SAF-T**: vá a [Resolução de problemas](#5-resolução-de-problemas-equipa-de-itdesenvolvimento).

7. **Leia o relatório.** Abra o `Entities_Report.txt` na pasta do SAF-T. Tem estas secções:

   | Secção | O que significa | O que fazer |
   |---|---|---|
   | **Entities Created** | Clientes novos criados com a sua conta (`NIF : conta : nome`) | Confirmar um ou dois no Sage |
   | **Entities NOT Created** | Um erro na base de dados impediu a criação deste cliente | Criá-lo à mão e avisar o IT/desenvolvimento |
   | **Entities updated** | Entidades existentes (p. ex. fornecedores) a que foi acrescentada conta de cliente | Confirmar uma no Sage |
   | **Entities NOT Updated** | Um erro na base de dados impediu que a conta de cliente fosse acrescentada | Criar a conta à mão e avisar o IT/desenvolvimento |
   | **Entities To Create External Market & Odd Letters** | Clientes estrangeiros, NIFs inválidos, nomes começados por números ou letras acentuadas, ou grupos de letra cheios | **Criar à mão** no Sage |
   | **Entities To Create Client Accounts Manually** | Entidades existentes com NIF inválido ou sem grupo de letra | **Criar a conta de cliente à mão** |

   > O relatório chama-se sempre `Entities_Report.txt` e **substitui** o anterior na mesma pasta. Mude-lhe o nome (p. ex. `Entities_Report_LEL_2026-11.txt`) se o quiser guardar. Uma alteração prevista resolve isto (ver secção 7). O relatório do teste tem um nome próprio, `Entities_Report_DryRun.txt`, por isso nunca substitui este.

8. **Crie no Sage os clientes manuais** (das duas últimas listas, e os que aparecem em "NOT Created/Updated").

9. **Importe o ficheiro SAF-T** no Sage for Accountants como habitualmente.

10. **Verifique a conta de cliente genérica.** Não deve ter faturas novas. Se tiver, faltou criar o cliente correspondente: corrija essas faturas e avise o IT/desenvolvimento.

### Executar outra vez

Pode correr a ferramenta outra vez com o mesmo SAF-T. Os clientes que já têm conta de cliente são ignorados, por isso só os que faltam são tratados. O teste pode ser repetido as vezes que quiser: nunca grava na base de dados.

---

## 5. Resolução de problemas (equipa de IT/desenvolvimento)

A consola mostra a mensagem de erro; os erros de Java mostram também um stack trace. Não há ficheiro de log: selecione e copie o texto da consola antes de carregar numa tecla para fechar a janela.

| Mensagem / sintoma | Causa | Solução |
|---|---|---|
| `Ficheiro Configuração Não Encontrado…` | Primeira execução; foi criado um `config.xml` de exemplo | Preencher o `config.xml` e executar outra vez |
| `Erro na leitura da configuração!` | O `config.xml` não é XML válido | Corrigir o XML (verificar `&` sem escape e tags por fechar) |
| `NullPointerException` logo no arranque, em `Config.readConfig` | Falta uma tag no `config.xml` | Comparar com o exemplo do README; todas as tags têm de existir |
| `Can't open SAF-T File!.` | A janela de seleção foi cancelada | Executar outra vez e escolher o ficheiro |
| `Please answer y or n.` | A resposta à pergunta do teste não foi Enter, `y`, `yes`, `n` nem `no` | Responder outra vez |
| `SAF-T file not correct` | O ficheiro escolhido não é `.xml` | Escolher o SAF-T em XML |
| `Connection is not valid`, `Login failed…`, `The TCP/IP connection … has failed` | Servidor, base de dados, utilizador ou password errados, ou servidor inacessível | Verificar `database/*` no `config.xml`; verificar a rede/VPN e o serviço SQL Server |
| `Cannot open database "…"` | A base de dados não existe | Verificar `database/name` (código do cliente + ano) |
| `National Market Clients Account (21111) not found in account plan.` | Base de dados errada, ou o plano de contas não tem a `21111` | Verificar a base de dados; verificar o plano de contas |
| `StringIndexOutOfBoundsException` em `filterLastAccounts` | Um grupo dentro de `21111` tem uma descrição mais curta que `Clientes X` | Corrigir a descrição do grupo no Sage (risco T5) |
| `NullPointerException` em `hasClientAccount` | Uma entidade em `Terce` que também está no SAF-T tem `CConC = NULL` | Definir a conta de cliente no Sage, ou corrigir o código (risco T2) |
| `NumberFormatException` | Um número de conta `21…` não é numérico | Verificar o plano de contas |
| O relatório mostra clientes com `SQL_ERROR` | A inserção/atualização desse cliente falhou (p. ex. conta duplicada, dados inválidos). O stack trace está na consola | Ler o stack trace; criar o cliente à mão |
| A importação do SAF-T continua a lançar faturas na conta genérica | Um cliente estava numa lista manual e não foi criado, ou o SAF-T foi importado antes de correr a ferramenta | Criar o cliente e depois corrigir as faturas |
| NIFs/nomes errados no relatório | O SAF-T não tem a estrutura que a ferramenta espera (risco T3) | Enviar o SAF-T ao IT/desenvolvimento |

Para compilar e instalar uma nova versão:

```powershell
mvn package
```

Copie `target\EntitiesCreator-<versão>.jar` (a versão do `pom.xml`, p. ex. `EntitiesCreator-1.0.0.jar`) para a pasta dos utilizadores com o nome `EntitiesCreator.jar`. O `Run.bat` contém:

```bat
java -jar EntitiesCreator.jar
pause
```

---

## 6. Riscos

Os IDs são os mesmos do [README](README-pt.md#8-riscos).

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

## 7. Alterações previstas

Estão no backlog e vão mudar este procedimento quando forem lançadas:

- a configuração da base de dados passa a ter **código do cliente** e **ano** em separado;
- a ferramenta vai **verificar se a base de dados é válida** antes de começar;
- vai **mostrar o cliente e o ano** e pedir confirmação;
- vai **avisar se o ano não for o ano atual**;
- vai **perguntar se a cópia de segurança no Sage foi feita**, e parar se não tiver sido;
- o relatório vai **manter os relatórios anteriores**: o novo passa a chamar-se `Entities_Report (1).txt`, `(2)`… e as secções vazias mostram "sem dados";
- vai **verificar a estrutura da base de dados do Sage** antes de começar, e parar se tiver mudado;
- a password deixa de aparecer na consola.
