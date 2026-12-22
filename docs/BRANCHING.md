# Branching

All work starts from `develop` and goes back to `develop` through a pull request.
`main` only receives releases.

## Branch names

| Kind of work | Name | Example |
| --- | --- | --- |
| Feature | `feature/LA-<pr number>_<short_description>` | `feature/LA-37_book_sync` |
| Bug fix | `bugfix/LA-<pr number>_<short_description>` | `bugfix/LA-31_add_extra_validation_to_input_fields` |
| Chore | `chore/<short_description>` | `chore/cleanup-gradle-dependencies` |

`<pr number>` is the number the pull request will get. Issues and pull requests share
one counter, so it is the number after the most recent one:

    gh api 'repos/YroslavNykolyshyn/Liasse-App/issues?state=all&per_page=1&sort=created&direction=desc' --jq '.[0].number'

Add 1 to that. The description is lowercase words joined with `_`, and is optional.

**For Claude:** every branch you create starts from the latest `develop` and is named
`feature/LA-<pr number>_<short_description>` or `bugfix/LA-<pr number>_<short_description>`.
Never create `claude/...` or `chore/...` branches. Commit and push your work to that new branch.

## Create a branch

    git fetch origin
    git checkout -b feature/LA-<pr number>_<short_description> origin/develop
    git push -u origin feature/LA-<pr number>_<short_description>

Always branch from the latest `develop`, not from another feature branch, unless the
work truly depends on it.

## Commits and pull request

- One pull request per step of work, on its own branch from `develop`.
- Start every commit message with that pull request's number, for example
  `LA-37 Add book upload`.
- Open the pull request against `develop`, titled with the same `LA-<number>`.
- Follow-up fixes after review use the same branch.

## Before every push and pull request

Check which branch you are on and where the push goes:

    git branch --show-current
    git status -sb

- The name must match the table above. If it doesn't, create a correctly named branch from the
  current one before the first push.
- Never push directly to `develop` or `main`.
- The branch must start from the latest `develop`, and the pull request must target `develop`.

**For Claude:** do this check before each push and before opening a pull request, and tell the user
the branch name. Cloud sessions start on a generated branch such as `claude/friendly-lovelace-tlj6u3`.
Don't push it: propose a name from the table and ask the user to confirm it. If the session only
allows pushes to the generated branch, say so and ask before pushing.
