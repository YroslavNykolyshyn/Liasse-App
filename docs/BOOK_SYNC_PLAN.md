# Book sync plan

Goal: a signed-in user (Google via Supabase Auth) sees the same books, genres, reading
sessions and covers on every device, and the app keeps working offline.

## 1. Where things stand (`develop`, after LA-38)

**Ready**

- Google sign-in through Credential Manager and `supabase-kt` Auth (`AuthRepository`,
  Preferences account card). Config comes from `local.properties` and the app still builds
  without it (`CloudConfig.isConfigured`).
- Supabase schema (`supabase/migrations/20261213000000_initial_schema.sql`): `genres`,
  `books` and `reading_sessions` with a composite `(user_id, id)` key, server-set
  `updated_at` (usable as a pull cursor), `deleted_at` for tombstones, RLS on every table,
  and pgTAP tests.
- A private `book-covers` bucket with per-user folders and policies.
- Client-generated ids: UUIDs, Google Books volume ids for recommended books, and slugs for
  built-in genres. This means rows can be created offline and uploaded later.
- The genre data bugs listed in `supabase/README.md` were fixed in LA-37
  (`syncBuiltInGenres`, `isCustom` mapping).

**Missing or blocking**

| # | Gap | Where |
| --- | --- | --- |
| 1 | Room has no change tracking: no `updatedAt`, no dirty flag, no tombstones | `BookEntity`, `BookGenreEntity`, `ReadingSessionEntity` |
| 2 | Every delete is a hard delete, so other devices can't learn about it | `BookDao.deleteBook`, `BookGenreDao.deleteGenre`, `BookDao.deleteGenreById`, FK cascades |
| 3 | Many writes are bare `UPDATE` queries that a sync layer can't see | `toggleFavorite`, `markAsReading`, `moveToShelf`, `changeCurrentPage`, `setCurrentPageClamped`, `finishActive`, ... |
| 4 | `coverPath` is a device file path. Nothing uploads it or maps it to `cover_object_path` | `BookCoverStorage`, `BookRepository.saveBook` |
| 5 | The Supabase client installs only `Auth`. There's no Postgrest, Storage or serialization | `SupabaseModule`, `libs.versions.toml` |
| 6 | No conflict policy. Server rows are "last write to arrive wins" | schema |
| 7 | Nothing records which account the local data belongs to | none |
| 8 | The app isn't released yet, so the Room schema changes in place at `version = 1`, with no migration. Development installs need a reinstall or cleared data. Write real migrations from the first release on | `BookDatabase` |
| 9 | Two DAOs delete genres (`BookDao.deleteGenreById`, `BookGenreDao.deleteGenre`) | DAOs |
| 10 | No WorkManager dependency | Gradle |

## 2. Design

**Offline-first: Room stays the source of truth.** The UI keeps reading from Room flows
and never calls the network. A sync engine runs in the background, copying local changes
up and remote changes down.

```
UI → Repositories → Room (rows marked dirty)
                       ↑↓
                 SyncEngine (WorkManager)
           push dirty rows ↑   ↓ pull rows changed since cursor
                 Supabase Postgrest + Storage
```

### 2.1 Local change tracking (Room schema)

Add these columns to `book`, `book_genres` and `reading_session`:

| Column | Type | Meaning |
| --- | --- | --- |
| `updatedAt` | `Long` | Client time of the last local edit (epoch ms) |
| `deletedAt` | `Long?` | Tombstone. The row stays until the delete is pushed |
| `dirty` | `Boolean` | Has changes that haven't been pushed |

`book` also gets `coverObjectPath: String?` (the remote object) and keeps `coverPath`
(the local cache file).

New table `sync_meta(key TEXT PRIMARY KEY, value TEXT)`, or DataStore, stores:

- `owner_user_id`: the account the local rows belong to
- one pull cursor per table (`genres`, `books`, `reading_sessions`)
- `last_sync_at` and `last_sync_error`, for the UI

Rules every DAO write has to follow:

- Every insert and update sets `dirty = 1` and `updatedAt = :now`. Pass `now` in from the
  repository and don't read the clock inside SQL, so tests stay deterministic.
