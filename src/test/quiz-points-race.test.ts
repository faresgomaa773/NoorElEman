import { describe, it, expect } from "vitest";
import { readFileSync, readdirSync } from "node:fs";
import path from "node:path";

// D2: نقطتين لنفس السؤال لو طلبين وصلوا مع بعض. الدالة القديمة كانت بتعمل
// «فيه محاولة صحيحة؟» وبعدها «حط المحاولة» — والطلبين بيعدّوا الفحص سوا.
// الاختبار ده بيتأكد إن آخر تعريف للدالة بيعتمد على قيد قاعدة البيانات
// (on conflict + row_count) مش على الفحص اللي قبله.

const MIGRATIONS = path.resolve(__dirname, "../../supabase/migrations");
const files = readdirSync(MIGRATIONS).filter((f) => f.endsWith(".sql")).sort();
const stripComments = (sql: string) => sql.replace(/--[^\n]*/g, "");

/** آخر ملف بيعرّف submit_quiz_answer هو اللي بيتطبّق في الآخر. */
function lastDefinition() {
  for (const file of [...files].reverse()) {
    const sql = stripComments(readFileSync(path.join(MIGRATIONS, file), "utf8"));
    if (/create (or replace )?function public\.submit_quiz_answer/i.test(sql)) return { file, sql };
  }
  throw new Error("مفيش تعريف لـsubmit_quiz_answer");
}

describe("D2: النقاط محميّة من التزامن", () => {
  it("فيه فهرس فريد جزئي على المحاولة الصحيحة", () => {
    const all = files.map((f) => stripComments(readFileSync(path.join(MIGRATIONS, f), "utf8"))).join("\n");
    expect(all).toMatch(/create unique index if not exists quiz_attempts_one_correct_per_question/i);
    expect(all).toMatch(/where is_correct/i);
  });

  it("آخر تعريف للدالة بيعتمد على on conflict + row_count", () => {
    const { file, sql } = lastDefinition();
    expect(sql, `آخر تعريف في ${file}`).toMatch(/on conflict \(user_id, question_id\) where is_correct do nothing/i);
    expect(sql).toMatch(/get diagnostics v_inserted = row_count/i);
    expect(sql).toMatch(/if v_ok and v_inserted = 1/i);
  });

  it("مفيش فحص «قبل كده؟» قبل الإدخال في آخر تعريف", () => {
    const { sql } = lastDefinition();
    expect(sql).not.toMatch(/select exists \(\s*select 1 from public\.quiz_attempts/i);
  });

  it("الصلاحيات النهائية زي الهاردرننج", () => {
    const { sql } = lastDefinition();
    expect(sql).toMatch(/revoke all on function public\.submit_quiz_answer\(uuid, text\) from anon/i);
    expect(sql).toMatch(/grant execute on function public\.submit_quiz_answer\(uuid, text\) to authenticated/i);
  });
});
