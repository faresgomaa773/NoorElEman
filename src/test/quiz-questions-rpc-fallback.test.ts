import { beforeEach, describe, expect, it, vi } from "vitest";

/**
 * توافق الكويز مع قاعدة لسه فيها النسخة القديمة من `get_public_questions`.
 *
 * النداء بالوسيط على قاعدة قديمة بيرجع PGRST202، وساعتها لازم نعيد النداء من
 * غير وسيط بدل ما الكويز يرجع للأسئلة المدمجة ويسيب أسئلة القاعدة مخفية.
 */

type RpcReply = { data: unknown; error: { message: string; code?: string } | null };
const calls: Array<{ fn: string; args?: Record<string, unknown> }> = [];
const replies: RpcReply[] = [];

vi.mock("@/integrations/supabase/client", () => ({
  supabase: {
    rpc: (fn: string, args?: Record<string, unknown>) => {
      calls.push({ fn, args });
      const next = replies.shift() ?? { data: null, error: null };
      return Promise.resolve(next);
    },
  },
}));

const { fetchPublicQuestions } = await import("@/lib/quizQuestions");

beforeEach(() => {
  calls.length = 0;
  replies.length = 0;
});

describe("fetchPublicQuestions — توافق مع القاعدة القديمة", () => {
  it("بينادي بالوسيط الأول", async () => {
    replies.push({ data: [{ id: "q1" }], error: null });
    const result = await fetchPublicQuestions(200);
    expect(calls).toHaveLength(1);
    expect(calls[0].fn).toBe("get_public_questions");
    expect(calls[0].args).toEqual({ limit_count: 200 });
    expect(result.data).toEqual([{ id: "q1" }]);
  });

  it("لو القاعدة قديمة (PGRST202) بيعيد النداء من غير وسيط ويستخدم نتيجته", async () => {
    replies.push({
      data: null,
      error: {
        code: "PGRST202",
        message: "Could not find the function public.get_public_questions(limit_count) in the schema cache",
      },
    });
    replies.push({ data: [{ id: "legacy" }], error: null });

    const result = await fetchPublicQuestions(200);

    expect(calls).toHaveLength(2);
    expect(calls[0].args).toEqual({ limit_count: 200 });
    expect(calls[1].fn).toBe("get_public_questions");
    expect(calls[1].args).toBeUndefined();
    expect(result.error).toBeNull();
    expect(result.data).toEqual([{ id: "legacy" }]);
  });

  it("بيسيب أي خطأ تاني زي ما هو من غير إعادة محاولة", async () => {
    replies.push({ data: null, error: { code: "42501", message: "permission denied for function" } });
    const result = await fetchPublicQuestions(200);
    expect(calls).toHaveLength(1);
    expect(result.error?.code).toBe("42501");
  });

  it("404 مش بتاعة الدالة مش بتعمل إعادة محاولة", async () => {
    replies.push({ data: null, error: { code: "404", message: "Not found" } });
    const result = await fetchPublicQuestions(200);
    expect(calls).toHaveLength(1);
    expect(result.error?.code).toBe("404");
  });
});
