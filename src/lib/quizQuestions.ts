import { supabase } from "@/integrations/supabase/client";

/**
 * جلب أسئلة الكويز العامة من القاعدة، مع توافق مع القاعدة القديمة.
 *
 * بعد ما الدالة بقت `get_public_questions(limit_count integer default 200)`،
 * أي قاعدة لسه فيها النسخة القديمة من غير وسيط بترفض النداء بالوسيط بـ
 * `PGRST202` (PostgREST مش لاقي الدالة بالشكل ده). قبل كده كان الكويز بيرجع
 * للأسئلة المدمجة في التطبيق وأسئلة القاعدة ما بتظهرش خالص.
 *
 * فبننده بالوسيط الأول (النسخة الجديدة)، ولو الرفض كان «الدالة مش موجودة
 * بالشكل ده» بنعيد النداء من غير وسيط. أي خطأ تاني بيترجع زي ما هو.
 */

export interface QuizQuestionsResult<T> {
  data: T[] | null;
  error: { message: string; code?: string } | null;
}

const MISSING_FUNCTION_CODE = "PGRST202";

function isMissingFunction(error: { message?: string; code?: string } | null): boolean {
  if (!error) return false;
  if (error.code === MISSING_FUNCTION_CODE) return true;
  const message = error.message ?? "";
  // PostgREST بيقول اسم الدالة في الرسالة، وده بيمنع إعادة المحاولة على 404
  // مالوش علاقة بالدالة.
  return /could not find the function|does not exist/i.test(message) &&
    /get_public_questions/i.test(message);
}

export async function fetchPublicQuestions<T>(limit: number): Promise<QuizQuestionsResult<T>> {
  const withLimit = await supabase.rpc("get_public_questions", { limit_count: limit });
  if (!withLimit.error) return withLimit as QuizQuestionsResult<T>;

  const error = withLimit.error as { message?: string; code?: string };
  if (!isMissingFunction(error)) return withLimit as QuizQuestionsResult<T>;

  const withoutLimit = await supabase.rpc("get_public_questions");
  return withoutLimit as QuizQuestionsResult<T>;
}
