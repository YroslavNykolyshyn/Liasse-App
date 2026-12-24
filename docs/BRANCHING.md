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

## Wait for earlier pull requests

Merge pull requests in number order. Before creating a branch, check for open pull requests
with a lower number:

    gh api 'repos/YroslavNykolyshyn/Liasse-App/pulls?state=open&base=develop' --jq '.[] | "\(.number) \(.title)"'

If there is one, wait until it is merged into `develop`, then fetch and create the new branch
from the updated `develop`. A branch created earlier still has the old code, so it can bring
back what the earlier pull request already fixed or removed.

If an earlier pull request is merged while your branch is open, rebase your branch onto the
new `develop` before merging it:

    git fetch origin
    git rebase origin/develop
    git push --force-with-lease

**For Claude:** if an earlier pull request is still open, don't create the branch. Name the open
pull request, ask the user to merge it, and start only after it is merged or the user says not
to wait. Before opening or updating a pull request, fetch `develop` again and rebase if it moved.

## Commits and pull request

- One pull request per step of work, on its own branch from `develop`.
- Start every commit message with that pull request's number, for example
  `LA-37 Add book upload`.
- Open the pull request against `develop`, titled with the same `LA-<number>`.
- Follow-up fixes after review use the same branch.
