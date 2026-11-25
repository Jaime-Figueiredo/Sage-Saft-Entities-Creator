# Sage-Saft-Entities-Creator: Guia rápido

> English: [QUICKSTART.md](QUICKSTART.md) · Procedimento completo: [RUNBOOK-pt.md](../RUNBOOK-pt.md) · Mensagens: [ERRORS-pt.md](ERRORS-pt.md) · Glossário: [GLOSSARY-pt.md](GLOSSARY-pt.md)

Uma página para ter junto ao PC. A ferramenta cria os clientes que faltam numa empresa do Sage for Accountants **antes** de importar o SAF-T, para que nenhuma fatura vá parar à conta genérica de clientes.

---

## Uma vez por PC

1. Java 21 ou superior instalado (`java -version` numa Linha de Comandos).
2. Uma pasta com o `Sage-Saft-Entities-Creator.jar` e o `Run.bat` (extraia lá o zip da versão).
3. Duplo clique no `Run.bat`. Cria o `%APPDATA%\Sage-Saft-Entities-Creator\config.xml` e para.
4. Preencha o `config.xml` (Bloco de Notas): `url` e `username` dados pelo IT, `loadFilesFromCfg` = `false`, `<password>` **em branco**.
5. Duplo clique no `Run.bat` outra vez e escreva a password da base de dados duas vezes. Fica guardada encriptada e a ferramenta fecha.

## Em cada importação de SAF-T

| ✓ | Passo | O que escrever / verificar |
|---|---|---|
| ☐ | **1. SAF-T** exportado e guardado numa pasta (o relatório fica lá também) | |
| ☐ | **2. Base de dados certa:** no `config.xml`, `<clientCode>` = este cliente, `<year>` = este ano | ex.: `LEL` e `2026` → `LEL2026ACtb` |
| ☐ | **3. Cópia de segurança** da empresa no Sage | Sem cópia, não há execução real |
| ☐ | **4. Mais ninguém** está a criar clientes ou contas nessa empresa | |
| ☐ | **5. Teste (dry run):** `Run.bat` → escolher o SAF-T | |
| | `Is this the right client and year? [y/N]:` | **`y`** se `Client:`, `Year:` e `Database:` estão certos; senão Enter e corrigir o passo 2 |
| | `Dry run? Nothing will be written to the database. [Y/n]:` | **Enter** |
| ☐ | **6. Verificar** o `Entities_Report_DryRun.txt`: cada conta prevista está no grupo da letra certa e segue a última conta existente | Algo estranho → **parar** e chamar o IT |
| ☐ | **7. Execução real:** `Run.bat` → o mesmo SAF-T → **`y`** | |
| | `Dry run? …` | **`n`** |
| | `Was a Sage backup of this company made before this run? [y/N]:` | **`y`** (só se o passo 3 está feito) |
| ☐ | **8. Ler** o `Entities_Report.txt`: cada linha em `NOT Created`, `NOT Updated`, `Manually`, `External` e `Skipped` é trabalho para si | Ver [o relatório de exemplo](SAMPLE-REPORT-pt.md) |
| ☐ | **9. Criar à mão** no Sage os clientes e contas do passo 8 | |
| ☐ | **10. Importar o SAF-T** no Sage for Accountants | |
| ☐ | **11. Verificar** a conta genérica de clientes: sem faturas novas | Se houver → faltou um cliente, chamar o IT |

## Pare e chame o IT quando

- a consola mostra um erro em vez de `Successfully wrote … report file`;
- os números do teste parecem errados (letra errada, um salto, um número que já existe);
- o relatório tem linhas em **Entities NOT Created** ou **Entities NOT Updated**.

Envie-lhes o relatório **e** o ficheiro `.log` com o mesmo nome, da pasta do SAF-T.

> **Regras de ouro:** cliente e ano certos · cópia de segurança primeiro · teste primeiro · importação do SAF-T **no fim**.
