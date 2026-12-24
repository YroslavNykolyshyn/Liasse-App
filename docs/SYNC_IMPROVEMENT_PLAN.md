# Sync improvement plan

Goal: make the existing sync (`sync/`, `api/.../cloud/sync/`, `SyncDao`) safe against the
bugs found in the December 2026 review, without changing its design: Room stays the source
of truth, rows carry `dirty` / `updatedAt` / `deletedAt`, the server keeps the newest
`client_updated_at`, and the client pulls rows changed since a cursor.

The review compared this sync with an outbox-based engine in another project. Two ideas from
it are worth adopting: sorting errors by kind before deciding what to do, and keeping a sync
status on every unsynced row. Its outbox of operations, server-generated ids, page-number
refreshes and event bus are not adopted: client ids with idempotent upserts are safer here.

## 1. Findings this plan fixes

**Confirmed bugs**

| # | Bug | Evidence |
| --- | --- | --- |
| B1 | One cover the bucket refuses (over 10 MB) blocks every sync. Storage errors are never turned into `RemoteRejectedException`, so they escape `sync()`, and covers upload before any row | `SupabaseSyncDataSource.kt:59-61`, `SyncEngine.kt:108, 152-157`, `20261213000100_book_cover_storage.sql:6` |
| B2 | Endless sync loop while any row stays dirty. The dirty count is observed without `distinctUntilChanged`, Room re-emits it on every write, and every pull rewrites at least the newest row (the 2-minute overlap) | `SyncCoordinator.kt:101-107`, `SyncEngine.kt:325, 339-342` |
| B3 | Genre names that differ only in case are merged back and forth between devices, and books lose their genre. Room looks names up with `NOCASE`, the server index is case-sensitive, and `mergeGenreInto` hard-deletes the loser without telling the server | `SyncDao.kt:36, 104-109`, `BookDao.kt:184`, `20261213000000_initial_schema.sql:37-39`, `SyncEngine.kt:364-369, 386-388` |

**Risks**

| # | Risk | Evidence |
| --- | --- | --- |
| R1 | A device clock that is behind, or jumps back, silently loses edits | `ReadingSessionRepository.kt:25, 31`, `SyncEngine.kt:252` |
| R2 | Skipped rows are marked clean before they are re-fetched; a failure in between leaves the losing version locally | `SyncEngine.kt:227-228, 251-254` |
| R3 | Every Postgrest error, auth and permission included, counts as a bad row: N+1 requests per batch, rows stay dirty, sync reports success | `SupabaseSyncDataSource.kt:81-83`, `SyncEngine.kt:229-247` |
| R4 | Rejected rows are retried forever and never shown to the user beyond a count | `SyncEngine.kt:236-242` |
| R5 | All skipped ids go into one `id=in.(...)` request, which can exceed the URL limit | `SyncEngine.kt:222, 253`, `SupabaseSyncDataSource.kt:86-91` |
| R6 | A child pulled before its parent loses its genre or is dropped; only the overlap repairs it | `SyncEngine.kt:386-388, 410-414` |
| R7 | Two devices uploading a cover for the same book: one deletes the other's new object | `SyncEngine.kt:162, 187-197` |

## 2. Steps

One pull request per step, each on its own `feature/LA-<number>_...` or
`bugfix/LA-<number>_...` branch from `develop` (see [Branching](BRANCHING.md)).
Steps 1 to 3 come first and in this order; later steps are independent.

### Step 1 (P0) — A refused cover must not block sync (B1)

- `SupabaseSyncDataSource`: wrap `uploadCover`, `downloadCover`, `listCovers` and
  `deleteCovers` the same way as `upsert`. A storage `RestException` with a 4xx status
  becomes `RemoteRejectedException`; network errors (`HttpRequestException`, timeouts) still
  propagate so the worker retries.
