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
