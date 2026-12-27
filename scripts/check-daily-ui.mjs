// Run against the production preview. Exercise the anonymous, offline-data path.
import assert from "node:assert/strict";
import puppeteer from "puppeteer-core";

const base = process.env.BASE || "http://127.0.0.1:4173";
const browser = await puppeteer.launch({
  executablePath: process.env.CHROME_PATH || "/usr/bin/google-chrome",
  args: ["--no-sandbox", "--disable-dev-shm-usage", "--hide-scrollbars"],
});
try {
  const page = await browser.newPage();
  const errors = [];
  page.on("pageerror", error => errors.push(error.message));
  await page.setBypassServiceWorker(true);
  await page.setCacheEnabled(false);
  await page.setRequestInterception(true);
  page.on("request", request => {
    const url = new URL(request.url());
    if (["http:", "https:"].includes(url.protocol) && url.origin !== new URL(base).origin) {
      void request.abort();
    } else {
      void request.continue();
    }
  });
  await page.evaluateOnNewDocument(() => {
    window.geoCalls = 0;
    Object.defineProperty(navigator, "geolocation", {
      value: { getCurrentPosition: (_, reject) => { window.geoCalls++; reject({ code: 1 }); } },
    });
  });
  const visit = async path => {
    const response = await page.goto(base + path, { waitUntil: "domcontentloaded" });
    assert.ok(response?.ok(), path + " HTTP " + response?.status());
    await page.waitForSelector("main h1");
    await page.evaluate(() => document.fonts.ready);
  };
  const checkWidth = async label => {
    const excess = await page.evaluate(async () => {
      document.documentElement.style.fontSize = "200%";
      await document.fonts.ready;
      await new Promise(resolve => requestAnimationFrame(() => requestAnimationFrame(resolve)));
      const { scrollWidth, clientWidth } = document.documentElement;
      return scrollWidth - clientWidth;
    });
    assert.ok(excess <= 0, label + " at 200% text");
  };
  await page.setViewport({ width: 390, height: 844 });
  await visit("/");
  assert.equal(await page.evaluate(() => window.geoCalls), 0);
  assert.ok(await page.$('main a[href="/quran"]'));
  await page.click('.prayer-panel button[aria-label*="موقعي"]');
  await page.waitForSelector('.prayer-panel [role="status"]');
  assert.equal(await page.evaluate(() => window.geoCalls), 1);
  await page.select("#prayer-city", "riyadh");
  await page.click('[aria-controls="daily-prayers"]');
  await page.waitForSelector("#daily-prayers", { visible: true });
  assert.equal(await page.$$eval(".prayer-grid > div", items => items.length), 6);
  await checkWidth("prayer schedule");
  await page.evaluate(() => {
    const now = new Date().toISOString();
    localStorage.setItem("noor-wird-v1", JSON.stringify({
      days: 30, startedAt: now, updatedAt: now,
      position: { surahNumber: 1, englishName: "Al-Fatiha", surahName: "الفاتحة", ayahNumberInSurah: 4 },
    }));
  });
  await visit("/");
  assert.equal(await page.$eval("#prayer-city", el => el.value), "riyadh");
  assert.ok(await page.$('main a[href="/quran/1-al-fatiha#quran-ayah-4"]'));
  await page.setViewport({ width: 1024, height: 768 });
  const menu = 'header button[aria-controls="mobile-nav-drawer"]';
  await page.click(menu);
  await page.waitForSelector('#mobile-nav-drawer[role="dialog"]', { visible: true });
  await page.keyboard.press("Escape");
  await page.waitForSelector("#mobile-nav-drawer", { hidden: true });
  assert.ok(await page.$eval(menu, button => document.activeElement === button));
  await page.setViewport({ width: 390, height: 844 });
  for (const path of ["/morning", "/evening", "/duas", "/quran", "/hadith", "/tasbih", "/quiz", "/auth", "/qibla", "/search", "/search?q=test"]) {
    await visit(path);
    if (path === "/morning" || path === "/evening") {
      await page.waitForSelector('[id^="content-"]');
      const y = await page.$eval('[id^="content-"]', el => el.getBoundingClientRect().top);
      assert.ok(y < 320, path + " first card at " + y);
      await page.click(".reading-tools [aria-expanded]");
      await page.waitForSelector('.reading-tools button[aria-label="تكبير الخط"]', { visible: true });
    }
    if (path === "/qibla" || path.startsWith("/search")) {
      await page.waitForFunction(noindex => {
        const tags = [...document.querySelectorAll('meta[name="robots"]')];
        return tags.length === 1 && tags[0].content.startsWith(noindex ? "noindex" : "index");
      }, {}, path.includes("?"));
    }
    if (path === "/qibla") await page.select("main select", "riyadh");
    await checkWidth(path);
  }
  assert.deepEqual(errors, []);
  console.log("Daily reading, location fallback, saved position, tablet navigation, indexing and text resizing passed.");
} finally {
  await browser.close();
}
