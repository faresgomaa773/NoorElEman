import { describe, it, expect } from "vitest";
import { readFileSync } from "node:fs";

/**
 * كل مسار في التطبيق لازم يتفتح لوحده من لينك مباشر.
 *
 * على Vercel الترتيب: redirects → الملفات اللي اتولدت في dist → rewrites
 * (vercel.com/docs/routing). يعني المسار اللي بيتفتح لينك مباشر لازم يكون
 * واحد من تلاتة: صفحة متولّدة وقت البناء (prerender)، أو redirect، أو
 * rewrite. اللي مايكونش فيهم بيرجع 404 من Vercel قبل ما يوصل للتطبيق —
 * وده اللي حصل مع /qibla.
 *
 * الاختبار ده بيفشل لو اتضاف مسار جديد واتنسي في التلاتة.
 */
const app = readFileSync("src/App.tsx", "utf8");
const prerender = readFileSync("scripts/prerender-routes.mjs", "utf8");
const vercel = JSON.parse(readFileSync("vercel.json", "utf8")) as {
  redirects?: { source: string }[];
  rewrites?: { source: string }[];
};

const appRoutes = [...app.matchAll(/<Route\s+path="([^"]+)"/g)]
  .map((match) => match[1])
  // المسارات اللي فيها : معامل بتتولّد من المحتوى، و"*" صفحة الخطأ.
  .filter((path) => path !== "*" && !path.includes(":"));

const prerendered = new Set([...prerender.matchAll(/path:\s*"(\/[^"]*)"/g)].map((match) => match[1]));
const redirected = new Set((vercel.redirects ?? []).map((rule) => rule.source));
const rewritten = new Set((vercel.rewrites ?? []).map((rule) => rule.source));

describe("direct links", () => {
  it("every static route resolves when opened directly", () => {
    const uncovered = appRoutes.filter(
      (path) => !prerendered.has(path) && !redirected.has(path) && !rewritten.has(path),
    );
    expect(uncovered).toEqual([]);
  });

  it("the qibla page is reachable by its own link", () => {
    expect(appRoutes).toContain("/qibla");
    expect(prerendered.has("/qibla")).toBe(true);
  });

  it("its alias redirects instead of 404ing", () => {
    expect(redirected.has("/qibla-direction")).toBe(true);
  });

  it("unknown paths still fall through to the real 404 page", () => {
    // سياسة الموقع: مفيش catch-all، عشان الصفحات الغلط ترجع 404 حقيقية.
    expect((vercel.rewrites ?? []).map((rule) => rule.source)).not.toContain("/(.*)");
  });
});