- Every read query adds `WHERE deletedAt IS NULL`. Joins in `BookWithGenre` and
  `ActiveSessionWithBook` need this too.
- A delete becomes a soft delete, and the cascades have to be done by hand because FKs no
  longer fire:
  - Delete book: tombstone the book and its sessions, then delete the local cover file.
  - Delete genre: tombstone the genre and set `genreId = NULL, dirty = 1` on its books.
- After a successful push, hard-delete tombstones that are no longer dirty.
- Merge the two genre-delete methods into one.

There's no migration because the app isn't released: the columns are added to the version 1
schema. New rows start dirty, so the first sync uploads everything on the device. Commit the
regenerated `schemas/.../1.json`.

### 2.2 Conflict policy: last writer wins by client edit time

For a personal library app this is enough, and simple to reason about.

Server migration (new file, e.g. `20261220000000_sync_lww.sql`):

- Add `client_updated_at bigint not null default 0` to all three tables.
- Add a `BEFORE UPDATE` trigger: if `new.client_updated_at < old.client_updated_at`, keep
  the old row (`return old`). A stale upload from a device that was offline then can't
  overwrite a newer edit.
- Extend `supabase/tests/database/schema_and_rls_test.sql` to cover the trigger.

Client side:

- Push sends `client_updated_at = updatedAt`.
- Pull applies a remote row unless the local row is dirty and `local.updatedAt >
  remote.client_updated_at`. In that case the local change is kept and pushed next.

