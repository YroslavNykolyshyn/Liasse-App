create table public.ai_usage (
  user_id uuid not null references auth.users (id) on delete cascade,
  feature text not null check (feature in ('cover_scan')),
  month   date not null,
  used    integer not null default 0 check (used >= 0),
  primary key (user_id, feature, month)
);

alter table public.ai_usage enable row level security;
revoke all on public.ai_usage from public, anon, authenticated;
grant select, insert, update, delete on public.ai_usage to service_role;

create function public.current_ai_month()
returns date
language sql
stable
set search_path = ''
as $$
  select date_trunc('month', now() at time zone 'utc')::date;
$$;

create function public.get_ai_usage(p_user_id uuid, p_feature text)
returns integer
language sql
stable
set search_path = ''
as $$
  select coalesce(
    (select used from public.ai_usage
     where user_id = p_user_id and feature = p_feature and month = public.current_ai_month()),
    0);
$$;

create function public.consume_ai_use(p_user_id uuid, p_feature text, p_limit integer)
returns integer
language sql
set search_path = ''
as $$
  insert into public.ai_usage as u (user_id, feature, month, used)
  select p_user_id, p_feature, public.current_ai_month(), 1
  where p_limit > 0
  on conflict (user_id, feature, month) do update set used = u.used + 1 where u.used < p_limit
  returning used;
$$;

create function public.refund_ai_use(p_user_id uuid, p_feature text)
returns void
language sql
set search_path = ''
as $$
  update public.ai_usage
  set used = used - 1
  where user_id = p_user_id and feature = p_feature and month = public.current_ai_month() and used > 0;
$$;

revoke execute on function
  public.current_ai_month(),
  public.get_ai_usage(uuid, text),
  public.consume_ai_use(uuid, text, integer),
  public.refund_ai_use(uuid, text)
from public, anon, authenticated;
grant execute on function
  public.current_ai_month(),
  public.get_ai_usage(uuid, text),
  public.consume_ai_use(uuid, text, integer),
  public.refund_ai_use(uuid, text)
to service_role;
