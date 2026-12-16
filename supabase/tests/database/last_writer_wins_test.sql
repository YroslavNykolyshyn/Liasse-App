begin;
create extension if not exists pgtap with schema extensions;
set local search_path = public, extensions;

select plan(12);

insert into auth.users (id) values ('00000000-0000-0000-0000-00000000000a');

set local role authenticated;
set local request.jwt.claims = '{"sub":"00000000-0000-0000-0000-00000000000a","role":"authenticated"}';

-- The upsert the app sends.
create function pg_temp.upsert_genre(genre_name text, edited_at bigint, deleted timestamptz = null)
returns void language sql as $$
  insert into public.genres (id, name, client_updated_at, deleted_at)
  values ('poetry', genre_name, edited_at, deleted)
  on conflict (user_id, id) do update
    set name = excluded.name,
        client_updated_at = excluded.client_updated_at,
        deleted_at = excluded.deleted_at
$$;

create function pg_temp.genre() returns public.genres language sql as $$
  select * from public.genres where id = 'poetry'
$$;

select lives_ok($$select pg_temp.upsert_genre('Poetry', 1000)$$, 'a new row is inserted');
select is((pg_temp.genre()).client_updated_at, 1000::bigint, 'and keeps its client time');

-- Updates
select pg_temp.upsert_genre('Older', 500);
select is((pg_temp.genre()).name, 'Poetry', 'an older change does not overwrite a newer one');
select is((pg_temp.genre()).client_updated_at, 1000::bigint, 'and leaves the client time alone');

select pg_temp.upsert_genre('Newer', 2000);
select is((pg_temp.genre()).name, 'Newer', 'a newer change is applied');

select pg_temp.upsert_genre('Retry', 2000);
select is((pg_temp.genre()).name, 'Retry', 'a change with the same time is applied, so retries work');

select is_empty(
  $$update public.genres set name = 'Stale', client_updated_at = 1 where id = 'poetry' returning id$$,
  'a plain update with an older time is skipped too');

-- Deletes
select pg_temp.upsert_genre('Retry', 3000, now());
select pg_temp.upsert_genre('Edited offline', 2500);
select isnt((pg_temp.genre()).deleted_at, null, 'an older edit does not bring back a newer delete');

select pg_temp.upsert_genre('Restored', 4000);
select is((pg_temp.genre()).deleted_at, null, 'a newer edit brings back a deleted row');

-- Clock skew
select pg_temp.upsert_genre('Future', 9000000000000);
select ok(
  (pg_temp.genre()).client_updated_at <= (extract(epoch from now()) * 1000)::bigint + 5 * 60 * 1000,
  'a client time far in the future is capped at five minutes ahead');

-- Other tables use the same trigger.
insert into public.books (id, title, author, status, client_updated_at)
  values ('OL1W', 'Dune', 'Frank Herbert', 'to_read', 1000);
update public.books set title = 'Old title', client_updated_at = 10 where id = 'OL1W';
select is((select title from public.books where id = 'OL1W'), 'Dune', 'books keep the newest change');

insert into public.reading_sessions (id, book_id, started_at, start_page, client_updated_at)
  values ('s1', 'OL1W', 1, 0, 1000);
update public.reading_sessions set end_page = 99, client_updated_at = 10 where id = 's1';
select is((select end_page from public.reading_sessions where id = 's1'), null,
  'reading sessions keep the newest change');

select * from finish();
rollback;
