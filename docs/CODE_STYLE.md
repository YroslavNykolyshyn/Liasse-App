# Code style

## Formatting

Kotlin code is checked with [ktlint](https://pinterest.github.io/ktlint/), using the rules in
`.editorconfig` (`ktlint_official` style with seven rules off, 120 columns, trailing commas allowed).

- Check a module: `./gradlew :ui:stats:ktlintCheck`
- Fix what can be fixed automatically: `./gradlew :ui:stats:ktlintFormat`

There is no baseline: every violation fails the check. Fix the code, and don't add a
`ktlint-baseline.xml`.

## Comments

Write clean code that explains itself through names and structure, not comments.

- Don't add a comment or KDoc to every class, method or property.
- Add a comment only when the code can't say it: a non-obvious reason, a workaround,
  or a constraint from outside the code.
- Keep a comment clear and short, usually one line. Say why, not what.
- Don't leave commented-out code, or comments that repeat the code.

**For Claude:** before adding a comment, ask whether to add it, and show the text you
propose.
