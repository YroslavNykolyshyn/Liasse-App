---
description: Switch to the latest develop branch
allowed-tools: Bash(git status:*), Bash(git fetch:*), Bash(git checkout:*), Bash(git switch:*), Bash(git pull:*), Bash(git log:*)
---

Switch this checkout to the latest `develop` branch:

1. Run `git status --short`. If there are uncommitted changes, stop and ask me what to do with them (commit, stash or discard). Do not touch them yourself.
2. Run `git fetch origin develop`.
3. Run `git checkout develop` (it creates the local branch tracking `origin/develop` if it does not exist yet).
4. Run `git pull --ff-only origin develop`.
5. Reply with one line: the current branch and its latest commit (`git log -1 --oneline`).
