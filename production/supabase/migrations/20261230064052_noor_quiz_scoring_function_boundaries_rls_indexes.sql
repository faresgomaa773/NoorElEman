set local lock_timeout = '3s';
create unique index if not exists quiz_attempts_one_correct_per_question on public.quiz_attempts(user_id,question_id) where is_correct;
create index if not exists idx_quiz_attempts_user_created on public.quiz_attempts(user_id,created_at);
create index if not exists idx_quiz_attempts_question_id on public.quiz_attempts(question_id);
-- D6: get_public_questions كانت بترجّع **كل** أسئلة الكويز لكل زائر.
-- الجدول بيكبر، والرد بيكبر معاه، والعميل بيعرض ٥–١٠ أسئلة في الجولة.
--
-- الفايدة هنا هي سقف عدد الصفوف اللي بتتبعت (حجم الرد). الفرز بـrandom()
-- لسه بيمس الجدول كله، لأن random() volatile ومش بيستخدم أي index — يعني
-- زمن التنفيذ على السيرفر مش هو اللي بيتحسّن، واللي بيتحسّن هو اللي بيتنقل
-- على شبكة المستخدم.
--
-- ملاحظة: الدالة القديمة من غير وسيط بتتشال عمدًا، عشان محدش يقدر ينده
-- النسخة غير المحدودة ويلفّ على السقف.
drop function if exists public.get_public_questions();

-- create or replace (مش create) عشان تشغيل الملف مرتين ما يرميش "already exists"
create or replace function public.get_public_questions(limit_count integer default 200)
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
volatile
security definer
set search_path = pg_catalog, pg_temp
as $fn$
  select q.id, q.category, q.question_text, q.option_a, q.option_b, q.option_c,
         q.option_d, q.points
  from public.questions q
  order by random()
  -- سقف صريح: مفيش قيمة تكبر الرد أكتر من ٥٠٠ صف، وأي قيمة غلط بترجع ٢٠٠.
  limit greatest(1, least(coalesce(limit_count, 200), 500));
$fn$;

revoke all on function public.get_public_questions(integer) from public;
grant execute on function public.get_public_questions(integer) to anon, authenticated;

-- RETURNS TABLE defines is_correct as an output variable. The partial index predicate
-- and the UPDATE refer to the column. Resolve the name consistently on PostgreSQL.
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
set search_path = pg_catalog, pg_temp
as $fn$
#variable_conflict use_column
declare
  v_user uuid := auth.uid();
  v_correct text;
  v_points integer;
  v_explanation text;
  v_ok boolean;
  v_earned integer := 0;
  v_inserted integer := 0;
  v_recent integer;
begin
  if v_user is null then
    raise exception 'not authenticated';
  end if;

  if _selected_answer is null or lower(_selected_answer) not in ('a', 'b', 'c', 'd') then
    raise exception 'invalid answer';
  end if;

  -- S4: سقف المعدل زي ما هو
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

  -- المحاولة الصحيحة بتحاول تتسجّل، والفهرس الفريد هو اللي بيقرّر: لو فيه
  -- محاولة صحيحة قبلها، الإدخال بيترمي وrow_count = 0 ومفيش نقاط.
  insert into public.quiz_attempts (user_id, question_id, selected_answer, is_correct, points_earned)
  values (v_user, _question_id, lower(_selected_answer), v_ok, 0)
  on conflict (user_id, question_id) where is_correct do nothing;

  get diagnostics v_inserted = row_count;

  if v_ok and v_inserted = 1 then
    v_earned := v_points;
    update public.quiz_attempts
       set points_earned = v_earned
     where user_id = v_user and question_id = _question_id and is_correct;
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

-- No row edits. All application tables, types and auth helper references in these
-- routines are schema qualified. Only builtins need implicit name resolution.
alter function public.admin_get_profiles() set search_path = pg_catalog, pg_temp;
alter function public.admin_get_questions() set search_path = pg_catalog, pg_temp;
alter function public.get_public_questions(integer) set search_path = pg_catalog, pg_temp;
alter function public.submit_quiz_answer(uuid, text) set search_path = pg_catalog, pg_temp;
alter function public.has_role(uuid, public.app_role) set search_path = pg_catalog, pg_temp;
alter function public.handle_new_user() set search_path = pg_catalog, pg_temp;
alter function public.update_updated_at_column() set search_path = pg_catalog, pg_temp;
alter function public.prevent_points_self_update() set search_path = pg_catalog, pg_temp;

-- Trigger entry points are not client RPCs. Keep application RPC grants intact.
revoke execute on function public.handle_new_user() from public, anon, authenticated;
revoke execute on function public.prevent_points_self_update() from public, anon, authenticated;
revoke execute on function public.update_updated_at_column() from public, anon, authenticated;

alter policy "Users can view own profile" on public.profiles using ((select auth.uid()) = id);
alter policy "Users can update their own profile" on public.profiles using ((select auth.uid()) = id) with check ((select auth.uid()) = id);
alter policy "Users can view their own roles" on public.user_roles using ((select auth.uid()) = user_id);
alter policy "Users can view their own attempts" on public.quiz_attempts using ((select auth.uid()) = user_id or (select public.has_role(auth.uid(),'admin'::public.app_role)));
drop policy "Admins can view all attempts" on public.quiz_attempts;
alter policy "Admins can insert azkar" on public.azkar with check ((select public.has_role(auth.uid(),'admin'::public.app_role)));
alter policy "Admins can update azkar" on public.azkar using ((select public.has_role(auth.uid(),'admin'::public.app_role)));
alter policy "Admins can delete azkar" on public.azkar using ((select public.has_role(auth.uid(),'admin'::public.app_role)));
alter policy "Admins can insert duas" on public.duas with check ((select public.has_role(auth.uid(),'admin'::public.app_role)));
alter policy "Admins can update duas" on public.duas using ((select public.has_role(auth.uid(),'admin'::public.app_role)));
alter policy "Admins can delete duas" on public.duas using ((select public.has_role(auth.uid(),'admin'::public.app_role)));
alter policy "Admins can insert questions" on public.questions with check ((select public.has_role(auth.uid(),'admin'::public.app_role)));
alter policy "Admins can update questions" on public.questions using ((select public.has_role(auth.uid(),'admin'::public.app_role)));
alter policy "Admins can delete questions" on public.questions using ((select public.has_role(auth.uid(),'admin'::public.app_role)));
notify pgrst, 'reload schema';
