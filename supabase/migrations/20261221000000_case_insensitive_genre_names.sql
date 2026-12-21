-- Genre names are unique per user whatever their case, as they already are in the app.
-- Case-only duplicates made before this are merged into the oldest genre first.

create temporary table merged_genres as
select user_id, id, keep_id
from (
  select user_id,
         id,
         first_value(id) over (partition by user_id, lower(name) order by created_at, id) as keep_id
  from public.genres
  where deleted_at is null
) ranked
where id <> keep_id;

-- Later client times, so devices take these changes over older local edits.
update public.books b
set genre_id = m.keep_id,
    client_updated_at = greatest(b.client_updated_at, (extract(epoch from now()) * 1000)::bigint)
from merged_genres m
where b.user_id = m.user_id and b.genre_id = m.id;

update public.genres g
set name = g.name || ' (' || g.id || ')',
    deleted_at = now(),
    client_updated_at = greatest(g.client_updated_at, (extract(epoch from now()) * 1000)::bigint)
from merged_genres m
where g.user_id = m.user_id and g.id = m.id;

drop table merged_genres;

drop index public.genres_user_name_key;

create unique index genres_user_name_key
  on public.genres (user_id, lower(name)) where deleted_at is null;
