import { describe, it, expect } from "vitest";
import { readFileSync, readdirSync } from "node:fs";
import path from "node:path";

// D3: استعلام سقف المعدل في submit_quiz_answer بيفلتر بـ(user_id, created_at).
// من غير فهرس مركّب، العدّ بيمسح كل محاولات المستخدم.

const MIGRATIONS = path.resolve(__dirname, "../../supabase/migrations");
const files = readdirSync(MIGRATIONS).filter((f) => f.endsWith(".sql")).sort();
const stripComments = (sql: string) => sql.replace(/--[^\n]*/g, "");

describe("D3: فهرس حد المعدل", () => {
  it("فيه فهرس (user_id, created_at) على quiz_attempts", () => {
    const all = files.map((f) => stripComments(readFileSync(path.join(MIGRATIONS, f), "utf8"))).join("\n");
    expect(all).toMatch(
      /create index if not exists idx_quiz_attempts_user_created\s+on public\.quiz_attempts \(user_id, created_at\)/i
    );
  });

  it("استعلام المعدل في آخر تعريف للدالة بيستخدم العمودين", () => {
    const defs = files
      .map((f) => stripComments(readFileSync(path.join(MIGRATIONS, f), "utf8")))
      .filter((sql) => /create (or replace )?function public\.submit_quiz_answer/i.test(sql));
    expect(defs.length).toBeGreaterThan(0);
    const latest = defs[defs.length - 1];
    expect(latest).toMatch(/where a\.user_id = v_user and a\.created_at > now\(\) - interval '10 minutes'/i);
  });
});
