# Registo de alterações

> English: [CHANGELOG.md](CHANGELOG.md)

Todas as alterações que afetam quem usa a ferramenta ou a compilação, da mais recente para a mais antiga. Os IDs entre parênteses (B1, T2, S1…) são os riscos do [README](README-pt.md#8-riscos). As versões são marcadas `vX.Y.Z` no `main`, com um zip anexado à release no GitHub (o jar, o `Run.bat` e a documentação em PDF).

O formato segue o [Keep a Changelog](https://keepachangelog.com/pt-PT/1.1.0/): **Adicionado**, **Alterado**, **Removido**, **Corrigido**, **Segurança**. As alterações que exigem ação na atualização estão marcadas **⚠ Atualização**.

## [Não publicado]

## [2.0.0] - 2026-11-25

### ⚠ Atualização

- O `config.xml` passou para `%APPDATA%\Sage-Saft-Entities-Creator\` (era `%APPDATA%\EntitiesCreator\`). A pasta antiga não é lida: crie o ficheiro novo na primeira execução.
- Em `<database>`, substitua `<name>` por `<clientCode>` (ex.: `LEL`) e `<year>` (ex.: `2026`). A ferramenta para com uma mensagem enquanto o `<name>` existir.
- Esvazie a `<password>` uma vez: a ferramenta pede-a e guarda-a encriptada. Uma password em texto simples é recusada.
- Basta o Java 21 ou superior (era preciso o Java 23).
- A ferramenta passa a chamar-se **Sage-Saft-Entities-Creator**. O jar é `Sage-Saft-Entities-Creator-<versão>.jar` (instalado como `Sage-Saft-Entities-Creator.jar`) e o `Run.bat` executa esse nome: substitua **os dois** ficheiros na pasta dos utilizadores e apague o antigo `EntitiesCreator.jar`.

### Adicionado

- **Teste (dry run)** no arranque (a resposta por omissão): não grava nada e guarda o `Entities_Report_DryRun.txt` com os números de conta que uma execução real usaria.
- **Verificação da base de dados no arranque:** as colunas de `Terce` e `Conta` usadas pela ferramenta têm de coincidir com o `sage-schema.sql` (uma exportação SSMS incluída no jar), e a conta `21111` tem de existir. Caso contrário a ferramenta lista os problemas e para antes de gravar o que quer que seja (O3).
- Mostra o cliente, o ano e a base de dados e pede confirmação; avisa quando o ano não é o atual (B1). Uma execução real pergunta se foi feita a cópia de segurança no Sage, e cancela se não foi (B2).
- **Ficheiro de log** junto ao relatório, com o mesmo nome e `.log`, com todos os erros e stack traces (O6).
- Secções do relatório **SAF-T Customers Skipped (missing CustomerTaxID or CompanyName)** (T3) e **Account Groups Under 21111 Not Named 'Clientes X' (not used)** (T5). As secções vazias mostram `(no data)`.
- Testes unitários (JUnit 5), corridos pelo `mvn package` (T11).
- Documentação: Javadoc em todas as classes e `scripts\build-javadoc.ps1` para gerar o HTML; [arquitetura](docs/ARCHITECTURE-pt.md), [guia rápido](docs/QUICKSTART-pt.md), [relatório de exemplo](docs/SAMPLE-REPORT-pt.md) e [mensagens e erros](docs/ERRORS-pt.md), [glossário](docs/GLOSSARY-pt.md), em inglês e português; este registo de alterações.
- **Zip da versão** `Sage-Saft-Entities-Creator-<versão>.zip`: o jar, o `Run.bat` e uma pasta `Documentation` com as subpastas `EN` e `PT`: na `PT`, LEIA-ME, MANUAL-DE-OPERACAO, GUIA-RAPIDO, COMO-LER-O-RELATORIO, MENSAGENS-E-ERROS e GLOSSARIO em PDF, e a página explicativa COMO-FUNCIONA.html; na `EN`, os mesmos documentos em inglês. Gerado pelo `scripts\build-release.ps1`.

### Alterado

- O nome da base de dados é construído com `<clientCode>` + `<year>` + `ACtb` (ex.: `LEL2026ACtb`) (B1).
- O nome do relatório vem do `outputReportFileName` (por omissão `Entities_Report.txt`); os relatórios existentes nunca são substituídos: acrescenta-se ` (1)`, ` (2)`… (T1).
- Os clientes do SAF-T são lidos pelo nome da tag (`CustomerTaxID`, `CompanyName`), não pela posição (T3).
- Um grupo de letra tem de se chamar `Clientes X`; a letra vem desse nome (T5).
- Compilado para Java 21 LTS (O2).
- O `config.xml` de exemplo é um ficheiro dentro do jar (`config-example.xml`).
- Mudança de nome de EntitiesCreator para Sage-Saft-Entities-Creator (`artifactId` do Maven, jar, `Run.bat`, documentação). O pacote Java continua a ser `EntitiesCreator`.

### Removido

- O modo de ficheiros CSV/script (exportações CSV à entrada, `Entities_Script.txt` e o script AutoHotkey à saída) e o antigo modo de pré-visualização. A ferramenta passa a ser só SQL (T4, T7, T8, T10). As definições `getDataViaSQL`, `insertViaSQL`, `inputEntitiesFilePath`, `inputAccountPlanFilePath`, `skipInputFilesFirstLine`, `outputScriptFilePath` e `outputScriptFileName` são ignoradas.
- A dependência `opencsv`.

### Corrigido

- Um cliente do SAF-T que existe em `Terce` com `CConC = NULL` já não para a execução: recebe uma conta de cliente (T2).
- Uma entidade existente já não recebe uma conta fora do seu grupo de letra quando o grupo está cheio (`…999`): vai para a lista manual (T6).
- O nome é cortado a 50 caracteres quando se acrescenta uma conta de cliente a uma entidade existente (passa a ser a descrição em `Conta`).
- Logger do `SqlController` inicializado (T9).

### Segurança

- A password da base de dados é guardada encriptada com o DPAPI do Windows, para o utilizador atual (S1).
- A password aparece escondida na saída detalhada (S2).

## [1.0.0] - 2026-11-23

Primeira versão.

- Lê os clientes de um ficheiro SAF-T (PT) e cria os que faltam numa base de dados de empresa do Sage for Accountants (`Terce`), cada um com uma conta de cliente no seu grupo de letra abaixo de `21111` (`Conta`).
- As entidades existentes (ex.: fornecedores) sem conta de cliente recebem uma.
- NIFs PT inválidos (incl. clientes estrangeiros), nomes sem grupo de letra e grupos cheios ficam listados no relatório para criação manual.
- Lê e grava diretamente no SQL Server, ou trabalha a partir de exportações CSV e escreve um ficheiro de script.

[Não publicado]: https://github.com/Jaime-Figueiredo/Sage-Saft-Entities-Creator/compare/v2.0.0...HEAD
[2.0.0]: https://github.com/Jaime-Figueiredo/Sage-Saft-Entities-Creator/releases/tag/v2.0.0
[1.0.0]: https://github.com/Jaime-Figueiredo/Sage-Saft-Entities-Creator/releases/tag/v1.0.0
