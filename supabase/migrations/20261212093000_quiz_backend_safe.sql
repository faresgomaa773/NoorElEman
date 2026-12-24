-- ============================================================================
-- Noor El Eman: quiz backend, safe to run on any database state.
-- Creates what is missing, adds columns that are missing, never drops data.
-- Safe to run more than once, on an empty database or on one that already
-- has some of these objects. It creates what is missing, adds missing columns,
-- and never drops data.
-- ============================================================================

-- 0) helpers that other objects depend on -----------------------------------
create or replace function public.update_updated_at_column()
returns trigger
language plpgsql
as $fn$
begin
  new.updated_at = now();
  return new;
end;
$fn$;

do $do$
begin
  if not exists (
    select 1 from pg_type t join pg_namespace n on n.oid = t.typnamespace
    where n.nspname = 'public' and t.typname = 'app_role'
  ) then
    create type public.app_role as enum ('admin', 'user');
  end if;
end;
$do$;

-- 1) profiles ---------------------------------------------------------------
create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  display_name text not null default 'مستخدم',
  total_points integer not null default 0,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

alter table public.profiles add column if not exists display_name text not null default 'مستخدم';
alter table public.profiles add column if not exists total_points integer not null default 0;
alter table public.profiles add column if not exists created_at timestamptz not null default now();
alter table public.profiles add column if not exists updated_at timestamptz not null default now();

alter table public.profiles enable row level security;

drop policy if exists "Users can view own profile" on public.profiles;
create policy "Users can view own profile"
  on public.profiles for select to authenticated
  using (auth.uid() = id);

drop policy if exists "Users can update their own profile" on public.profiles;
create policy "Users can update their own profile"
  on public.profiles for update to authenticated
  using (auth.uid() = id)
  with check (auth.uid() = id);

drop trigger if exists update_profiles_updated_at on public.profiles;
create trigger update_profiles_updated_at
  before update on public.profiles
  for each row execute function public.update_updated_at_column();

-- 2) user_roles + has_role --------------------------------------------------
create table if not exists public.user_roles (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  role public.app_role not null,
  created_at timestamptz not null default now(),
  unique (user_id, role)
);

alter table public.user_roles enable row level security;

drop policy if exists "Users can view their own roles" on public.user_roles;
create policy "Users can view their own roles"
  on public.user_roles for select to authenticated
  using (auth.uid() = user_id);

create or replace function public.has_role(_user_id uuid, _role public.app_role)
returns boolean
language sql
stable
security definer
set search_path = public
as $fn$
  select exists (
    select 1 from public.user_roles
    where user_id = _user_id and role = _role
  );
$fn$;

-- 3) questions --------------------------------------------------------------
create table if not exists public.questions (
  id uuid primary key default gen_random_uuid(),
  question_text text not null,
  option_a text not null,
  option_b text not null,
  option_c text not null,
  option_d text not null,
  correct_answer text not null check (correct_answer in ('a', 'b', 'c', 'd')),
  points integer not null default 10,
  category text not null default 'عام',
  explanation text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

alter table public.questions add column if not exists question_text text;
alter table public.questions add column if not exists option_a text;
alter table public.questions add column if not exists option_b text;
alter table public.questions add column if not exists option_c text;
alter table public.questions add column if not exists option_d text;
alter table public.questions add column if not exists correct_answer text;
alter table public.questions add column if not exists points integer not null default 10;
alter table public.questions add column if not exists category text not null default 'عام';
alter table public.questions add column if not exists explanation text;
alter table public.questions add column if not exists created_at timestamptz not null default now();
alter table public.questions add column if not exists updated_at timestamptz not null default now();

alter table public.questions enable row level security;

drop policy if exists "Questions are viewable by everyone" on public.questions;
drop policy if exists "Admins can insert questions" on public.questions;
drop policy if exists "Admins can update questions" on public.questions;
drop policy if exists "Admins can delete questions" on public.questions;

create policy "Admins can insert questions"
  on public.questions for insert to authenticated
  with check (public.has_role(auth.uid(), 'admin'));
create policy "Admins can update questions"
  on public.questions for update to authenticated
  using (public.has_role(auth.uid(), 'admin'));
create policy "Admins can delete questions"
  on public.questions for delete to authenticated
  using (public.has_role(auth.uid(), 'admin'));

drop trigger if exists update_questions_updated_at on public.questions;
create trigger update_questions_updated_at
  before update on public.questions
  for each row execute function public.update_updated_at_column();

-- the quiz reads questions through this, so it never needs direct select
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

create or replace function public.get_public_questions()
returns table (
  id uuid,
  category text,
  question_text text,
  option_a text,
  option_b text,
  option_c text,
  option_d text,
  points integer,
  explanation text
)
language sql
stable
security definer
set search_path = public
as $fn$
  select q.id, q.category, q.question_text, q.option_a, q.option_b, q.option_c,
         q.option_d, q.points, q.explanation
  from public.questions q
  order by random();
$fn$;

-- الصلاحيات النهائية هنا لازم تساوي اللي في 20261216000000_security_hardening،
-- لأن الملف ده مكتوب إنه يتشغّل على أي حالة وأكتر من مرة. لو ساب grant أوسع،
-- إعادة تشغيله بترجّع الصلاحية اللي الهاردرننج شالها.
revoke all on function public.get_public_questions() from public;
grant execute on function public.get_public_questions() to anon, authenticated;

-- the admin screen lists every question, including the answer key
do $do$
declare
  r record;
begin
  for r in
    select p.oid::regprocedure as sig
    from pg_proc p join pg_namespace n on n.oid = p.pronamespace
    where n.nspname = 'public' and p.proname = 'admin_get_questions'
  loop
    execute format('drop function %s', r.sig);
  end loop;
end;
$do$;

create or replace function public.admin_get_questions()
returns setof public.questions
language plpgsql
security definer
set search_path = public
as $fn$
begin
  if not public.has_role(auth.uid(), 'admin'::public.app_role) then
    raise exception 'Access denied';
  end if;
  return query select * from public.questions order by created_at desc;
end;
$fn$;

revoke all on function public.admin_get_questions() from anon;
revoke all on function public.admin_get_questions() from public;
grant execute on function public.admin_get_questions() to authenticated;

-- 4) quiz_attempts ----------------------------------------------------------
create table if not exists public.quiz_attempts (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  question_id uuid not null references public.questions(id) on delete cascade,
  selected_answer text not null,
  is_correct boolean not null default false,
  points_earned integer not null default 0,
  created_at timestamptz not null default now()
);

