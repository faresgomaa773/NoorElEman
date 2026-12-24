import { describe, it, expect } from "vitest";
import { readFileSync, readdirSync } from "node:fs";
import path from "node:path";

// S1: الملف 20261212093000_quiz_backend_safe.sql مكتوب إنه يتشغّل على أي حالة
// وأكتر من مرة. لو ساب grant أوسع من الهاردرننج، إعادة تشغيله بترجّع الثغرة.
// الاختبار ده بيتأكد من تلات حاجات:
//   ١) صلاحيات الملف الآمن النهائية = نفس صلاحيات 20261216000000_security_hardening.
//   ٢) الهاردرننج بييجي بعده في الترتيب (رقمه أكبر)، يعني آخر حاجة بتتطبّق.
//   ٣) مفيش ملف بعد الهاردرننج بيرجّع grant لـanon على submit_quiz_answer.

const MIGRATIONS = path.resolve(__dirname, "../../supabase/migrations");
const SAFE = "20261212093000_quiz_backend_safe.sql";
const HARDENING = "20261216000000_security_hardening.sql";

const read = (file: string) => readFileSync(path.join(MIGRATIONS, file), "utf8");

/** بيشيل الكومنتات عشان مانقراش grant مذكور في شرح. */
const stripComments = (sql: string) => sql.replace(/--[^\n]*/g, "");

/** آخر grant/revoke بيتطبّق على دالة معيّنة، من الآخر للأول. */
function finalGrants(sql: string, fnName: string) {
  const lines = stripComments(sql).split("\n");
  const grants = new Set<string>();
  let revokedFromPublic = false;
  for (const line of lines) {
    const l = line.trim().toLowerCase();
    if (!l.includes(fnName)) continue;
    const to = l.match(/grant execute on function [^(]+\([^)]*\) to ([^;]+);/);
    if (to) {
      to[1].split(",").forEach((role) => grants.add(role.trim()));
      continue;
    }
    const from = l.match(/revoke all on function [^(]+\([^)]*\) from ([^;]+);/);
    if (from) {
      from[1].split(",").forEach((role) => grants.delete(role.trim()));
      if (from[1].includes("public")) revokedFromPublic = true;
    }
  }
  return { grants: [...grants].sort(), revokedFromPublic };
}

describe("S1: إعادة تشغيل ملف الكويز الآمن ما ترجّعش صلاحية", () => {
  it("submit_quiz_answer مش متاح لـanon في الملف الآمن ولا في الهاردرننج", () => {
    const safe = finalGrants(read(SAFE), "submit_quiz_answer");
    const hard = finalGrants(read(HARDENING), "submit_quiz_answer");
    expect(safe.grants).not.toContain("anon");
    expect(safe.grants).toEqual(hard.grants);
    expect(safe.grants).toEqual(["authenticated"]);
  });

  it("get_public_questions متاح للزوار بس مش لـpublic", () => {
    const safe = finalGrants(read(SAFE), "get_public_questions");
    const hard = finalGrants(read(HARDENING), "get_public_questions");
    expect(safe.grants).not.toContain("public");
    expect(safe.grants).toEqual(hard.grants);
  });

  it("admin_get_questions مش متاح لـanon", () => {
    const safe = finalGrants(read(SAFE), "admin_get_questions");
    expect(safe.grants).not.toContain("anon");
  });

  it("الهاردرننج آخر ملف بيلمس صلاحيات الكويز", () => {
    const files = readdirSync(MIGRATIONS).filter((f) => f.endsWith(".sql")).sort();
    const hardeningIndex = files.indexOf(HARDENING);
    expect(hardeningIndex).toBeGreaterThan(-1);
    const safeIndex = files.indexOf(SAFE);
    expect(hardeningIndex).toBeGreaterThan(safeIndex);

    const after = files.slice(hardeningIndex + 1);
    for (const file of after) {
      const sql = stripComments(read(file));
      const regrant = /grant execute on function public\.submit_quiz_answer\([^)]*\) to [^;]*anon/i.test(sql);
      expect(regrant, `${file} بيرجّع صلاحية anon على submit_quiz_answer`).toBe(false);
    }
  });
});
