# Branching

All work starts from `develop` and goes back to `develop` through a pull request.
`main` only receives releases.

## Branch names

| Kind of work | Name | Example |
| --- | --- | --- |
| Feature | `feature/BC-<pr number>_<short_description>` | `feature/BC-37_book_sync` |
| Bug fix | `bugfix/BC-<pr number>_<short_description>` | `bugfix/BC-31_add_extra_validation_to_input_fields` |
| Chore | `chore/<short_description>` | `chore/cleanup-gradle-dependencies` |

`<pr number>` is the number the pull request will get. Issues and pull requests share
one counter, so it is the number after the most recent one:

    gh api 'repos/YroslavNykolyshyn/BookCritic/issues?state=all&per_page=1&sort=created&direction=desc' --jq '.[0].number'

Add 1 to that. The description is lowercase words joined with `_`, and is optional.

## Create a branch

    git fetch origin
    git checkout -b feature/BC-<pr number>_<short_description> origin/develop
    git push -u origin feature/BC-<pr number>_<short_description>

Always branch from the latest `develop`, not from another feature branch, unless the
work truly depends on it.

## Commits and pull request

- One pull request per step of work, on its own branch from `develop`.
- Start every commit message with that pull request's number, for example
  `BC-37 Add book upload`.
- Open the pull request against `develop`, titled with the same `BC-<number>`.
- Follow-up fixes after review use the same branch.
