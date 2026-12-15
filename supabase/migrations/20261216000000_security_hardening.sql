-- ============================================================================
-- Security hardening — 16 December 2026
--
-- Fixes S1, S4, S8, F1 and F2 from docs/security-audit-pass-2.md.
-- Additive and idempotent: nothing here drops or rewrites user data.
-- Run it after 20261212093000_quiz_backend_safe.sql, in the Supabase SQL
-- editor or with `supabase db push`. Applying it to production is a manual
-- step (Fares); the repo only carries the file.
-- ============================================================================

-- 0) zikr_category: azkar never got created on the live database ------------
do $do$
begin
  if not exists (
    select 1 from pg_type t join pg_namespace n on n.oid = t.typnamespace
    where n.nspname = 'public' and t.typname = 'zikr_category'
  ) then
    create type public.zikr_category as enum ('morning', 'evening', 'awrad', 'sleep', 'general');
  end if;
end;
$do$;

-- 1) F1: azkar and duas tables ---------------------------------------------
-- Same definition as 20260423083059. They were missing on production, so the
-- admin panel's azkar/duas tabs read and wrote tables that did not exist.
create table if not exists public.azkar (
  id uuid primary key default gen_random_uuid(),
  text text not null,
  category public.zikr_category not null default 'general',
  repeat_count integer not null default 1,
  virtue text,
  source text,
  display_order integer not null default 0,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

alter table public.azkar enable row level security;

drop policy if exists "Azkar are viewable by everyone" on public.azkar;
drop policy if exists "Admins can insert azkar" on public.azkar;
drop policy if exists "Admins can update azkar" on public.azkar;
drop policy if exists "Admins can delete azkar" on public.azkar;

create policy "Azkar are viewable by everyone"
  on public.azkar for select using (true);
create policy "Admins can insert azkar"
  on public.azkar for insert to authenticated
  with check (public.has_role(auth.uid(), 'admin'));
create policy "Admins can update azkar"
  on public.azkar for update to authenticated
  using (public.has_role(auth.uid(), 'admin'));
create policy "Admins can delete azkar"
  on public.azkar for delete to authenticated
  using (public.has_role(auth.uid(), 'admin'));

drop trigger if exists update_azkar_updated_at on public.azkar;
create trigger update_azkar_updated_at
  before update on public.azkar
  for each row execute function public.update_updated_at_column();

create index if not exists idx_azkar_category on public.azkar (category, display_order);

create table if not exists public.duas (
  id uuid primary key default gen_random_uuid(),
  title text not null,
  text text not null,
  category text not null default 'عام',
  source text,
  display_order integer not null default 0,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

alter table public.duas enable row level security;

drop policy if exists "Duas are viewable by everyone" on public.duas;
drop policy if exists "Admins can insert duas" on public.duas;
drop policy if exists "Admins can update duas" on public.duas;
drop policy if exists "Admins can delete duas" on public.duas;

create policy "Duas are viewable by everyone"
  on public.duas for select using (true);
create policy "Admins can insert duas"
  on public.duas for insert to authenticated
  with check (public.has_role(auth.uid(), 'admin'));
create policy "Admins can update duas"
  on public.duas for update to authenticated
  using (public.has_role(auth.uid(), 'admin'));
create policy "Admins can delete duas"
  on public.duas for delete to authenticated
  using (public.has_role(auth.uid(), 'admin'));

drop trigger if exists update_duas_updated_at on public.duas;
create trigger update_duas_updated_at
  before update on public.duas
  for each row execute function public.update_updated_at_column();

-- 2) S1: the question list must not carry the answer ------------------------
-- `explanation` states the correct option in plain text, so returning it with
-- the questions handed the key to anyone who asked. Drop every existing
-- overload first: changing the return type needs a real drop.
do $do$
declare
  r record;
begin
  for r in
    select p.oid::regprocedure as sig
    from pg_proc p join pg_namespace n on n.oid = p.pronamespace
    where n.nspname = 'public' and p.proname = 'get_public_questions'
  loop
    execute format('drop function %s', r.sig);
  end loop;
end;
$do$;

create function public.get_public_questions()
returns table (
  id uuid,
  category text,
  question_text text,
  option_a text,
  option_b text,
  option_c text,
  option_d text,
  points integer
)
language sql
stable
security definer
set search_path = public
as $fn$
  select q.id, q.category, q.question_text, q.option_a, q.option_b, q.option_c,
         q.option_d, q.points
  from public.questions q
  order by random();
$fn$;

revoke all on function public.get_public_questions() from public;
grant execute on function public.get_public_questions() to anon, authenticated;

-- 3) S1 + S4: scoring is for signed-in players, and it is rate limited ------
-- An anonymous caller got `correct_answer` back for every question id, which
-- is the whole key in 40 requests. Guests now play practice only: the client
-- says so, and there is no server path that answers a question for them.
drop function if exists public.submit_quiz_answer(uuid, text);

