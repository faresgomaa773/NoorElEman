import { describe, it, expect } from "vitest";
import { readFileSync } from "node:fs";
import path from "node:path";

// S2: شيلنا 'unsafe-inline' من script-src في vercel.json. الاختبار ده بيثبّت
// إن الهيدر فعلاً بلا unsafe-inline في script-src (وبيسيبها في style-src، لأن
// الستايلات المضمّنة جزء من Vite/React)، وبيمنع رجوعها بالغلط.

const vercel = JSON.parse(readFileSync(path.resolve(__dirname, "../../vercel.json"), "utf8"));
const csp = vercel.headers
  .flatMap((entry: { headers: { key: string; value: string }[] }) => entry.headers)
  .find((header: { key: string }) => header.key === "Content-Security-Policy")?.value as string;

const directive = (name: string) =>
  csp.split(";").map((part) => part.trim()).find((part) => part.startsWith(`${name} `)) ?? "";

describe("S2: سياسة الأمان بلا سكربت مضمّن", () => {
  it("script-src مش فيه unsafe-inline", () => {
    expect(csp).toBeTruthy();
    expect(directive("script-src")).toBe("script-src 'self'");
  });

  it("style-src لسه فيه unsafe-inline (Vite/React بيحقنوا ستايلات)", () => {
    expect(directive("style-src")).toContain("'unsafe-inline'");
  });

  it("السياسة لسه بتمنع الإطار والتضمين", () => {
    expect(directive("frame-ancestors")).toBe("frame-ancestors 'none'");
    expect(directive("object-src")).toBe("object-src 'none'");
  });
});
