-- Quiz attempts: only the server function may write them, and the lookup it
-- does on every answer gets an index.
--
-- Before: "Users can insert their own attempts" let any signed-in client insert
-- a row directly. The row's correctness was computed by a trigger, so it could
-- not fake a correct answer, but it could still spray rows and, with points now
-- credited by submit_quiz_answer, it is no longer a path anyone needs.
--
-- submit_quiz_answer is SECURITY DEFINER, so it writes as the table owner and
-- does not depend on this policy.
--
-- Run once, in the Supabase SQL editor or with `supabase db push`.
-- Apply it after 20261212090000_quiz_points.sql: before that migration nothing
-- credits points, so removing direct inserts only closes an unused path.

DROP POLICY IF EXISTS "Users can insert their own attempts" ON public.quiz_attempts;

-- The "have they answered this one correctly before" check runs per answer.
CREATE INDEX IF NOT EXISTS idx_quiz_attempts_user_question
  ON public.quiz_attempts (user_id, question_id);