- `SyncEngine.uploadCovers`: a rejected cover is logged and skipped, and the book is still
  pushed without a `coverObjectPath`. Mark the failure so the same file is not uploaded again on
  every sync: `book.refusedCoverPath` keeps the refused file and `book.coverRetryAt` allows one
  retry a day. A newly picked cover is uploaded at once.
- Fix the cause as well: re-encode covers to JPEG with a size cap (for example 1600 px on the
  long side) before upload, in `BookCoverStorage`. Object names already end in `.jpg`, but
  the bytes are currently copied as picked (PNG, HEIC, ...).
- Tests (`SyncEngineTest`): the fake's `uploadCover` throws a rejection → rows are still pushed
  and pulled, the book stays without a remote cover, the next sync does not upload it again.

Done when: no cover can make `sync()` throw except for network errors.

### Step 2 (P0) — Per-row sync status, backoff, and no loop (B2, R4)

- Add to `book`, `book_genres` and `reading_session`:

  | Column | Type | Meaning |
  | --- | --- | --- |
  | `syncAttempts` | `Int` | Failed pushes of the rejected version |
  | `syncError` | `String?` | Last rejection code, for example `23514` |
  | `rejectedVersion` | `Long?` | The `updatedAt` of the version the server rejected |
  | `nextSyncAt` | `Long?` | Do not push that version again before this time |

  Room is still at `version = 1` and unreleased, so change the schema in place (see
  [Book sync plan](BOOK_SYNC_PLAN.md), gap 8).
- `SyncDao.genresToPush/booksToPush/sessionsToPush(now)`: `WHERE dirty = 1 AND
  (rejectedVersion IS NULL OR rejectedVersion != updatedAt OR nextSyncAt <= :now)`.
- On rejection: `syncAttempts + 1` (or `1` for a new version), `syncError = code`,
  `rejectedVersion = updatedAt`, `nextSyncAt = now + backoff`, with backoff doubling from
  1 minute up to 24 hours. `markClean` clears all four.
- A local edit changes `updatedAt`, so the row no longer matches `rejectedVersion` and is pushed
  at once. No local write has to reset the columns.
- `SyncCoordinator.pushPendingChangesWhileOnline`: observe the count and latest `updatedAt` of
  rows not waiting after a rejection, add `distinctUntilChanged()`, and request a sync only when
  that changes.
- Tests: `SyncCoordinatorTest` with a rejected row → `requestSync` is not called again by other
  writes; `SyncEngineTest` → backoff grows, a local edit resets it.

Done when: a permanently rejected row causes no extra syncs and is retried with backoff.

### Step 3 (P1) — Sort errors by kind (R3)

Map server errors in `SupabaseSyncDataSource` into three kinds:

| Kind | Examples | What the engine does |
| --- | --- | --- |
| Row rejected | Postgres classes `22` and `23` (data, constraint, unique, foreign key) | Retry that batch row by row, mark the row failed (step 2), continue |
| Not allowed | `42501`, JWT and auth errors, HTTP 401 / 403 | Stop the sync, return a new `SyncResult.NotAllowed`, do not mark rows |
| Temporary | Network errors, 5xx, anything else | Throw, so `SyncWorker` retries with WorkManager backoff |

- Only "row rejected" triggers the row-by-row fallback in `pushTable`.
- Set an explicit backoff on `SyncWorker` requests in `WorkManagerSyncScheduler`.
- Tests: each kind against the fake data source; `RemoteRowsJsonTest`-style unit test for the
  mapping.

Done when: an expired session or a server outage never marks rows as rejected.

### Step 4 (P1) — One rule for genre names (B3)

- Decide case-insensitive uniqueness everywhere, because the app already behaves that way
  (`getGenreByName` and `getOtherGenreByName` use `NOCASE`).
- Room: `@ColumnInfo(collate = ColumnInfo.NOCASE)` on `BookGenreEntity.name`, so the unique
  index uses the same rule as the lookups.
- Server: a new migration that first resolves existing case-only duplicates per user (keep the
  oldest, move books to it, tombstone the others), then replaces `genres_user_name_key` with a
  unique index on `(user_id, lower(name)) WHERE deleted_at IS NULL`. Add a pgTAP test in
  `supabase/tests/`.
