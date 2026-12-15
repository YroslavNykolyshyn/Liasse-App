begin;
create extension if not exists pgtap with schema extensions;
set local search_path = public, extensions;

select plan(22);

insert into auth.users (id) values
  ('00000000-0000-0000-0000-00000000000a'),
  ('00000000-0000-0000-0000-00000000000b');

select is(
  (select count(*)::int from pg_class
    where oid in ('public.genres'::regclass, 'public.books'::regclass, 'public.reading_sessions'::regclass)
      and relrowsecurity),
  3, 'RLS is enabled on every table');

-- Signed out
set local role anon;
select throws_ok('select * from public.books', '42501', null, 'anon cannot read books');
select throws_ok('select * from public.genres', '42501', null, 'anon cannot read genres');

-- User A
set local role authenticated;
set local request.jwt.claims = '{"sub":"00000000-0000-0000-0000-00000000000a","role":"authenticated"}';

select lives_ok($$insert into public.genres (id, name) values ('fantasy', 'Fantasy')$$, 'A adds a genre');
select lives_ok($$insert into public.books (id, title, author, genre_id, status)
  values ('OL1W', 'Dune', 'Frank Herbert', 'fantasy', 'reading')$$, 'A adds a book without sending user_id');
select lives_ok($$insert into public.reading_sessions (id, book_id, started_at, start_page)
  values ('s1', 'OL1W', 1, 0)$$, 'A starts a session');
select throws_ok($$insert into public.reading_sessions (id, book_id, started_at, start_page)
  values ('s2', 'OL1W', 2, 0)$$, '23505', null, 'only one session can be active');
select throws_ok($$insert into public.books (id, title, author, status)
  values ('x', 'X', 'Y', 'lost')$$, '23514', null, 'unknown status is rejected');
select lives_ok($$insert into storage.objects (bucket_id, name)
  values ('book-covers', '00000000-0000-0000-0000-00000000000a/dune.jpg')$$, 'A uploads a cover');

update public.books set updated_at = '2000-01-01' where id = 'OL1W';
select ok((select updated_at > '2020-01-01' from public.books where id = 'OL1W'),
  'clients cannot set updated_at');

-- User B
set local request.jwt.claims = '{"sub":"00000000-0000-0000-0000-00000000000b","role":"authenticated"}';

select is((select count(*)::int from public.books), 0, 'B cannot see A''s books');
select is_empty($$update public.books set title = 'Mine' returning id$$, 'B cannot update A''s books');
select is_empty($$delete from public.books returning id$$, 'B cannot delete A''s books');
select throws_ok($$insert into public.books (user_id, id, title, author, status)
  values ('00000000-0000-0000-0000-00000000000a', 'y', 'T', 'A', 'none')$$,
  '42501', null, 'B cannot write rows for A');
select throws_ok($$insert into public.books (id, title, author, genre_id, status)
  values ('z', 'T', 'A', 'fantasy', 'none')$$, '23503', null, 'B cannot reference A''s genre');
select lives_ok($$insert into public.books (id, title, author, status)
  values ('OL1W', 'Dune', 'Frank Herbert', 'to_read')$$, 'B can hold the same book id');
select is((select count(*)::int from storage.objects where bucket_id = 'book-covers'), 0,
  'B cannot see A''s covers');
select throws_ok($$insert into storage.objects (bucket_id, name)
  values ('book-covers', '00000000-0000-0000-0000-00000000000a/evil.jpg')$$,
  '42501', null, 'B cannot upload into A''s folder');

-- User A: foreign key behaviour
set local request.jwt.claims = '{"sub":"00000000-0000-0000-0000-00000000000a","role":"authenticated"}';

delete from public.genres where id = 'fantasy';
select is((select genre_id from public.books where id = 'OL1W'), null,
  'deleting a genre keeps the book and clears its genre');
select is((select user_id::text from public.books where id = 'OL1W'),
  '00000000-0000-0000-0000-00000000000a', 'and keeps its owner');
delete from public.books where id = 'OL1W';
select is((select count(*)::int from public.reading_sessions), 0, 'deleting a book removes its sessions');
select throws_ok($$insert into public.books (id, title, author, status, cover_object_path)
  values ('c', 'T', 'A', 'none', 'someone-else/c.jpg')$$, '23514', null,
  'cover path must be in the owner''s folder');

select * from finish();
rollback;
