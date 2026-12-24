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

## Don't lose earlier fixes

A conflict resolved the wrong way can silently remove a fix that is already in `develop`. #61 did
this: it kept its own side of a conflict and dropped the scanner sheet fix from #60.

- Resolve a conflict by keeping both changes: the fix from `develop` and your own work. Never take
  a whole side without reading the other one.
- For each conflicting file, read what changed in `develop` and why:
  `git log -p <old base>..origin/develop -- <file>`.
- After a rebase or merge, read the whole diff with `git diff origin/develop`. Every removed or
  restored line has to belong to your task.
- Run the tests of the changed modules again after resolving conflicts.
- Undo an earlier pull request only on purpose, and say so in the description, for example
  "Reverts #85".
- After a branch was rebased and force-pushed, don't merge or pull it into an old local copy, because
  that adds every commit twice. With no local work on it, reset the copy instead:
  `git fetch origin`, then `git reset --hard origin/<branch>`.

**For Claude:** when a conflict touches code from an earlier pull request, name that pull request
and say how its change was kept. If both changes can't be kept, ask before dropping one.

## Commits and pull request

- One pull request per step of work, on its own branch from `develop`.
- Start every commit message with that pull request's number, for example
  `LA-37 Add book upload`.
- Open the pull request against `develop`, titled with the same `LA-<number>`.
- Follow-up fixes after review use the same branch.