create function public.submit_quiz_answer(
  _question_id uuid,
  _selected_answer text
)
returns table (
  is_correct boolean,
  points_earned integer,
  correct_answer text,
  explanation text
)
language plpgsql
security definer
set search_path = public
as $fn$
declare
  v_user uuid := auth.uid();
  v_correct text;
  v_points integer;
  v_explanation text;
  v_ok boolean;
  v_earned integer := 0;
  v_already boolean := false;
  v_recent integer;
begin
  if v_user is null then
    raise exception 'not authenticated';
  end if;

  if _selected_answer is null or lower(_selected_answer) not in ('a', 'b', 'c', 'd') then
    raise exception 'invalid answer';
  end if;

  -- S4: a round is 10 questions; 120 answers in 10 minutes is far past any
  -- human pace, and it keeps one account from filling the attempts table.
  select count(*) into v_recent
  from public.quiz_attempts a
  where a.user_id = v_user and a.created_at > now() - interval '10 minutes';

  if v_recent >= 120 then
    raise exception 'too many attempts, try again later';
  end if;

  select q.correct_answer, coalesce(q.points, 0), coalesce(q.explanation, '')
    into v_correct, v_points, v_explanation
  from public.questions q
  where q.id = _question_id;

  if v_correct is null then
    raise exception 'question not found';
  end if;

  v_ok := (lower(_selected_answer) = lower(v_correct));

  select exists (
    select 1 from public.quiz_attempts a
    where a.user_id = v_user and a.question_id = _question_id and a.is_correct
  ) into v_already;

  insert into public.quiz_attempts (user_id, question_id, selected_answer, is_correct, points_earned)
  values (v_user, _question_id, lower(_selected_answer), v_ok, case when v_ok and not v_already then v_points else 0 end);

  if v_ok and not v_already then
    v_earned := v_points;
    update public.profiles
       set total_points = coalesce(total_points, 0) + v_earned,
           updated_at = now()
     where id = v_user;
  end if;

  return query select v_ok, v_earned, v_correct, v_explanation;
end;
$fn$;

revoke all on function public.submit_quiz_answer(uuid, text) from public;
revoke all on function public.submit_quiz_answer(uuid, text) from anon;
grant execute on function public.submit_quiz_answer(uuid, text) to authenticated;

-- 3b) defence in depth: no client reads the questions table directly --------
-- The public list and the admin list both go through SECURITY DEFINER
-- functions that pick their columns. If a future policy is ever loosened,
-- `correct_answer` still is not reachable from the API.
-- A table-level REVOKE does not remove column-level grants, and
-- 20260424174720 granted SELECT on every safe column to anon and
-- authenticated. Both have to go, or `explanation` (which states the answer)
-- stays reachable the moment a row policy is ever loosened.
revoke select on public.questions from anon, authenticated;
revoke select (id, category, question_text, option_a, option_b, option_c, option_d,
               points, explanation, created_at, updated_at)
  on public.questions from anon, authenticated;

-- 3c) the admin RPC is not callable by guests ------------------------------
-- On production an anonymous caller currently reaches admin_get_questions and
-- gets its "Access denied" exception (P0001) instead of a permission error
-- (42501), so anon holds EXECUTE on it. The function is safe on its own, but a
-- guest has no business reaching it at all.
revoke all on function public.admin_get_questions() from anon;
revoke all on function public.admin_get_questions() from public;
grant execute on function public.admin_get_questions() to authenticated;

-- 4) S8: has_role is not an anonymous oracle -------------------------------
revoke all on function public.has_role(uuid, public.app_role) from public;
revoke all on function public.has_role(uuid, public.app_role) from anon;
grant execute on function public.has_role(uuid, public.app_role) to authenticated;

-- 5) F2: admin stats need every profile, not just the caller's row ----------
-- RLS on profiles allows a user to read their own row only, so the admin
-- screen's "users / total points" numbers were counting the admin alone.
create or replace function public.admin_get_profiles()
returns table (
  id uuid,
  display_name text,
  total_points integer,
  created_at timestamptz
)
language plpgsql
security definer
set search_path = public
as $fn$
begin
  if not public.has_role(auth.uid(), 'admin'::public.app_role) then
    raise exception 'Access denied';
  end if;
  return query
    select p.id, p.display_name, p.total_points, p.created_at
    from public.profiles p
    order by p.total_points desc;
end;
$fn$;

revoke all on function public.admin_get_profiles() from public;
revoke all on function public.admin_get_profiles() from anon;
grant execute on function public.admin_get_profiles() to authenticated;

-- 6) Make sure the two content tables start from the bundle's copy ----------
-- Optional and separate: scripts/export-content-sql.mjs generates the inserts
-- from the same authored content. Run that output after this migration.
