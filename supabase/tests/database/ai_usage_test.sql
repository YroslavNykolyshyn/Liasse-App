begin;
create extension if not exists pgtap with schema extensions;
set local search_path = public, extensions;

select plan(12);

insert into auth.users (id) values
  ('00000000-0000-0000-0000-00000000000a'),
  ('00000000-0000-0000-0000-00000000000b');

set local role service_role;

select is(get_ai_usage('00000000-0000-0000-0000-00000000000a', 'cover_scan'), 0, 'nothing is used at first');
select is(consume_ai_use('00000000-0000-0000-0000-00000000000a', 'cover_scan', 2), 1, 'the first use is counted');
select is(consume_ai_use('00000000-0000-0000-0000-00000000000a', 'cover_scan', 2), 2, 'the second use is counted');
select is(consume_ai_use('00000000-0000-0000-0000-00000000000a', 'cover_scan', 2), null, 'a use over the limit is refused');
select is(get_ai_usage('00000000-0000-0000-0000-00000000000a', 'cover_scan'), 2, 'a refused use is not counted');
select is(consume_ai_use('00000000-0000-0000-0000-00000000000b', 'cover_scan', 2), 1, 'users have separate limits');
select is(consume_ai_use('00000000-0000-0000-0000-00000000000b', 'cover_scan', 0), null, 'a zero limit refuses every use');

select refund_ai_use('00000000-0000-0000-0000-00000000000a', 'cover_scan');
select is(get_ai_usage('00000000-0000-0000-0000-00000000000a', 'cover_scan'), 1, 'a refund gives one use back');

update ai_usage set month = (month - interval '1 month')::date
where user_id = '00000000-0000-0000-0000-00000000000a';
select is(get_ai_usage('00000000-0000-0000-0000-00000000000a', 'cover_scan'), 0, 'a new month starts from zero');

set local role authenticated;
set local request.jwt.claims = '{"sub":"00000000-0000-0000-0000-00000000000a","role":"authenticated"}';

select throws_ok(
  $$select * from public.ai_usage$$,
  '42501', null, 'users cannot read the usage table');
select throws_ok(
  $$select public.consume_ai_use('00000000-0000-0000-0000-00000000000a', 'cover_scan', 1000)$$,
  '42501', null, 'users cannot choose their own limit');
select throws_ok(
  $$select public.refund_ai_use('00000000-0000-0000-0000-00000000000a', 'cover_scan')$$,
  '42501', null, 'users cannot refund themselves');

select * from finish();
rollback;
