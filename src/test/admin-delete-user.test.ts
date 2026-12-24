import { describe, it, expect } from "vitest";
import { readFileSync, readdirSync } from "node:fs";
import path from "node:path";

// S3: حذف المستخدم من اللوحة كان بيحذف صف profiles بس، والحساب في auth.users
// بيفضل شغّال — وhandle_new_user بيرجّع يعمل بروفايل جديد. الحذف لازم يروح
// لـauth.users عن طريق دالة SECURITY DEFINER بتفحص دور الأدمن.

const ROOT = path.resolve(__dirname, "../..");
const MIGRATIONS = path.join(ROOT, "supabase/migrations");
const files = readdirSync(MIGRATIONS).filter((f) => f.endsWith(".sql")).sort();
const allSql = files.map((f) => readFileSync(path.join(MIGRATIONS, f), "utf8")).join("\n");
const admin = readFileSync(path.join(ROOT, "src/pages/Admin.tsx"), "utf8");

describe("S3: حذف المستخدم بيحذف الحساب", () => {
  it("فيه دالة admin_delete_user بتحذف من auth.users", () => {
    expect(allSql).toMatch(/create or replace function public\.admin_delete_user\(_user_id uuid\)/i);
    expect(allSql).toMatch(/delete from auth\.users where id = _user_id/i);
  });

  it("الدالة بتفحص دور الأدمن وتمنع حذف الحساب الشخصي", () => {
    const fn = allSql.slice(allSql.search(/create or replace function public\.admin_delete_user/i));
    expect(fn).toMatch(/if not public\.has_role\(auth\.uid\(\), 'admin'/i);
    expect(fn).toMatch(/_user_id = auth\.uid\(\)/i);
  });

  it("الدالة مش متاحة لـanon", () => {
    const fn = allSql.slice(allSql.search(/create or replace function public\.admin_delete_user/i));
    expect(fn).toMatch(/revoke all on function public\.admin_delete_user\(uuid\) from anon/i);
  });

  it("اللوحة بتنادي الدالة مش بتحذف من profiles", () => {
    expect(admin).toContain('supabase.rpc("admin_delete_user", { _user_id: id })');
    expect(admin).not.toMatch(/from\("profiles"\)\s*\.delete\(\)/);
  });
});
