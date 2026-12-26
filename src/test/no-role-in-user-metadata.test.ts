import { readFileSync } from "node:fs";
import path from "node:path";
import { describe, expect, it } from "vitest";

/**
 * S4: `user_metadata` بيتعدّل من المستخدم نفسه، فمينفعش يحمل أي حاجة
 * بتتحكم في الصلاحيات. الدور مكانه `user_roles` — و`useAuth` بيقرا منها
 * بس (وشاشتنا الإدارية كمان).
 */
const auth = readFileSync(path.resolve(__dirname, "../pages/Auth.tsx"), "utf8");
const useAuth = readFileSync(path.resolve(__dirname, "../hooks/useAuth.ts"), "utf8");

describe("الصلاحيات مش في user_metadata", () => {
  it("التسجيل مش بيكتب role في metadata", () => {
    expect(auth).not.toMatch(/data:\s*\{[^}]*role\s*:/);
    expect(auth).toContain("data: { display_name: parsed.output.displayName }");
  });

  it("مفيش قراءة لدور من user_metadata في أي مكان", () => {
    expect(auth).not.toContain("user_metadata?.role");
    expect(useAuth).not.toContain("user_metadata?.role");
    expect(useAuth).not.toContain("user_metadata.role");
  });

  it("الدور بيتقرا من user_roles", () => {
    expect(useAuth).toContain('.from("user_roles")');
  });
});
