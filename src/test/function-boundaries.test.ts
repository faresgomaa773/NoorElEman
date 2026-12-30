import { it, expect } from "vitest";
import { readFileSync, readdirSync } from "node:fs";
import path from "node:path";

const dir = path.resolve(__dirname, "../../supabase/migrations");
const sql = readdirSync(dir).filter(f => f.endsWith(".sql")).sort()
  .map(f => readFileSync(path.join(dir, f), "utf8")).join("\n").replace(/--[^\n]*/g, "").toLowerCase();

it("preserves the guest question RPC and pins the effective search paths", () => {
  for (const name of ["admin_delete_user", "admin_get_profiles", "admin_get_questions",
    "submit_quiz_answer", "has_role", "handle_new_user", "get_public_questions"]) {
    const statements = sql.split(";").filter(s => s.includes("function public." + name + "("));
    const latest = statements.filter(s => s.includes("search_path")).at(-1);
    expect(latest).toContain("set search_path = pg_catalog, pg_temp");
  }
  const grants = sql.split(";").filter(s => s.includes("function public.get_public_questions(integer)") &&
    /grant |revoke /.test(s));
  expect(grants.at(-1)).toContain("to anon, authenticated");
});

it("keeps triggers separate from client RPCs", () => {
  for (const name of ["handle_new_user", "prevent_points_self_update", "update_updated_at_column"]) {
    expect(sql).toContain("revoke execute on function public." + name + "() from public, anon, authenticated");
  }
});
