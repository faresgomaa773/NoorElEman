// قياس أطول توقف للـmain thread وانت بتفتح كتاب حديث كبير (البخاري).
// بيشتغل على نسختين: قبل (main) وبعد (فرع العامل) — نفس الكتاب، نفس الجهاز،
// نفس التبطيء ٤× (CPU throttling) اللي بيقرّب من تليفون متوسط.
import puppeteer from "puppeteer-core";

const BASE = process.env.BASE || "http://127.0.0.1:4173";
const ROUTE = process.env.ROUTE || "/hadith/sahih-al-bukhari";
const THROTTLE = Number(process.env.THROTTLE || 4);
const LABEL = process.env.LABEL || "run";
const SEARCH = process.env.SEARCH || "الصلاة";

const browser = await puppeteer.launch({
  executablePath: "/usr/bin/google-chrome",
  headless: "new",
  args: ["--no-sandbox", "--disable-dev-shm-usage", "--js-flags=--expose-gc"],
});

const page = await browser.newPage();
await page.setViewport({ width: 390, height: 844, deviceScaleFactor: 1 });
const client = await page.createCDPSession();
await client.send("Emulation.setCPUThrottlingRate", { rate: THROTTLE });

// نسجّل كل long task (>=٥٠ مللي) من أول لحظة، قبل أي سكربت للتطبيق
await page.evaluateOnNewDocument(() => {
  window.__longTasks = [];
  window.__marks = [];
  try {
    new PerformanceObserver((list) => {
      for (const entry of list.getEntries()) {
        window.__longTasks.push({ start: entry.startTime, duration: entry.duration });
      }
    }).observe({ entryTypes: ["longtask"] });
  } catch {
    /* المتصفح مش بيدعم longtask */
  }
  window.__mark = (name) => window.__marks.push({ name, t: performance.now() });
});

const mark = (name) => page.evaluate((n) => window.__mark?.(n), name);
const readLongTasks = () => page.evaluate(() => window.__longTasks.slice());
const readMarks = () => page.evaluate(() => window.__marks.slice());

const maxOf = (tasks) => (tasks.length ? Math.max(...tasks.map((t) => t.duration)) : 0);
const sumOf = (tasks) => tasks.reduce((a, t) => a + t.duration, 0);
const round = (n) => Math.round(n * 10) / 10;

const result = { label: LABEL, base: BASE, route: ROUTE, throttle: THROTTLE, phases: {} };

// ── المرحلة ١: فتح الكتاب ────────────────────────────────────────────────
await mark("open-start");
const t0 = Date.now();
await page.goto(`${BASE}${ROUTE}`, { waitUntil: "domcontentloaded", timeout: 120000 });
await page.waitForSelector('[data-testid="hadith-book-reader"]', { timeout: 120000 });
// أول ما أول حديث يظهر في الصفحة (مش الهيكل بس)
await page.waitForFunction(
  () => document.querySelectorAll('[data-testid="hadith-book-reader"] [aria-label="نسخ الحديث"]').length > 0,
  { timeout: 180000 }
);
const tFirstHadith = Date.now() - t0;
await new Promise((r) => setTimeout(r, 1500));
const openTasks = await readLongTasks();
result.phases.open = {
  wallMs: tFirstHadith,
  longTaskCount: openTasks.length,
  longestMs: round(maxOf(openTasks)),
  totalMs: round(sumOf(openTasks)),
};

// ── المرحلة ٢: البحث داخل الكتاب ────────────────────────────────────────
const searchSelector = '[data-testid="hadith-book-reader"] input[aria-label*="ابحث"]';
const input = await page.$(searchSelector);
if (input) {
  await page.evaluate(() => (window.__longTasks = []));
  await mark("search-start");
  const s0 = Date.now();
  await input.type(SEARCH, { delay: 60 });
  await new Promise((r) => setTimeout(r, 2500));
  const searchTasks = await readLongTasks();
  result.phases.search = {
    wallMs: Date.now() - s0,
    longTaskCount: searchTasks.length,
    longestMs: round(maxOf(searchTasks)),
    totalMs: round(sumOf(searchTasks)),
  };
} else {
  result.phases.search = { error: "مش لاقي خانة البحث" };
}

// ── المرحلة ٣: التنقل لصفحة تانية ───────────────────────────────────────
const clickedNext = await page.evaluate(() => {
  const buttons = Array.from(
    document.querySelectorAll('[data-testid="hadith-book-reader"] button')
  );
  const next = buttons.find((b) => (b.textContent || "").includes("الصفحة التالية"));
  if (!next || next.disabled) return false;
  next.click();
  return true;
});
if (clickedNext) {
  const p0 = Date.now();
  await new Promise((r) => setTimeout(r, 1500));
  await new Promise((r) => setTimeout(r, 1500));
  const pageTasks = await readLongTasks();
  result.phases.nextPage = {
    wallMs: Date.now() - p0,
    longTaskCount: pageTasks.length,
    longestMs: round(maxOf(pageTasks)),
    totalMs: round(sumOf(pageTasks)),
  };
}

result.marks = await readMarks();
result.hadithsRendered = await page.evaluate(
  () => document.querySelectorAll('[data-testid="hadith-book-reader"] [aria-label="نسخ الحديث"]').length
);

console.log(JSON.stringify(result, null, 2));
await browser.close();
