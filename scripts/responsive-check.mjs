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
import { readFileSync } from "node:fs";
import { join } from "node:path";

const BASE = process.env.BASE || "http://127.0.0.1:4173";
const SIZES = (process.env.SIZES || "360x800,375x812,390x844,768x1024").split(",");
// كل مسار حقيقي: من sitemap.xml اللي البناء بيكتبه، + مسارات الحساب، + 404.
// القايمة اليدوية القديمة كانت بتسيب صفحات الكتب والسور والأبواب (اللي فيها العيب).
function routesFromSitemap() {
  try {
    const xml = readFileSync(join(process.cwd(), "public", "sitemap.xml"), "utf8");
    const paths = [...xml.matchAll(/<loc>([^<]+)<\/loc>/g)].map((m) => m[1].replace(/^https?:\/\/[^/]+/, "") || "/");
    return [...new Set(paths)];
  } catch {
    return [];
  }
}

const ROUTES = (
  process.env.ROUTES ||
  [...routesFromSitemap(), "/favorites", "/profile", "/admin", "/auth", "/no-such-page"].join(",")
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
const CONCURRENCY = Number(process.env.CONCURRENCY || 4);

const auditPage = async (page) => {
  return page.evaluate(() => {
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
};

// كل حجم بيشتغل على مجمّع صفحات متوازي، وإلا ١٥٣ مسار × ٤ أحجام = دقايق.
for (const size of SIZES) {
  const [width, height] = size.split("x").map(Number);
  const queue = [...ROUTES];
  const workers = Array.from({ length: Math.min(CONCURRENCY, queue.length) }, async () => {
    const page = await browser.newPage();
    await page.setViewport({ width, height });
    while (queue.length) {
      const route = queue.shift();
      await page.goto(BASE + route, { waitUntil: "networkidle2", timeout: 45000 }).catch(() => {});
      await new Promise((r) => setTimeout(r, 600));
      let res = await auditPage(page);
      // إعادة قياس واحدة بعد استقرار التخطيط: عنصر لسه بيتحمّل مش عيب،
      // والتجاوز الحقيقي بيفضل موجود بعد الانتظار.
      if (!(res.docSW <= res.vw && res.count === 0)) {
        await new Promise((r) => setTimeout(r, 1200));
        const again = await auditPage(page);
        if (again.docSW <= again.vw && again.count === 0) res = again;
        else res = { ...again, retried: true };
      }
      const ok = res.docSW <= res.vw && res.count === 0;
      rows.push(`${ok ? "PASS" : "FAIL"}  ${size.padEnd(9)} ${route.padEnd(32)} scrollWidth=${res.docSW} viewport=${res.vw} offenders=${res.count}`);
      if (!ok) failures.push({ size, route, ...res });
    }
    await page.close();
  });
  await Promise.all(workers);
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
