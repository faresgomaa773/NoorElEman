/**
 * One place for what the visitor is told when sign-in or sign-up fails.
 *
 * Two rules:
 *  - Never confirm whether an address has an account. "This email is already
 *    registered" is a free user-enumeration oracle for anyone with a script.
 *  - Never forward the raw provider message: it carries the same leak, plus
 *    internal details nobody outside the project needs.
 */
const GENERIC_AUTH_FAILURE =
  "مش قادرين نكمل الطلب ده دلوقتي. راجع البيانات وجرّب تاني بعد شوية.";

export function formatAuthError(msg: string): string {
  const lower = (msg ?? "").toLowerCase();

  if (lower.includes("weak") || lower.includes("easy to guess") || lower.includes("pwned")) {
    return "كلمة المرور ضعيفة أو شائعة جداً، يرجى اختيار كلمة مرور أقوى تحتوي على حروف وأرقام.";
  }
  if (lower.includes("invalid login credentials")) {
    return "البريد الإلكتروني أو كلمة المرور غير صحيحة.";
  }
  if (
    lower.includes("already registered") ||
    lower.includes("already exists") ||
    lower.includes("user already") ||
    msg.includes("مسجّل بالفعل")
  ) {
    // Deliberately indistinguishable from any other failure.
    return GENERIC_AUTH_FAILURE;
  }
  if (lower.includes("email not confirmed")) {
    return "يرجى تأكيد بريدك الإلكتروني أو إعادة المحاولة.";
  }
  if (lower.includes("rate limit") || lower.includes("too many requests")) {
    return "تم إرسال طلبات كثيرة، يرجى الانتظار قليلاً ثم المحاولة مرة أخرى.";
  }
  return GENERIC_AUTH_FAILURE;
}

export { GENERIC_AUTH_FAILURE };