**Special case: one active reading session.** Two offline devices can each start a
session, and the server's partial unique index rejects the second upload with `23505`. On
that error, end the local session (`endedAt = startedAt`, or the remote session's start)
and push it again. Starting a session already ends any other one locally
(`finishActive`), so the result matches what a single device would do.

**Special case: custom genre name clash.** If two devices create "Poetry" offline, the
second upload breaks `genres_user_name_key`. On that error, fetch the existing remote
genre by name, move local books to its id (`moveBooksToGenre`, marking them dirty), and
drop the local duplicate. This is the same merge that `syncBuiltInGenres` already does.

### 2.3 Sync engine

Put the sync code in a `:sync` module. Put the network code in `api/.../cloud/`.

- `RemoteSyncDataSource` (api): `@Serializable` DTOs that mirror the Supabase columns
  (snake_case), plus `upsert(table, rows)` (`onConflict = "user_id,id"`, `user_id` left to
  its `auth.uid()` default), `fetchChanged(table, since, limit)`, `uploadCover`,
  `downloadCover` and `deleteCover`.
- `SyncEngine.sync()` takes a mutex so only one run happens at a time:
  1. Do nothing if the user isn't signed in or `CloudConfig` isn't configured.
  2. **Push**, in FK order: genres, then books, then sessions. For each table, read the
     dirty rows in batches of about 200 and upsert them, tombstones included.
     - Clear `dirty` with a compare-and-clear,
       `UPDATE ... SET dirty = 0 WHERE id = :id AND updatedAt = :snapshotUpdatedAt`, so an
       edit made during the upload isn't lost.
     - If one row fails a check constraint (`23514`, for example an empty title), log it,
       keep it dirty, and continue with the rest. One bad row mustn't block the queue.
  3. **Pull**, in the same order. Run
     `select * where updated_at > cursor - 2 min order by updated_at limit 1000` (the
     overlap is there because `updated_at` is the transaction start time), page until a
     page comes back short, and apply each page in one Room transaction using §2.2.
     - A remote tombstone hard-deletes the local row and its cover file.
     - Save the cursor as the largest `updated_at` seen.
  4. Covers: see §2.4.
  5. Save `last_sync_at`. If the error is an auth error, stop and let `AuthState` handle
     it.
- Unit-test `SyncEngine` against an in-memory Room database and a fake
  `RemoteSyncDataSource`. Cover offline edits on two "devices", deletes, the genre clash
  and the active-session clash.

### 2.4 Covers

- Upload a cover before pushing its book. The object name is
  `<user_id>/<book_id>/<uuid>.jpg`, and it's written to `coverObjectPath` in the same
  push. A new file name for every change avoids stale caches and allows best-effort
  deletion of the old object.
- On pull, if `cover_object_path` is set and differs from the local one, or the local
  file is missing, download it into `filesDir/covers` and set `coverPath`.
- Delete the remote object when a book is deleted or its cover is replaced. Do this
  best-effort; leaked objects can be cleaned up later.
- Covers are large, so download them on demand or behind an "unmetered" constraint when
  there are many.

### 2.5 When to sync

Add `androidx.work:work-runtime-ktx` and `hilt-work`.

| Trigger | How |
| --- | --- |
| Sign-in completed | Immediate one-time work |
| Local write | Repositories call `SyncScheduler.requestSync()`: unique one-time work, 10 s delay, `REPLACE` (acts as a debounce), `NetworkType.CONNECTED`. Page turns during a session happen often, so the debounce matters |
| App start or foreground | One-time work |
| Background | Periodic work every 12 h |
| User | "Sync now" in Preferences plus a "Last synced ..." line |

**Queue.** The queue of items waiting to upload is the `dirty = 1` rows in Room. It survives
restarts, so no separate queue table is needed. `SyncCoordinator` watches the dirty count
and, only while the device is online (`INetworkMonitor`), asks for a sync 5 s after the last
change. Changes made offline wait, and are sent as soon as the device is online again.

**Refresh (pull).** A sync always pushes and then pulls, so these triggers also refresh:
sign-in, coming back online, the app returning to the foreground (at most once every
5 minutes, and only while online), the 12 h periodic work and "Sync now".

Supabase Realtime for live updates can come later. It isn't needed for correctness.

### 2.6 Account lifecycle

These are product decisions. Recommendations:

- **First sign-in on a device with local data, `owner_user_id` unset:** merge. Claim the
  rows (`owner_user_id = uid`) and push them all. Built-in genres share slug ids, so they
  merge without conflict.
- **Sign-in as a different account than `owner_user_id`:** confirm first, then wipe the
  local DB and covers and pull. Never merge one account's books into another's.
- **Sign-out:** run a final push if online, then ask "Keep books on this device?". The
  default should remove them. Keeping them leaves the device in the "different account"
  case above at the next sign-in.
- **Account deletion:** Google Play requires an in-app option for apps with accounts. Use
  an Edge Function with the service-role key that deletes the user's Storage objects and
  then the auth user; the tables cascade. The README already notes that Storage isn't
  cleaned up.
- `AuthRepository` maps `RefreshFailure` to `SignedIn`. That's fine for the UI, but the
  sync engine has to treat 401s as "retry later" and not as data errors.

## 3. Implementation steps (one ticket or PR each)

1. **LA-39 Local change tracking.** The `updatedAt`, `deletedAt` and `dirty` columns (no
   migration, app unreleased), soft deletes, read filters and the unified genre delete. No
   network. The app should behave exactly as before, which the DAO tests show.
2. **LA-40 Server LWW.** The `client_updated_at` migration, the trigger and pgTAP tests.
   Apply with `npx supabase db push`.
3. **LA-41 Remote data source.** Add `postgrest-kt`, `storage-kt` and the kotlinx
   serialization plugin. Install Postgrest and Storage in `SupabaseModule`. Add the DTOs,
   mappers and `RemoteSyncDataSource`.
4. **LA-42 Sync engine.** Push and pull for genres, books and sessions, the conflict
   rules, the clash handling and the fake-remote unit tests.
5. **LA-43 Scheduling and account lifecycle.** WorkManager with Hilt, triggers, the
   `owner_user_id` handling for first sign-in, account switch and sign-out, and the
   Preferences sync status and "Sync now".
6. **LA-44 Cover sync.** Upload, download and delete, plus migrating existing local
   covers on first sync.
7. **LA-45 Hardening.** Account deletion Edge Function, error reporting, metered-network
   handling and optional Realtime.

Steps 1 and 2 don't depend on each other and can run in parallel. Each step can be
released alone, because sync stays off until step 5 wires it to sign-in.

## 4. Decisions for you

1. Sign-out: remove local books (recommended) or keep them?
2. Conflicts: last writer wins by edit time (recommended) or something finer, such as
   merging per field?
3. Covers: sync them all (recommended) or only on Wi-Fi?
4. Sync settings and preferences (`SettingsRepository`) too? This plan leaves them
   device-local.
