---
name: commit
description: 'Write and create a git commit that follows this project''s convention (English, imperative subject with no type prefix, first-person body, e.g. "Treat a NULL client account as missing"), after a secrets/client-data check and a build. Use whenever the user asks to commit, or before committing any change in this repository.'
argument-hint: "[short hint about the change]"
allowed-tools: Bash(git status *) Bash(git diff *) Bash(git log *) Bash(git branch *) Bash(git add *) Bash(git restore --staged *) Bash(git commit *) Bash("/c/Program Files/JetBrains/IntelliJ IDEA 2024.3.2.2/plugins/maven/lib/maven3/bin/mvn" *)
---

# Commit

## Current state

- Branch: !`git branch --show-current`
- Status:
!`git status --short`
- Staged diff summary:
!`git diff --cached --stat`

Arguments from the user (may be empty): $ARGUMENTS

## 1. Check the branch

- Commits go on a `feature/<slug>` branch, not on `main`. If the current branch is `main`, stop and propose
  creating a feature branch first (`git switch -c feature/<slug>`).

## 2. Decide what goes into the commit

- If nothing is staged, propose which changed files belong together and stage them by path
  (`git add <path> ...`). Never use `git add -A`, `git add .` or `git commit -a` without showing the list first.
- One commit = one logical change. If the staged changes mix unrelated work, suggest splitting them.
- **Client data and secrets check.** Block the commit and ask the user to unstage if any of these is staged:
  - anything under `src/Files/` other than `Run.bat` and `EntidadesSage.ahk` (real SAF-T files, exports, reports);
  - `config.xml` from `%APPDATA%\EntitiesCreator`, `.idea/dataSources*`, `.idea/workspace.xml`;
  - `*.jar`, `target/`, `out/`, `dependency-reduced-pom.xml`;
  - diff content with real passwords, connection strings with credentials, real database names
    (`<CODE><YEAR>ACtb`), or real client NIFs/names. Placeholders like `DataBaseAccessPassword` are fine.

## 3. Build

- If Java code or `pom.xml` is staged, run
  `"/c/Program Files/JetBrains/IntelliJ IDEA 2024.3.2.2/plugins/maven/lib/maven3/bin/mvn" -q package`
  (no `clean`: OneDrive locks `target/test-classes`).
- Docs-only changes: no build needed.
- If the build fails, show the error and ask whether to fix it first. Never commit a failing build without
  explicit consent. Never use `--no-verify`.

## 4. Docs check

If code behaviour changed, check that `README.md`, `README-pt.md`, `RUNBOOK.md` and `RUNBOOK-pt.md` were updated
together (EN and PT in sync, risk register and "Planned changes" included). If not, point it out before committing.

## 5. Write the message

```
<Imperative summary>

<First-person explanation of what I changed and why, the risk ID or backlog
item it addresses, and any trade-offs. Wrap at 72 columns. Omit for trivial
commits.>

Refs: #<issue>
```

- Subject: English, imperative mood ("Add", "Remove", "Fix"), starts with a capital letter, **no type prefix**
  (no `feat:`, `fix:`, `chore:`, no scope), ≤ 72 characters, no trailing period.
- Body: **first person** ("I added…", "I removed…", "I kept…"). Explain what changed and **why**, not a list of
  files. Mention risk IDs when relevant (e.g. "This fixes T2."). If a change breaks existing setups (e.g. a config
  tag removed), say so clearly in the body.
- `Refs: #<issue>` only when a GitHub issue exists. Don't invent numbers.
- **No AI attribution**: no `Co-Authored-By: Claude`, no "Generated with Claude Code", no `AI-assisted`.

Good:

```
Treat a NULL client account as missing

I changed hasClientAccount so that a NULL CConC counts as "no client
account" instead of crashing the run. This fixes T2.
```

Bad: `fix: treat NULL client account`, `fixed stuff`, `Update files.`, a body that says "This commit adds…"

## 6. Confirm and commit

1. Show the staged files and the full message. Wait for the user's approval (a human reviews every commit).
2. Commit with one `-m` per paragraph.
3. Show `git log -1 --stat`.
4. Do **not** push. Pushing is a separate step the user asks for (and it asks for permission).
5. Never amend or rebase commits that have already been pushed.
