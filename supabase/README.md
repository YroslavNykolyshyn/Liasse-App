# Liasse App backend (Supabase)

Foundation for cloud storage and sync. The Android app can **sign in with Google**, but
does not sync yet: books are still read from and written to Room and local files only.

## Set up Google sign-in

1. **Google Cloud console:** set up the OAuth consent screen, then create two OAuth
   client IDs:
   - **Web application**. The app requests ID tokens for this one.
   - **Android**, package `com.liasse.mobile`, with the SHA-1 from
     `./gradlew signingReport`. Add another for your release or Play signing key.
2. **Supabase dashboard**, Authentication > Providers > Google: enable it and enter both
   client IDs, the web one first, plus the web client secret. Leave nonce checks on.
3. **`local.properties`** in the repository root (git-ignored):

       SUPABASE_URL=https://<ref>.supabase.co
       SUPABASE_PUBLISHABLE_KEY=sb_publishable_...
       GOOGLE_WEB_CLIENT_ID=<web client id>.apps.googleusercontent.com

Without all three values the app builds normally and Preferences shows no account card.

## Layout

| Path | Contents |
| --- | --- |
| `config.jsonc` | Local CLI configuration |
| `migrations/` | Tables, Row Level Security, `book-covers` storage bucket |
| `tests/database/` | pgTAP tests for constraints and per-user isolation |

## Run locally (needs Docker)

    npx supabase start
    npx supabase db reset     # apply migrations to a clean database
    npx supabase test db

## Deploy to a hosted project

Create a project in the Supabase dashboard, then:

    npx supabase login
    npx supabase link --project-ref <ref>
    npx supabase db push

Check that `db.major_version` in `config.jsonc` matches the hosted database.

The app may only ever contain the project URL and the **publishable** key. The
secret (service role) key bypasses Row Level Security and must stay out of the app
and the repository.

## Schema

| Room | Supabase |
| --- | --- |
| `book_genres` | `genres` |
| `book` | `books` |
| `reading_session` | `reading_sessions` |
| `book.coverPath` (device file) | `books.cover_object_path` (Storage object) |

Columns are the snake_case form of the Room fields. Every table also has `user_id`,
`created_at`, `updated_at`, `deleted_at` and `client_updated_at` (Room's `updatedAt`).

### Genres

One row per genre per user, keyed by `(user_id, id)`, and referenced by
`books.genre_id`. This matches the app, where predefined genres have slug ids
(`fantasy`) and custom ones have generated ids. A book can only reference its
owner's genre, and deleting a genre leaves the book without one.

## Before writing the sync client

1. **First sign-in.** Decide what happens to existing local books, and what happens to
   them when the user signs out or switches accounts.
2. **Deletes.** The app hard-deletes rows. Sync needs to set `deleted_at` instead
   (locally too, or in an outbox), otherwise deletions cannot reach other devices.
   Tombstones do not cascade: the client must handle a deleted book's sessions and
   a deleted genre's books.
3. **Conflicts.** The last writer wins, by the time of the edit on the device: send
   `client_updated_at` (epoch ms) with every upsert. An update with an older
   `client_updated_at` than the stored row is skipped without an error (the row is not
   returned and `updated_at` does not move); an equal one is applied, so retries are safe.
   Client times more than five minutes in the future are capped.
   Two offline devices can each start a session, and the second upload is rejected
   by the one-active-session index.
4. **Pull cursor.** `updated_at` is the start time of the writing transaction, so
   re-read a small overlap window when pulling changes.
5. **Account deletion** goes through the `delete-account` Edge Function, which removes the
   user's covers from Storage and then the auth user; the tables cascade. Deploy it with
   `npx supabase functions deploy delete-account`. It uses the service-role key that
   Supabase injects into the function, so the key never reaches the app.

## AI features

`recognize-cover` reads the title and author from a photo of a book cover with Google Gemini.
The app then looks the book up in Google Books itself.

- `POST {"image": "<base64 JPEG>"}` returns `title`, `author`, `limit` and `remaining`.
- `GET` returns only `limit` and `remaining`.
- Each user has 5 cover scans per calendar month (UTC), counted in `ai_usage`. Only the
  service role can read or change it. A scan is given back when the model fails.
- The photo is not stored or logged by the function.

Set it up once per project, after `npx supabase db push`:

    npx supabase secrets set GEMINI_API_KEY=<key>
    npx supabase functions deploy recognize-cover

The Gemini key must stay out of the app and the repository.

## Existing app issues that affect genre sync

Found while mapping the schema, and left unchanged:

- `BookGenre.toEntity()` and `BookGenreEntity.toDomain()` drop `isCustom`, so genres
  added by the user are stored with `isCustom = false`.
- `seedPredefinedGenres()` inserts only three genres, with the id as the name
  (`science_fiction`) and `isCustom = true`.

Fix these, including existing local rows, before uploading genres.