- `findGenreByName`: compare case-insensitively (`ilike` with `%` and `_` escaped).
- `SyncDao.mergeGenreInto`: tombstone the merged-away genre (`deletedAt = now, dirty = 1`)
  instead of deleting it, so other devices and the server learn about it. Free its name with a
  printable suffix such as `" (<id>)"`, like `syncBuiltInGenres` does: Postgres `text` cannot
  store the `\u0000` used today, so pushing such a tombstone would be rejected.
- Tests: two devices create "sci-fi" and "Sci-Fi" offline, both sync twice → one genre, all
  books keep it.

Done when: case-only duplicates converge to one genre on every device.

### Step 5 (P2) — Re-fetch skipped rows safely (R2, R5)

- In `pushTable`, per batch: upload, compute the skipped ids, fetch them
  (`booksByIds` and so on, chunked by 100), then in one transaction mark the written rows clean
  and apply the fetched server rows. If the fetch fails, skipped rows stay dirty and are handled
  on the next sync.
- Log skipped rows at warn level with their count, because each one is a local edit that lost.
- Tests: the fetch of skipped rows fails → those rows stay dirty and are fixed on the next
  sync; a batch with more than 100 skipped ids.

### Step 6 (P2) — Time that only moves forward (R1)

- Inject `Clock` wherever a write takes the time: `ReadingSessionRepository` and any other
  `System.currentTimeMillis()` in `data/model`.
- In the DAO writes, set `updatedAt = MAX(:now, updatedAt + 1)` (and the same in
  `BookDao.saveBook`), so a later edit always has a newer timestamp than the earlier one.
- Tests: a clock that goes back → the newer local edit still wins on push.

### Step 7 (P2) — Parents before children on pull (R6)

- `applyBook`: when `genreId` is not known locally, fetch that genre by id and apply it first;
  clear `genreId` only if the server does not have it either.
- `applySession`: same with the book.
- Tests: a page of books that references a genre created after the genre pull.

### Step 8 (P2) — Cover clean-up race (R7)

- `removeStaleCovers`: delete only objects older than the one being kept (the storage list
  returns creation times), so a cover uploaded by another device at the same moment survives.
- `downloadCovers`: after three refused downloads of a missing object, stop downloading it
  (`book.coverDownloadFailures`) instead of retrying on every sync. The book keeps its
  `coverObjectPath`, so a pull does not bring the same path back and restart the retries; a new
  path from the server resets the count. Network errors are not counted.

### Step 9 (P3) — Show sync problems

- `SyncStatus`: add the number of failed rows and the last error kind.
- Preferences: an "Unsynced changes" screen listing failed rows with their reason, with retry
  and discard actions. Discard pulls the server version of the row.
- One summary log line per sync through `SyncLogger`: duration, rows pushed, skipped,
  rejected, pulled, covers moved.

### Step 10 (P3, optional) — Split `SyncEngine`

After steps 1 to 8, move covers, push and pull into separate classes behind `SyncEngine`
(432 lines today mix all three). No behaviour change; the existing tests must pass unchanged.

## 3. Verification

Follow [Verification](VERIFICATION.md): compile and test only the changed modules, for example
`./gradlew :sync:testDebugUnitTest`, `:api:testDebugUnitTest` and
`:data:database:compileDebugKotlin`, plus `ktlintCheck` on those modules. Server migrations
also run the pgTAP tests in `supabase/tests/`.

## 4. Tests still missing today

- Cover upload refused, cover download missing for good.
- Auth and permission errors during push.
- A permanently rejected row and the coordinator's reaction to it.
- Genre names that differ only in case, on two devices.
- A device clock behind the server, and a clock that goes back.
- A failure between push batches, and more than 200 dirty rows.
- Cancellation in the middle of a sync, including `syncBeforeSignOut` timing out.
