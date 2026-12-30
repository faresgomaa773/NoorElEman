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
