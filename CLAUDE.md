# Liasse App

Follow these project guides:

- [Code style](docs/CODE_STYLE.md): no comments by default; ask before adding one.
- [Branching](docs/BRANCHING.md): before every push or pull request, check that the branch is named
  `feature/LA-<number>_<short_description>` (or `bugfix/`, `chore/`), not a generated `claude/...` name.
- [Logging](docs/LOGGING.md): log through `ILogger`, not `android.util.Log`.
- [Verification](docs/VERIFICATION.md): no screenshots and no full builds; compile and test only the changed modules; when tests fail, fix the code, not the tests.
