# Glossário

> English: [GLOSSARY.md](GLOSSARY.md) · Visão geral: [README-pt.md](../README-pt.md) · Procedimento: [RUNBOOK-pt.md](../RUNBOOK-pt.md)

Os termos usados nesta documentação e nas mensagens da ferramenta. Os nomes da base de dados (`Terce`, `Conta`, `CConC`…) são os que o Sage for Accountants usa no SQL Server; aparecem nas secções técnicas e em algumas mensagens.

## Sage e contabilidade

| Termo | Significado |
|---|---|
| **Sage for Accountants** | O programa de contabilidade. Tem uma base de dados por cliente, por aplicação, por ano. |
| **Base de dados da empresa** | A base de dados Sage de um cliente para um ano, com o nome `<clientCode><year>ACtb` (p. ex. `LEL2026ACtb`). A ferramenta trabalha numa de cada vez. |
| **Código do cliente** | O código que o Sage dá a cada cliente (p. ex. `LEL`). Com o ano, escolhe a base de dados da empresa (`<clientCode>` no `config.xml`). |
| **Entidade** | Uma pessoa ou empresa registada no Sage: cliente, fornecedor, ou ambos. Guardada na tabela `Terce`. |
| **`Terce`** | A tabela do Sage com as **entidades** (a lista do Sage de clientes, fornecedores e outros terceiros). "Existe em `Terce`" quer dizer "já está registado no Sage como entidade". |
| **`Conta`** | A tabela do Sage com o **plano de contas**: todas as contas, incluindo as contas de cliente. |
| **`CConC`** | A coluna de `Terce` com a **conta de cliente** da entidade. Vazia (`NULL`) quer dizer que a entidade não tem conta de cliente. |
| **`TTer`** | A coluna de `Terce` com o tipo de entidade: `C` coletiva (empresas, NIF começado por `5`–`9`), `S` singular. |
| **Plano de contas** | A lista de contas da empresa. As contas de cliente ficam abaixo de `21111`. |
| **`21111`** | A conta "clientes do mercado nacional". A ferramenta só cria contas de cliente abaixo dela. |
| **Grupo de letra** | Uma conta abaixo de `21111` com o nome `Clientes X` (X = uma letra), p. ex. `Clientes A`. Um cliente vai para o grupo da primeira letra do seu nome. Os grupos com outro nome não são usados. |
| **Conta de cliente** | A conta de um cliente, dentro do seu grupo de letra: o número do grupo + 3 dígitos (`001`–`999`), p. ex. `211111003`. As faturas desse cliente são lançadas nela. |
| **Grupo cheio** | Um grupo de letra cuja última conta é `…999`: não cabe uma conta nova, por isso o cliente fica na lista para criação manual. |
| **Conta genérica de clientes** | A conta onde o Sage lança uma fatura quando o cliente do SAF-T ainda não existe. Evitar isso é a razão da ferramenta. |
| **Fornecedor** | Uma entidade a quem a empresa compra. Quando um cliente do SAF-T já está registado como fornecedor, a ferramenta só acrescenta a sua conta de cliente e não duplica a entidade. |

## SAF-T e NIF

| Termo | Significado |
|---|---|
| **SAF-T (PT)** | O ficheiro normalizado de auditoria (XML) exportado do programa de faturação. A ferramenta lê os seus clientes; depois o Sage importa as faturas. |
| **Cliente do SAF-T** | Um `Customer` do ficheiro SAF-T, com o seu `CustomerTaxID` (NIF) e `CompanyName` (nome). Os clientes sem um deles são ignorados e listados no relatório. |
| **NIF** | Número de identificação fiscal português: 9 dígitos. |
| **NIF PT válido** | Um NIF com 9 dígitos e o dígito de controlo correto (mod 11). Tudo o resto, incluindo números de IVA estrangeiros, é um "NIF PT inválido". |
| **Mercado externo** | Clientes com NIF PT inválido (normalmente clientes estrangeiros), e nomes começados por um dígito ou letra acentuada. Ficam na lista para criação manual. |
| **Consumidor Final** | O NIF genérico de consumidor final `999999990`. Normalmente já existe com a sua própria conta de cliente, por isso é ignorado. |

## A ferramenta

| Termo | Significado |
|---|---|
| **Teste (dry run)** | Uma execução que não grava nada na base de dados e só mostra o que uma execução real faria (`Entities_Report_DryRun.txt`). É a resposta por omissão no arranque. |
| **Execução real** | Uma execução que grava as entidades e as contas de cliente na base de dados. Pergunta antes se foi feita uma cópia de segurança no Sage. |
| **Cópia de segurança do Sage** | Uma cópia da base de dados da empresa feita no Sage antes de uma execução real. Sem ela, uma execução real não pode ser desfeita. |
| **Relatório** | O ficheiro de texto que a ferramenta escreve no fim (`Entities_Report.txt`): o que foi criado, o que falhou, o que criar à mão. |
| **Criação manual** | Clientes que a ferramenta não cria (NIF inválido, sem grupo de letra, grupo cheio, gravação falhada): ficam no relatório para os criar no Sage. |
| **Ficheiro de log** | O ficheiro ao lado do relatório, com o mesmo nome e extensão `.log`, com cada erro em detalhe. Para a IT. |
| **`config.xml`** | As definições da ferramenta, em `%APPDATA%\Sage-Saft-Entities-Creator\`: servidor da base de dados, código do cliente, ano, utilizador, pasta do relatório. |
| **Password cifrada** | A password da base de dados, guardada no `config.xml` cifrada para o seu utilizador do Windows neste PC (Windows DPAPI). |
| **Verificação da base de dados** | A verificação no arranque de que a base de dados da empresa tem as colunas de `Terce` e `Conta` de que a ferramenta precisa e a conta `21111`. Se não tiver, a ferramenta para antes de gravar o que quer que seja. |
| **Anulada (rollback)** | Quando a gravação de uma entidade falha, tudo o que foi gravado para essa entidade é desfeito; as outras não são afetadas. |
| **SSMS** | SQL Server Management Studio, o programa que a IT usa para ver a base de dados. |
