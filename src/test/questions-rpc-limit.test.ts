import { readFileSync, readdirSync } from "node:fs";
import path from "node:path";
import { describe, expect, it } from "vitest";

/**
 * D6: `get_public_questions` كانت بترجّع كل أسئلة الكويز لكل زائر.
 *
 * الفايدة المقيسة في الـPR هي **حجم الرد** (سقف صفوف)، مش زمن الفرز:
 * `order by random()` بيمس الجدول كله لأنه volatile ومش بيستخدم index.
 */
const MIGRATIONS = path.resolve(__dirname, "../../supabase/migrations");
const latest = readdirSync(MIGRATIONS)
  .filter((f) => f.endsWith(".sql"))
  .sort()
  .filter((f) => /create\s+(?:or\s+replace\s+)?function\s+public\.get_public_questions\s*\(/i.test(readFileSync(path.join(MIGRATIONS, f), "utf8")))
  .at(-1) as string;

const sql = readFileSync(path.join(MIGRATIONS, latest), "utf8").replace(/--[^\n]*/g, "");
const quiz = readFileSync(path.resolve(__dirname, "../pages/Quiz.tsx"), "utf8");
const helper = readFileSync(path.resolve(__dirname, "../lib/quizQuestions.ts"), "utf8");
const client = readFileSync(path.resolve(__dirname, "../integrations/supabase/client.ts"), "utf8");

describe("D6: سقف أسئلة الكويز", () => {
  it("آخر migration بتعرّف الدالة بسقف صفوف", () => {
    expect(sql).toContain("get_public_questions(limit_count integer default 200)");
    expect(sql.toLowerCase()).toContain("limit greatest(1, least(coalesce(limit_count, 200), 500))");
  });

  it("الملف آمن يتشغّل أكتر من مرة", () => {
    expect(sql).toContain("create or replace function public.get_public_questions(limit_count integer default 200)");
    expect(sql.toLowerCase()).toContain("drop function if exists public.get_public_questions();");
    expect(sql).not.toMatch(/\bcreate function public\.get_public_questions/);
  });

  it("الدالة القديمة من غير وسيط اتشالت", () => {
    expect(sql.toLowerCase()).toContain("drop function if exists public.get_public_questions();");
  });

  it("الصلاحيات زي ما هي: anon و authenticated، مش public", () => {
    expect(sql).toContain("revoke all on function public.get_public_questions(integer) from public;");
    expect(sql).toContain("grant execute on function public.get_public_questions(integer) to anon, authenticated;");
  });

  it("العميل بيطلب مجموعة محدودة", () => {
    expect(quiz).toContain("fetchPublicQuestions<Question>(QUIZ_POOL_LIMIT)");
    expect(quiz).toMatch(/const QUIZ_POOL_LIMIT = \d+;/);
    expect(helper).toContain('supabase.rpc("get_public_questions", { limit_count: limit })');
  });

  it("الوضع المحلي بيحترم نفس السقف", () => {
    expect(client).toContain("args?.limit_count ?? 200");
    expect(client).toContain("500");
  });
});
