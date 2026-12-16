# Logging

Write logs through `ILogger` (`sharedapp`, package `com.liasse.mobile.sharedapp.logger`). Don't call
`android.util.Log` directly in new code.

Today `LogcatLogger` is the only implementation and is bound in the app (`LoggerModule`).
Going through the interface lets us send logs to Firebase later without touching the
callers.

## Using it

Inject `ILogger` and pass a tag and a message:

```kotlin
class BookRepository @Inject constructor(private val logger: ILogger) {
    fun example(bookId: String) {
        logger.i(TAG, "Start saving book $bookId")
    }
}
```

| Method | Use for |
| --- | --- |
| `d` | Detail that is only useful while debugging, such as one line per item |
| `i` | Normal steps: the start and end of a flow |
| `w` | Something failed but the app recovers |
| `e` | Something failed and the user is affected |

Pass the exception as the last argument of `w` and `e`.

## Message format

- Start a flow with `START <what>` and finish it with `END <what>`.
- Name the item: its id, the table or the count. For example `Start saving book b1`.
- Never log personal data: no emails, names, titles, tokens or keys. Log ids and counts.

## Sync logs

Sync code uses `SyncLogger`, which wraps `ILogger`. Every line has the tag `Sync` and starts
with its flow:

- `[SYNC Trigger]` why a sync was requested
- `[SYNC Worker]` WorkManager runs
- `[SYNC Upload]` sending local changes
- `[SYNC Refresh]` pulling remote changes

Filter in logcat with `tag:Sync`.

## Adding a logger

Implement `ILogger` and provide it in `LoggerModule`. To use several at once, write one
that forwards each call to the others.
