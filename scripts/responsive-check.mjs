#!/usr/bin/env node
/**
 * Responsive overflow gate.
 *
 * Fails when any route can be scrolled horizontally at any of the target
 * widths (documentElement.scrollWidth > clientWidth), or when an element
 * sticks out past the left/right edge of the viewport.
 *
 *   node scripts/responsive-check.mjs
 *   BASE=https://nooreleman.site node scripts/responsive-check.mjs
 *   SIZES=360x800,375x812 node scripts/responsive-check.mjs
 *
 * Needs a browser driver, dev-only:  npm i -D puppeteer-core
 * (or a global `puppeteer`). Chrome path: CHROME_PATH (default /usr/bin/google-chrome).
 */
import process from "node:process";

const BASE = process.env.BASE || "http://127.0.0.1:4173";
const SIZES = (process.env.SIZES || "360x800,375x812,390x844,768x1024").split(",");
const ROUTES = (
  process.env.ROUTES ||
  "/,/quran,/morning,/duas,/hadith,/tasbih,/search,/profile,/quiz,/favorites,/no-such-page"
).split(",");
const CHROME = process.env.CHROME_PATH || "/usr/bin/google-chrome";

let puppeteer;
try {
  puppeteer = (await import("puppeteer-core")).default;
} catch {
  try {
    puppeteer = (await import("puppeteer")).default;
  } catch {
    console.error("Missing browser driver. Install once, dev-only:  npm i -D puppeteer-core");
    process.exit(2);
  }
}

const browser = await puppeteer.launch({
  executablePath: CHROME,
  args: ["--no-sandbox"],
  headless: "new",
});

const failures = [];
const rows = [];

for (const size of SIZES) {
  const [width, height] = size.split("x").map(Number);
  const page = await browser.newPage();
  await page.setViewport({ width, height });
  for (const route of ROUTES) {
    await page.goto(BASE + route, { waitUntil: "networkidle2", timeout: 45000 }).catch(() => {});
    await new Promise((r) => setTimeout(r, 600));
    const res = await page.evaluate(() => {
      const vw = document.documentElement.clientWidth;
      const docSW = document.documentElement.scrollWidth;
      const out = [];
      for (const el of document.querySelectorAll("body *")) {
        const r = el.getBoundingClientRect();
        if (!r.width || !r.height) continue;
        // sr-only / visually hidden nodes are 1px by design
        if (el.clientWidth <= 1 && el.clientHeight <= 1) continue;
        if (r.right > vw + 0.5 || r.left < -0.5) {
          out.push({
            left: Math.round(r.left),
            right: Math.round(r.right),
            cls: (el.className || "").toString().slice(0, 70),
            text: (el.textContent || "").trim().slice(0, 30),
          });
        }
      }
      return { vw, docSW, out: out.slice(0, 5), count: out.length };
    });
    const ok = res.docSW <= res.vw && res.count === 0;
    rows.push(`${ok ? "PASS" : "FAIL"}  ${size.padEnd(9)} ${route.padEnd(16)} scrollWidth=${res.docSW} viewport=${res.vw} offenders=${res.count}`);
    if (!ok) failures.push({ size, route, ...res });
  }
  await page.close();
}

await browser.close();
console.log(rows.join("\n"));
if (failures.length) {
  console.error(`\n${failures.length} responsive failure(s):`);
  for (const f of failures) {
    console.error(`  ${f.route} @ ${f.size}  scrollWidth=${f.docSW} viewport=${f.vw}`);
    for (const o of f.out) console.error(`    left=${o.left} right=${o.right} <${o.cls}> "${o.text}"`);
  }
  process.exit(1);
}
console.log("\nOK: no horizontal overflow at any tested width.");
