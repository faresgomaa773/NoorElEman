import { describe, it, expect } from "vitest";
import { readFileSync, readdirSync } from "node:fs";
import path from "node:path";

// S1, S4, S8, F1 and F2 in docs/security-audit-pass-2.md, asserted on the
// migrations themselves: the live database is whatever these files produce,
// and the last statement in the chain is what a client can actually call.

const MIGRATIONS_DIR = path.resolve(__dirname, "../../supabase/migrations");
const files = readdirSync(MIGRATIONS_DIR).filter((f) => f.endsWith(".sql")).sort();
const sql = files.map((file) => readFileSync(path.join(MIGRATIONS_DIR, file), "utf8")).join("\n");

/**
 * The body of the last definition of `name` in the chain, i.e. what actually
 * runs. Grant and revoke lines mention the same name, and later migrations
 * mention it in comments, so this anchors on the definition and stops at the
 * end of its dollar-quoted body.
 */
function lastFunctionBody(name: string): string {
  const pattern = new RegExp(`create (?:or replace )?function public\\.${name}\\b`, "g");
  const matches = [...sql.matchAll(pattern)];
  expect(matches.length, `${name} must be defined`).toBeGreaterThan(0);
  const tail = sql.slice(matches[matches.length - 1].index ?? 0);
  const body = /as \$(\w*)\$([\s\S]*?)\$\1\$;/.exec(tail);
  return body ? body[2] : tail;
}

describe("quiz RPC surface after every migration", () => {
  it("gives submit_quiz_answer to signed-in players only", () => {
    const grants = [...sql.matchAll(/grant execute on function public\.submit_quiz_answer\(uuid, text\) to ([^;]+);/g)].map(
      (match) => match[1].trim()
    );
    expect(grants.length).toBeGreaterThan(0);
    expect(grants.at(-1)).toBe("authenticated");
  });

  it("never returns the answer with the question list", () => {
    expect(lastFunctionBody("get_public_questions")).not.toContain("explanation");
  });

  it("caps how fast one account can answer", () => {
    expect(lastFunctionBody("submit_quiz_answer")).toContain("too many attempts");
  });

  it("stops clients reading the questions table directly", () => {
    expect(sql).toMatch(/revoke select on public\.questions from anon, authenticated;/);
  });

  // A table-level REVOKE leaves column grants in place, so the hardening
  // migration has to name every column that was ever granted. Grepping for one
  // column name (what this test used to do) passes even when the list is
  // incomplete, so instead the granted columns are read from the migration that
  // grants them and every one of them must appear in the revoke.
  it("revokes every column that was ever granted on public.questions", () => {
    const columnGrants = [...sql.matchAll(
      /grant select \(([^)]*)\)\s*on public\.questions to ([^;]+);/gi
    )];
    expect(columnGrants.length, "a column-level GRANT on questions must exist to guard").toBeGreaterThan(0);

    const revoked = [...sql.matchAll(
      /revoke select \(([^)]*)\)\s*on public\.questions from ([^;]+);/gi
    )];
    expect(revoked.length, "a column-level REVOKE on questions must exist").toBeGreaterThan(0);

    const columns = (list: string) =>
      list.split(",").map((c) => c.trim().toLowerCase()).filter(Boolean);
    const grantees = (list: string) =>
      list.split(",").map((g) => g.trim().toLowerCase()).filter(Boolean);

    // آخر revoke هو اللي بيحكم؛ اللي قبله ممكن يكون اتلغي بعدين.
    const lastRevoke = revoked.at(-1)!;
    const revokedColumns = new Set(columns(lastRevoke[1]));
    const revokedRoles = new Set(grantees(lastRevoke[2]));

    for (const grant of columnGrants) {
      for (const role of grantees(grant[2])) {
        expect(revokedRoles.has(role), `${role} still holds column grants on questions`).toBe(true);
      }
      for (const column of columns(grant[1])) {
        expect(
          revokedColumns.has(column),
          `العمود ${column} متجرّنت قبل كده ولسه مش متشال في revoke الأعمدة`
        ).toBe(true);
      }
    }
  });

  it("stops anonymous callers reaching the admin question list", () => {
    expect(sql).toMatch(/revoke all on function public\.admin_get_questions\(\) from anon;/);
  });

  it("stops anonymous callers probing has_role", () => {
    expect(sql).toMatch(/revoke all on function public\.has_role\(uuid, public\.app_role\) from anon;/);
  });
});

describe("content tables that production was missing", () => {
  it("creates azkar and duas", () => {
    expect(sql).toMatch(/create table if not exists public\.azkar/);
    expect(sql).toMatch(/create table if not exists public\.duas/);
  });

  it("gives the admin screen a server-side read of every profile", () => {
    expect(sql).toMatch(/create or replace function public\.admin_get_profiles\(\)/);
  });
});
