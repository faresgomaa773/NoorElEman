// فحص WCAG 1.4.11: حدود أي مكوّن تفاعلي (تعبئته أو إطاره) لازم ≥3:1 ضد اللي حواليه.
// الفحص ده بيمسك الكلاسات الميتة والتوكنز اللي بتقلب، اللي حاجز التباين النصي بيسيبها تعدي.
import { chromium } from "playwright";
import { mkdirSync, writeFileSync, existsSync } from "node:fs";

const BASE = process.env.A11Y_BASE_URL ?? "http://localhost:3000";
const ROUTES = (process.env.A11Y_ROUTES ?? "/,/morning,/evening,/duas,/quran,/tasbih,/quiz").split(",");
const MODES = (process.env.A11Y_MODES ?? "light,dark").split(",");
const WIDTHS = (process.env.A11Y_WIDTHS ?? "390,1280").split(",").map(Number);
const CHROME = process.env.CHROME_PATH ?? (existsSync("/usr/bin/google-chrome") ? "/usr/bin/google-chrome" : undefined);
const REPORT = process.env.A11Y_REPORT ?? "ci-results/a11y-nontext.md";

const srgb = (v) => { const c = v / 255; return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4); };
const lum = ([r, g, b]) => 0.2126 * srgb(r) + 0.7152 * srgb(g) + 0.0722 * srgb(b);
const ratio = (a, b) => { const x = lum(a), y = lum(b); return (Math.max(x, y) + 0.05) / (Math.min(x, y) + 0.05); };
const over = (fg, bg) => { const a = fg[3] ?? 1; return [0, 1, 2].map((k) => Math.round(fg[k] * a + bg[k] * (1 - a))); };
const hex = (c) => "#" + c.slice(0, 3).map((v) => v.toString(16).padStart(2, "0")).join("");

const measure = () => {
  const cv = document.createElement("canvas"); cv.width = cv.height = 1;
  const ctx = cv.getContext("2d");
  const toRgba = (css) => { ctx.clearRect(0, 0, 1, 1); ctx.fillStyle = "#000"; ctx.fillStyle = css; ctx.fillRect(0, 0, 1, 1);
    const d = ctx.getImageData(0, 0, 1, 1).data; return [d[0], d[1], d[2], d[3] / 255]; };
  const over = (fg, bg) => { const a = fg[3] ?? 1; return [0, 1, 2].map((k) => Math.round(fg[k] * a + bg[k] * (1 - a))); };
  const backdrop = (el) => {
    const chain = []; for (let p = el.parentElement; p; p = p.parentElement) chain.push(p); chain.reverse();
    let base = [[255, 255, 255]];
    for (const n of chain) {
      const cs = getComputedStyle(n); const c = toRgba(cs.backgroundColor);
      const stops = (cs.backgroundImage && cs.backgroundImage !== "none")
        ? (cs.backgroundImage.match(/(rgba?\([^)]*\)|#[0-9a-fA-F]{3,8})/g) ?? []).map(toRgba) : [];
      if (stops.length) base = base.flatMap((b) => stops.map((s) => over(s, b))).slice(0, 12);
      else if (c[3] > 0) base = base.map((b) => over(c, b));
    }
    return base;
  };
  const out = [];
  const sel = 'a[href], button, input:not([type="hidden"]), select, textarea, [role="button"], [role="tab"], [role="link"]';
  for (const el of document.querySelectorAll(sel)) {
    const cs = getComputedStyle(el);
    if (cs.display === "none" || cs.visibility === "hidden") continue;
    const r = el.getBoundingClientRect();
    if (r.width < 8 || r.height < 8) continue;
    if (el.closest('button:disabled, [disabled], [aria-disabled="true"]')) continue;
    if (typeof el.checkVisibility === "function" && !el.checkVisibility({ checkOpacity: true, checkVisibilityCSS: true })) continue;
    const bg = toRgba(cs.backgroundColor);
    const bc = toRgba(cs.borderTopColor);
    const bw = parseFloat(cs.borderTopWidth) || 0;
    out.push({
      text: (el.getAttribute("aria-label") || el.textContent || el.tagName).trim().slice(0, 40),
      cls: (el.className?.toString?.() ?? "").slice(0, 60),
      fill: bg,
      border: bw > 0 ? bc : null,
      backdrops: backdrop(el).slice(0, 8),
    });
  }
  return out;
};

const browser = await chromium.launch({ ...(CHROME ? { executablePath: CHROME } : {}), args: ["--no-sandbox"] });
const rows = [];
for (const width of WIDTHS) {
  for (const mode of MODES) {
    const ctx = await browser.newContext({ viewport: { width, height: 900 }, colorScheme: mode, reducedMotion: "reduce" });
    const page = await ctx.newPage();
    for (const route of ROUTES) {
      await page.goto(`${BASE}${route}`, { waitUntil: "load", timeout: 60000 });
      await page.waitForTimeout(1000);
      const applied = await page.evaluate(() => document.documentElement.classList.contains("dark"));
      if (mode === "dark" && !applied) { rows.push({ route, width, mode, bad: [{ text: "html.dark", cls: "", ratio: 0, kind: "الوضع", fg: ["", ""] }], checked: 0 }); continue; }
      const measured = await page.evaluate(measure);
      const bad = [];
      for (const m of measured) {
        const edges = [];
        if (m.fill[3] > 0) for (const b of m.backdrops) edges.push({ kind: "تعبئة", color: over(m.fill, b), against: b });
        if (m.border && m.border[3] > 0) for (const b of m.backdrops) edges.push({ kind: "إطار", color: over(m.border, b), against: b });
        if (!edges.length) continue;
        let worst = null;
        for (const e of edges) { const cr = ratio(e.color, e.against); if (!worst || cr < worst.cr) worst = { cr, ...e }; }
        if (worst.cr < 3) bad.push({ text: m.text, cls: m.cls, ratio: worst.cr, kind: worst.kind, fg: [hex(worst.color), hex(worst.against)] });
      }
      bad.sort((a, b) => a.ratio - b.ratio);
      rows.push({ route, width, mode, bad, checked: measured.length });
    }
    await ctx.close();
  }
}
await browser.close();

const failing = rows.filter((r) => r.bad.length);
const totalBad = rows.reduce((s, r) => s + r.bad.length, 0);
const lines = [
  "# فحص التباين غير النصي (WCAG 1.4.11)",
  "",
  `- الصفحات: ${ROUTES.length} · الأوضاع: ${MODES.length} · العروض: ${WIDTHS.length}`,
  `- مكوّنات مفحوصة: ${rows.reduce((s, r) => s + r.checked, 0)}`,
  `- فحوصات فيها مخالفة: ${failing.length}`,
  `- مكوّنات تحت 3:1: ${totalBad}`,
  "",
];
if (!failing.length) lines.push("مفيش مخالفات في حدود المكوّنات.");
else {
  lines.push("## المخالفات");
  for (const r of failing) {
    lines.push(`### ${r.route} · ${r.width}px · ${r.mode}`);
    for (const b of r.bad.slice(0, 8)) lines.push(`- "${b.text}" .${b.cls.split(" ").slice(0, 2).join(".")} — ${b.kind} ${b.fg[0]} على ${b.fg[1]} = ${b.ratio.toFixed(2)}`);
    lines.push("");
  }
}
mkdirSync("ci-results", { recursive: true });
writeFileSync(REPORT, lines.join("\n") + "\n", "utf8");
console.log(lines.slice(0, 6).join("\n"));
if (failing.length) process.exit(1);
