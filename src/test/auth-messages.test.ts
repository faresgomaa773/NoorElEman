import { describe, it, expect } from "vitest";
import { formatAuthError, GENERIC_AUTH_FAILURE } from "../lib/auth-messages";

// S3 in docs/security-audit-pass-2.md: "this email is already registered" told
// anyone with a script which addresses have accounts. Every signup failure now
// reads the same, and provider text is never forwarded as-is.

describe("sign-in and sign-up messages", () => {
  it("does not reveal whether an address has an account", () => {
    for (const message of [
      "User already registered",
      "A user with this email address has already been registered",
      "already exists",
      "المستخدم مسجّل بالفعل",
    ]) {
      expect(formatAuthError(message)).toBe(GENERIC_AUTH_FAILURE);
    }
  });

  it("never forwards provider text it does not recognise", () => {
    expect(formatAuthError("unexpected internal detail: 500")).toBe(GENERIC_AUTH_FAILURE);
    expect(formatAuthError("")).toBe(GENERIC_AUTH_FAILURE);
  });

  it("still explains the failures that are safe to explain", () => {
    expect(formatAuthError("Invalid login credentials")).toContain("غير صحيحة");
    expect(formatAuthError("Password is too weak")).toContain("ضعيفة");
    expect(formatAuthError("Email not confirmed")).toContain("تأكيد");
  });
});
