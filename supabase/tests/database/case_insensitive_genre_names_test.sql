begin;
create extension if not exists pgtap with schema extensions;
set local search_path = public, extensions;

select plan(5);

insert into auth.users (id) values
  ('00000000-0000-0000-0000-00000000000a'),
  ('00000000-0000-0000-0000-00000000000b');

set local role authenticated;
set local request.jwt.claims = '{"sub":"00000000-0000-0000-0000-00000000000a","role":"authenticated"}';

insert into public.genres (id, name) values ('sci-fi', 'sci-fi');

select throws_ok(
  $$insert into public.genres (id, name) values ('sci-fi-2', 'Sci-Fi')$$,
  '23505', null, 'a name that differs only in case is taken');

insert into public.genres (id, name) values ('drama', 'Drama');
select throws_ok(
  $$update public.genres set name = 'SCI-FI' where id = 'drama'$$,
  '23505', null, 'a genre cannot be renamed to a name taken in another case');

update public.genres set deleted_at = now() where id = 'sci-fi';
select lives_ok(
  $$insert into public.genres (id, name) values ('sci-fi-4', 'Sci-Fi')$$,
  'a deleted genre frees its name');

select lives_ok(
  $$insert into public.genres (id, name) values ('poetry', 'Poetry'), ('poetry-2', 'Poetry stories')$$,
  'different names are fine');

set local request.jwt.claims = '{"sub":"00000000-0000-0000-0000-00000000000b","role":"authenticated"}';
select lives_ok(
  $$insert into public.genres (id, name) values ('sci-fi', 'SCI-FI')$$,
  'another user can use the same name');

select * from finish();
rollback;
