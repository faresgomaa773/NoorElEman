import { describe, it, expect } from "vitest";
import { readFileSync } from "node:fs";
import path from "node:path";

// D1: اللوحة كانت بتقرا جدول profiles مباشرة. سياسة RLS بتسمح للمستخدم بقراءة
// بروفايله بس، فالأدمن كان بيشوف صف واحد أو صفر بدل كل المستخدمين — ومن غير
// أي خطأ. القراءة لازم تبقى من admin_get_profiles() (SECURITY DEFINER + فحص دور).

const admin = readFileSync(path.resolve(__dirname, "../pages/Admin.tsx"), "utf8");

describe("D1: قائمة المستخدمين في اللوحة", () => {
  it("بتقرا من الدالة الإدارية", () => {
    expect(admin).toContain('supabase.rpc("admin_get_profiles")');
  });

  it("مش بتقرا جدول profiles مباشرة للعرض", () => {
    expect(admin).not.toMatch(/from\("profiles"\)\s*\.select/);
  });

  it("الإحصائيات بتتحسب من نفس الصفوف اللي جاية من الدالة", () => {
    expect(admin).toMatch(/users:\s*p\.data\.length/);
  });
});
