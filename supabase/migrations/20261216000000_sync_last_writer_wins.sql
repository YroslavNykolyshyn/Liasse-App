-- Conflicts: the last writer wins, by the time of the change on the device.
--
-- The app sends client_updated_at (epoch milliseconds of the local edit) with every upsert.
-- An update that carries an older client_updated_at than the stored row is skipped, so a
-- device that comes back online with stale changes cannot overwrite a newer edit or delete.
-- An equal value is applied, so retrying an upload is harmless.
--
-- updated_at stays the server's pull cursor; client_updated_at only orders conflicting edits.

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
  -- A device whose clock runs far ahead would otherwise win every later conflict.
  latest_allowed bigint := (extract(epoch from now()) * 1000)::bigint + 5 * 60 * 1000;
begin
  new.client_updated_at := least(new.client_updated_at, latest_allowed);

  if tg_op = 'UPDATE' and new.client_updated_at < old.client_updated_at then
    -- Returning null skips the update, and the triggers after this one, without an error.
    -- An upsert (insert ... on conflict do update) is skipped the same way.
    return null;
  end if;

  return new;
end;
$$;

revoke execute on function public.keep_newest_client_change() from public, anon, authenticated;

-- Row triggers fire in name order: "keep_..." runs before "set_row_timestamps", so a
-- skipped update does not move updated_at and does not show up in other devices' pulls.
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
