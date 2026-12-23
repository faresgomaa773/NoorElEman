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

/**
 * استنى لحد ما الليّاوت يستقر: بنقيس scrollWidth كل ٣٠٠ms لحد ما تتساوى
 * قيمتين ورا بعض (بحد أقصى ~٣.٦ ثانية). ده انتظار صح، مش إعادة محاولة:
 * بعد ما يستقر بنقيس مرة واحدة وبنفشل لو فيه تجاوز.
 */
const waitForLayoutToSettle = async (page) => {
  let previous = -1;
  for (let attempt = 0; attempt < 12; attempt += 1) {
    const width = await page.evaluate(() => document.documentElement.scrollWidth);
    if (width === previous) return width;
    previous = width;
    await new Promise((r) => setTimeout(r, 300));
  }
  return previous;
};

const auditPage = async (page) => {
  return page.evaluate(() => {
    const describe = (el) => {
      const classes = (el.className || "").toString().trim().split(/\s+/).filter(Boolean).slice(0, 4).join(".");
      const self = el.tagName.toLowerCase() + (el.id ? `#${el.id}` : "") + (classes ? `.${classes}` : "");
      const chain = [];
      let node = el.parentElement;
      for (let i = 0; i < 3 && node && node !== document.body; i += 1) {
        const parentClasses = (node.className || "").toString().trim().split(/\s+/).filter(Boolean).slice(0, 2).join(".");
        chain.unshift(node.tagName.toLowerCase() + (parentClasses ? `.${parentClasses}` : ""));
        node = node.parentElement;
      }
      return [...chain, self].join(" > ");
    };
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
          width: Math.round(r.width),
          selector: describe(el),
          text: (el.textContent || "").trim().slice(0, 40),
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
      const response = await page
        .goto(BASE + route, { waitUntil: "networkidle2", timeout: 45000 })
        .catch(() => null);
      const status = response ? response.status() : 0;
      // مسار بيرجع 404 معناه بنقيس صفحة تانية (SPA fallback) — ده فشل، مش PASS
      if (status >= 400 || status === 0) {
        rows.push(`FAIL  ${size.padEnd(9)} ${route.padEnd(32)} HTTP ${status || "no-response"}`);
        failures.push({ size, route, docSW: 0, vw: 0, out: [], count: 0, httpStatus: status });
        continue;
      }
      await waitForLayoutToSettle(page);
      // قياس واحد بعد الاستقرار، ومفيش محاولة تانية: تجاوز حقيقي = فشل.
      const res = await auditPage(page);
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
    if (f.httpStatus !== undefined) {
      console.error(`  ${f.route} @ ${f.size}  HTTP ${f.httpStatus || "no-response"} — المسار مش بيرجّع صفحة`);
      continue;
    }
    console.error(`  ${f.route} @ ${f.size}  scrollWidth=${f.docSW} clientWidth=${f.vw}  (${f.count} عنصر خارج الشاشة)`);
    for (const o of f.out) {
      console.error(`    ${o.selector}`);
      console.error(`      left=${o.left} right=${o.right} width=${o.width}  «${o.text}»`);
    }
  }
  process.exit(1);
}
console.log("\nOK: no horizontal overflow at any tested width.");