alter table public.quiz_attempts add column if not exists user_id uuid;
alter table public.quiz_attempts add column if not exists question_id uuid;
alter table public.quiz_attempts add column if not exists selected_answer text;
alter table public.quiz_attempts add column if not exists is_correct boolean not null default false;
alter table public.quiz_attempts add column if not exists points_earned integer not null default 0;
alter table public.quiz_attempts add column if not exists created_at timestamptz not null default now();

alter table public.quiz_attempts enable row level security;

drop policy if exists "Users can view their own attempts" on public.quiz_attempts;
drop policy if exists "Admins can view all attempts" on public.quiz_attempts;
drop policy if exists "Users can insert their own attempts" on public.quiz_attempts;

create policy "Users can view their own attempts"
  on public.quiz_attempts for select to authenticated
  using (auth.uid() = user_id);
create policy "Admins can view all attempts"
  on public.quiz_attempts for select to authenticated
  using (public.has_role(auth.uid(), 'admin'));

-- points are credited by submit_quiz_answer only
drop trigger if exists on_quiz_attempt_insert on public.quiz_attempts;

create index if not exists idx_quiz_attempts_user on public.quiz_attempts (user_id);
create index if not exists idx_quiz_attempts_user_question on public.quiz_attempts (user_id, question_id);

-- 5) stop the browser from writing total_points, let the server write it -----
do $do$
declare
  v_ret text;
begin
  select pg_get_function_result(p.oid) into v_ret
  from pg_proc p join pg_namespace n on n.oid = p.pronamespace
  where n.nspname = 'public' and p.proname = 'prevent_points_self_update'
  limit 1;

  if v_ret is not null and v_ret <> 'trigger' then
    execute 'drop function public.prevent_points_self_update() cascade';
  end if;
end;
$do$;

create or replace function public.prevent_points_self_update()
returns trigger
language plpgsql
set search_path = public
as $fn$
begin
  if new.total_points is distinct from old.total_points
     and current_user in ('authenticated', 'anon') then
    raise exception 'total_points cannot be modified directly';
  end if;
  return new;
end;
$fn$;

drop trigger if exists prevent_points_self_update_trigger on public.profiles;
create trigger prevent_points_self_update_trigger
  before update on public.profiles
  for each row execute function public.prevent_points_self_update();

-- 6) the single entry point for answering a question ------------------------
do $do$
declare
  r record;
begin
  for r in
    select p.oid::regprocedure as sig
    from pg_proc p join pg_namespace n on n.oid = p.pronamespace
    where n.nspname = 'public' and p.proname = 'submit_quiz_answer'
  loop
    execute format('drop function %s', r.sig);
  end loop;
end;
$do$;

create or replace function public.submit_quiz_answer(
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
begin
  if _selected_answer is null or lower(_selected_answer) not in ('a', 'b', 'c', 'd') then
    raise exception 'invalid answer';
  end if;

  select q.correct_answer, coalesce(q.points, 0), coalesce(q.explanation, '')
    into v_correct, v_points, v_explanation
  from public.questions q
  where q.id = _question_id;

  if v_correct is null then
    raise exception 'question not found';
  end if;

  v_ok := (lower(_selected_answer) = lower(v_correct));

  if v_user is not null then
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
  end if;

  return query select v_ok, v_earned, v_correct, v_explanation;
end;
$fn$;

revoke all on function public.submit_quiz_answer(uuid, text) from public;
revoke all on function public.submit_quiz_answer(uuid, text) from anon;
grant execute on function public.submit_quiz_answer(uuid, text) to authenticated;

-- 7) a profile row for every account ----------------------------------------
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = public
as $fn$
begin
  insert into public.profiles (id, display_name)
  values (
    new.id,
    coalesce(new.raw_user_meta_data->>'display_name', split_part(new.email, '@', 1), 'مستخدم')
  )
  on conflict (id) do nothing;
  return new;
end;
$fn$;

do $do$
begin
  if to_regclass('auth.users') is not null then
    if not exists (
      select 1 from pg_trigger
      where tgname = 'on_auth_user_created' and tgrelid = 'auth.users'::regclass
    ) then
      execute 'create trigger on_auth_user_created after insert on auth.users for each row execute function public.handle_new_user()';
    end if;

    insert into public.profiles (id, display_name)
    select u.id, coalesce(u.raw_user_meta_data->>'display_name', split_part(u.email, '@', 1), 'مستخدم')
    from auth.users u
    where not exists (select 1 from public.profiles p where p.id = u.id);
  end if;
end;
$do$;
