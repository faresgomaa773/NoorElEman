-- Quiz points: one server-side path, and the trigger conflict removed.
--
-- Before this migration a correct answer could not be saved at all:
--   * validate_quiz_attempt (BEFORE INSERT) set is_correct / points_earned, fine
--   * update_user_points (AFTER INSERT) added points to profiles.total_points
--   * prevent_points_self_update (BEFORE UPDATE on profiles) raised on any
--     change to total_points, so the whole insert rolled back.
--
-- After it:
--   * the guard only blocks direct client updates; server-side functions run as
--     their owner and can still credit points
--   * points are credited by submit_quiz_answer only, once per question per
--     user, so a direct insert into quiz_attempts cannot farm points
--   * submit_quiz_answer returns the answer key for the question just answered
--
-- Run it once, in the Supabase SQL editor or with `supabase db push`.
-- It is safe to run while the current client is deployed: the client calls
-- submit_quiz_answer already and falls back to local scoring on any error.

-- 1) Allow the server to credit points, keep blocking the browser.
CREATE OR REPLACE FUNCTION public.prevent_points_self_update()
RETURNS trigger
LANGUAGE plpgsql
SET search_path = public
AS $$
BEGIN
  IF NEW.total_points IS DISTINCT FROM OLD.total_points
     AND current_user IN ('authenticated', 'anon') THEN
    RAISE EXCEPTION 'total_points cannot be modified directly';
  END IF;
  RETURN NEW;
END;
$$;

-- 2) Stop crediting points from a bare insert; the function below does it.
DROP TRIGGER IF EXISTS on_quiz_attempt_insert ON public.quiz_attempts;

-- 3) The single entry point for answering a question.
CREATE OR REPLACE FUNCTION public.submit_quiz_answer(
  _question_id uuid,
  _selected_answer text
)
RETURNS TABLE (
  is_correct boolean,
  points_earned integer,
  correct_answer text,
  explanation text
)
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
  v_user uuid := auth.uid();
  v_attempt public.quiz_attempts%ROWTYPE;
  v_already_correct boolean;
  v_points integer;
BEGIN
  IF v_user IS NULL THEN
    RAISE EXCEPTION 'not authenticated';
  END IF;

  IF _selected_answer IS NULL OR lower(_selected_answer) NOT IN ('a', 'b', 'c', 'd') THEN
    RAISE EXCEPTION 'invalid answer';
  END IF;

  -- validate_quiz_attempt fills is_correct and points_earned from the question.
  INSERT INTO public.quiz_attempts (user_id, question_id, selected_answer, is_correct, points_earned)
  VALUES (v_user, _question_id, lower(_selected_answer), false, 0)
  RETURNING * INTO v_attempt;

  SELECT EXISTS (
    SELECT 1
    FROM public.quiz_attempts a
    WHERE a.user_id = v_user
      AND a.question_id = _question_id
      AND a.is_correct
      AND a.id <> v_attempt.id
  ) INTO v_already_correct;

  v_points := CASE
    WHEN v_attempt.is_correct AND NOT v_already_correct THEN v_attempt.points_earned
    ELSE 0
  END;

  IF v_points > 0 THEN
    UPDATE public.profiles
    SET total_points = total_points + v_points,
        updated_at = now()
    WHERE id = v_user;
  END IF;

  RETURN QUERY
    SELECT v_attempt.is_correct, v_points, q.correct_answer, coalesce(q.explanation, '')
    FROM public.questions q
    WHERE q.id = _question_id;
END;
$$;

REVOKE ALL ON FUNCTION public.submit_quiz_answer(uuid, text) FROM PUBLIC, anon;
GRANT EXECUTE ON FUNCTION public.submit_quiz_answer(uuid, text) TO authenticated;
