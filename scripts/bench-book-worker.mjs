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

const network = [];
page.on("response", async (res) => {
  const url = res.url();
  if (!/jsdelivr|hadith-api/.test(url)) return;
  let bytes = null;
  try {
    bytes = (await res.buffer()).length;
  } catch {
    bytes = null;
  }
  network.push({ url: url.split("/").pop(), status: res.status(), bytes });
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
// ملاحظة: فيه خانتين بحث في القارئ (الأبواب + الأحاديث) — دي خانة الأحاديث
const searchSelector = '[data-testid="hadith-book-reader"] input[placeholder*="بالمتن"]';
const input = await page.$(searchSelector);
if (input) {
  await page.evaluate(() => (window.__longTasks = []));
  await mark("search-start");
  const s0 = Date.now();
  await input.click();
  await page.keyboard.type(SEARCH, { delay: 80 });
  await new Promise((r) => setTimeout(r, 2500));
  const searchTasks = await readLongTasks();
  result.phases.search = {
    wallMs: Date.now() - s0,
    longTaskCount: searchTasks.length,
    longestMs: round(maxOf(searchTasks)),
    totalMs: round(sumOf(searchTasks)),
  };
  result.searchNumbers = await page.evaluate(() => {
    const reader = document.querySelector('[data-testid="hadith-book-reader"]');
    const text = reader ? reader.textContent || "" : "";
    return (text.match(/حديث رقم [٠-٩\d]+/g) || []).slice(0, 40);
  });
  result.searchValue = await page.$eval(searchSelector, (el) => el.value);
  result.searchApplied = await page.evaluate(
    () => !!document.querySelector('[aria-label="مسح البحث في الكتاب"]')
  );
  result.searchTotalText = await page.evaluate(() => {
    const el = Array.from(
      document.querySelectorAll('[data-testid="hadith-book-reader"] span')
    ).find((n) => (n.textContent || "").includes("عدد الأحاديث المعروضة"));
    return el ? el.parentElement.textContent.trim() : null;
  });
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

result.network = network;
result.totalText = await page.evaluate(() => {
  const el = Array.from(
    document.querySelectorAll('[data-testid="hadith-book-reader"] span')
  ).find((n) => (n.textContent || "").includes("عدد الأحاديث المعروضة"));
  return el ? el.parentElement.textContent.trim() : null;
});
result.marks = await readMarks();
result.hadithsRendered = await page.evaluate(
  () => document.querySelectorAll('[data-testid="hadith-book-reader"] [aria-label="نسخ الحديث"]').length
);

console.log(JSON.stringify(result, null, 2));
await browser.close();
