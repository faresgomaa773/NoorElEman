// فحص تباين آلي بـaxe-core على كل صفحات الموقع في الوضعين، على عرضين.
// بيفشل لو أي عقدة نص تحت 4.5 (أو 3 للنص الكبير)، وبيكتب تقرير في ci-results.
import { chromium } from "playwright";
import { AxeBuilder } from "@axe-core/playwright";
import { mkdirSync, writeFileSync } from "node:fs";

const BASE = process.env.A11Y_BASE_URL ?? "http://localhost:3000";
const ROUTES = [
  "/", "/quran", "/hadith", "/duas", "/morning", "/evening",
  "/tasbih", "/qibla", "/favorites", "/quiz", "/profile",
];
const MODES = ["light", "dark"];
const WIDTHS = [390, 1280];
const CHROME = process.env.CHROME_PATH ?? "/usr/bin/google-chrome";

const browser = await chromium.launch({ executablePath: CHROME, args: ["--no-sandbox"] });
const rows = [];
const incompleteRows = [];

for (const width of WIDTHS) {
  for (const mode of MODES) {
    const context = await browser.newContext({
      viewport: { width, height: 900 },
      colorScheme: mode,
      reducedMotion: "reduce",
    });
    const page = await context.newPage();
    for (const route of ROUTES) {
      await page.goto(`${BASE}${route}`, { waitUntil: "load", timeout: 60000 });
      await page.waitForTimeout(1200);
      // تأكيد إن الوضع اتطبق فعلاً قبل الفحص، وإلا الحاجز بيبقى أخضر وهو مش شايف حاجة
      const applied = await page.evaluate(() => ({
        dark: document.documentElement.classList.contains("dark"),
        scheme: window.matchMedia("(prefers-color-scheme: dark)").matches,
      }));
      if (mode === "dark" && !applied.dark && !applied.scheme) {
        rows.push({ route, width, mode, nodes: 0, worst: null, error: "الوضع الليلي مش متطبق" });
        continue;
      }
      const results = await new AxeBuilder({ page }).withTags(["wcag2aa", "wcag21aa"]).analyze();
      const contrast = results.violations.filter((v) => v.id === "color-contrast");
      const incomplete = results.incomplete.filter((v) => v.id === "color-contrast");
      const nodes = contrast.flatMap((v) => v.nodes.map((n) => ({
        target: n.target.join(" "),
        summary: n.failureSummary?.replace(/\s+/g, " ").slice(0, 200) ?? "",
      })));
      rows.push({ route, width, mode, nodes: nodes.length, details: nodes });
      if (incomplete.length) {
        incompleteRows.push({
          route, width, mode,
          nodes: incomplete.flatMap((v) => v.nodes.map((n) => n.target.join(" "))).slice(0, 10),
        });
      }
    }
    await context.close();
  }
}

await browser.close();

const failing = rows.filter((r) => (r.nodes ?? 0) > 0 || r.error);
const total = rows.reduce((sum, r) => sum + (r.nodes ?? 0), 0);

const lines = [
  "# نتيجة فحص التباين (axe-core)",
  "",
  `- الصفحات: ${ROUTES.length} · الأوضاع: ${MODES.length} · العروض: ${WIDTHS.length}`,
  `- إجمالي الفحوصات: ${rows.length}`,
  `- فحوصات فيها انتهاكات: ${failing.length}`,
  `- إجمالي العقد النصية المخالفة: ${total}`,
  "",
];
if (failing.length === 0) {
  lines.push("مفيش انتهاكات تباين.");
} else {
  lines.push("## الانتهاكات");
  for (const row of failing) {
    lines.push(`### ${row.route} · ${row.width}px · ${row.mode}`);
    if (row.error) lines.push(`- خطأ: ${row.error}`);
    for (const d of row.details ?? []) lines.push(`- \`${d.target}\` — ${d.summary}`);
    lines.push("");
  }
}
if (incompleteRows.length) {
  lines.push("## عناصر مش قادر يحددها (incomplete)");
  for (const row of incompleteRows) {
    lines.push(`- ${row.route} · ${row.width}px · ${row.mode}: ${row.nodes.join(", ")}`);
  }
}

mkdirSync("ci-results", { recursive: true });
writeFileSync("ci-results/a11y.md", lines.join("\n") + "\n", "utf8");
console.log(lines.slice(0, 8).join("\n"));
if (failing.length > 0) {
  console.error(`فشل: ${failing.length} فحص فيه انتهاكات تباين`);
  process.exit(1);
}
