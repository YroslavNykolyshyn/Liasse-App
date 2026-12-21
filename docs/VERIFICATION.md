# Verification

Keep checks during development short.

- Don't take screenshots of the app, from a device, an emulator or Robolectric.
- Don't run long builds such as `./gradlew assembleDebug` or `./gradlew testDebugUnitTest`
  across all modules.
- Compile only the modules you changed, for example `./gradlew :ui:stats:compileDebugKotlin`.
- Run only the tests of the modules you changed, for example
  `./gradlew :ui:stats:testDebugUnitTest`.
- Run ktlint only on the modules you changed, for example `./gradlew :ui:stats:ktlintCheck`.

**For Claude:** run a full build, a full test run or a screenshot only when the user asks for it.

## When tests fail

A test that fails after a code change usually shows a bug in that change, not in the test.

- Don't change, delete, skip or loosen an existing test to make it pass.
- Find the root cause of the failure and fix the code.
- If the test itself looks wrong, or the change is meant to change the behaviour it checks,
  say so and ask before changing the test.

**For Claude:** when a test fails, report the failure and its root cause, and fix the code.
Change a test only after the user agrees.
