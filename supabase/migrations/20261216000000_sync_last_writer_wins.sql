alter table public.genres
  add column client_updated_at bigint not null default 0 check (client_updated_at >= 0);
alter table public.books
  add column client_updated_at bigint not null default 0 check (client_updated_at >= 0);
alter table public.reading_sessions
  add column client_updated_at bigint not null default 0 check (client_updated_at >= 0);

create function public.keep_newest_client_change()
returns trigger
language plpgsql
set search_path = ''
as $$
declare
  latest_allowed bigint := (extract(epoch from now()) * 1000)::bigint + 5 * 60 * 1000;
begin
  -- Caps device clocks set ahead, which would win every conflict.
  new.client_updated_at := least(new.client_updated_at, latest_allowed);

  if tg_op = 'UPDATE' and new.client_updated_at < old.client_updated_at then
    -- Skips the update without an error.
    return null;
  end if;

  return new;
end;
$$;

revoke execute on function public.keep_newest_client_change() from public, anon, authenticated;

-- Sorts before set_row_timestamps, so a skipped update keeps updated_at.
do $$
declare
  t text;
begin
  foreach t in array array['genres', 'books', 'reading_sessions'] loop
    execute format(
      'create trigger keep_newest_client_change before insert or update on public.%I
         for each row execute function public.keep_newest_client_change()', t);
  end loop;
end;
$$;
