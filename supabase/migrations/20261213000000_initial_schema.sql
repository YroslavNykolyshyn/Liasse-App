-- Liasse App backend foundation. Mirrors the Room schema (version 1), scoped per user.
--
-- * Ids are text and unique per user only: recommended books use Open Library keys,
--   and genre ids are slugs such as "fantasy".
-- * Dates the app stores as epoch milliseconds stay bigint, so nothing is lost.
-- * updated_at is set by the server (pull cursor); deleted_at marks tombstones.

create function public.set_row_timestamps()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
  if tg_op = 'INSERT' then
    new.created_at := now();
  else
    new.created_at := old.created_at;
  end if;
  new.updated_at := now();
  return new;
end;
$$;

revoke execute on function public.set_row_timestamps() from public, anon, authenticated;

create table public.genres (
  user_id    uuid not null default auth.uid() references auth.users (id) on delete cascade,
  id         text not null check (id <> ''),
  name       text not null check (btrim(name) <> ''),
  is_custom  boolean not null default false,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  deleted_at timestamptz,
  primary key (user_id, id)
);

-- Case-sensitive, like the unique index in Room.
create unique index genres_user_name_key
  on public.genres (user_id, name) where deleted_at is null;

create table public.books (
  user_id           uuid not null default auth.uid() references auth.users (id) on delete cascade,
  id                text not null check (id <> ''),
  title             text not null check (btrim(title) <> ''),
  author            text not null,
  genre_id          text,
  status            text not null check (status in ('to_read', 'reading', 'already_read', 'none')),
  rating            real check (rating between 0 and 5),
  started_date      bigint,
  finished_date     bigint,
  summary           text,
  note              text,
  -- Object name in the book-covers bucket. Room's coverPath is a device path and is not synced.
  cover_object_path text check (split_part(cover_object_path, '/', 1) = user_id::text),
  favorite          boolean not null default false,
  total_pages       bigint check (total_pages >= 0),
  current_page      bigint check (current_page >= 0),
  created_at        timestamptz not null default now(),
  updated_at        timestamptz not null default now(),
  deleted_at        timestamptz,
  primary key (user_id, id),
  -- The composite key makes it impossible to reference another user's genre.
  foreign key (user_id, genre_id) references public.genres (user_id, id)
    on delete set null (genre_id)
);

create index books_user_genre_idx on public.books (user_id, genre_id);

create table public.reading_sessions (
  user_id    uuid not null default auth.uid() references auth.users (id) on delete cascade,
  id         text not null check (id <> ''),
  book_id    text not null,
  started_at bigint not null,
  ended_at   bigint,
  start_page bigint not null check (start_page >= 0),
  end_page   bigint check (end_page >= 0),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  deleted_at timestamptz,
  primary key (user_id, id),
  foreign key (user_id, book_id) references public.books (user_id, id) on delete cascade
);

create index reading_sessions_user_book_idx on public.reading_sessions (user_id, book_id);

-- The app allows one running session at a time.
create unique index reading_sessions_one_active_key
  on public.reading_sessions (user_id) where ended_at is null and deleted_at is null;

-- Same triggers, indexes, grants and policies for every synced table.
do $$
declare
  t text;
begin
  foreach t in array array['genres', 'books', 'reading_sessions'] loop
    execute format(
      'create trigger set_row_timestamps before insert or update on public.%I
         for each row execute function public.set_row_timestamps()', t);
    execute format('create index %I on public.%I (user_id, updated_at)', t || '_user_updated_idx', t);

    execute format('alter table public.%I enable row level security', t);
    execute format('revoke all on public.%I from anon, authenticated', t);
    execute format('grant select, insert, update, delete on public.%I to authenticated, service_role', t);

    execute format(
      'create policy "Users read own rows" on public.%I for select to authenticated
         using ((select auth.uid()) = user_id)', t);
    execute format(
      'create policy "Users insert own rows" on public.%I for insert to authenticated
         with check ((select auth.uid()) = user_id)', t);
    execute format(
      'create policy "Users update own rows" on public.%I for update to authenticated
         using ((select auth.uid()) = user_id) with check ((select auth.uid()) = user_id)', t);
    execute format(
      'create policy "Users delete own rows" on public.%I for delete to authenticated
         using ((select auth.uid()) = user_id)', t);
  end loop;
end;
$$;
