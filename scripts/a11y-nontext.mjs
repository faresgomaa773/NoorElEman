// حاجز WCAG 1.4.11 — المرحلة الأولى: لقطات + manifest.
//
// العيّنة هنا هي عيّنة المدقق (boundary.mjs) حرفيًا: فيوبورت = ارتفاع اللقطة
// (عشان captureBeyondViewport مايعيدش التخطيط فتشاور المستطيلات على مكان غلط)،
// DPR=2، الأربع جهات، والقياس من البكسل في المرحلة التانية (a11y-nontext-report.py).
// الفرق الوحيد: Playwright بدل puppeteer-core، عشان playwright أصلاً تبعية في الريبو.
import { chromium } from "playwright";
import { startServer } from "./serve.mjs";
import fs from "node:fs";

const DIST = process.env.DIST || "dist";
const OUT = process.env.OUTDIR || "/tmp/audit/nontext";
const W = Number(process.env.W || 390);
const MAXTOP = Number(process.env.MAXTOP || 2600);
const ROUTES = (process.env.ROUTES || "/,/quran,/hadith,/duas,/morning,/evening,/tasbih,/qibla,/quiz,/favorites,/profile,/auth,/admin,/search?q=الصلاة").split(",");
const THEMES = (process.env.THEMES || "light,dark").split(",");
const CHROME = process.env.CHROME_PATH || "/usr/bin/google-chrome";
const INJECT = process.env.A11Y_INJECT === "1";

fs.mkdirSync(OUT, { recursive: true });
const { port, close } = await startServer(DIST);
const base = `http://127.0.0.1:${port}`;
const browser = await chromium.launch({ executablePath: CHROME, args: ["--no-sandbox", "--disable-dev-shm-usage", "--disable-gpu", "--lang=ar"] });
const manifest = [];

for (const theme of THEMES) {
  for (const route of ROUTES) {
    const ctx = await browser.newContext({
      viewport: { width: W, height: MAXTOP },
      deviceScaleFactor: 2,
      isMobile: W < 500,
      hasTouch: W < 500,
      colorScheme: theme,
      reducedMotion: "reduce",
      locale: "ar",
    });
    await ctx.addInitScript((t) => {
      try {
        localStorage.setItem("theme", t);
        Object.defineProperty(navigator, "serviceWorker", { get: () => undefined });
      } catch (e) {}
    }, theme);
    const page = await ctx.newPage();
    await page.route("**/*", (r) => {
      const u = r.request().url();
      if (u.startsWith(base) || u.startsWith("data:") || /alquran|everyayah|islamic/.test(u)) return r.continue();
      return r.abort();
    });
    await page.goto(base + route, { waitUntil: "domcontentloaded", timeout: 25000 }).catch(() => {});
    await page.waitForLoadState("networkidle", { timeout: 7000 }).catch(() => {});
    await page.evaluate(() => (document.fonts ? document.fonts.ready : null)).catch(() => {});
    await page.waitForTimeout(1100);
    await page.evaluate(() => window.scrollTo(0, 0));
    await page.waitForTimeout(120);

    if (INJECT) {
      // عنصر مقصود: إطار #8a8a8a على خلفية بيضاء = 2.6:1. الحاجز لازم يمسكه.
      await page.evaluate(() => {
        const b = document.createElement("button");
        b.id = "injected-low-contrast";
        b.textContent = "injected";
        b.style.cssText = "position:fixed;left:8px;top:8px;z-index:99999;background:#cfcbc2;color:#fff;border:1px solid #cfcbc2;padding:10px 18px;font-size:14px";
        document.body.appendChild(b);
      });
    }

    const els = await page.evaluate((maxTop) => {
      // النطاق المتفق عليه: button/input/select/textarea و[role=button]/[role=tab]،
      // و<a> بس لو بيعرّف سطح. li/div/p خارج النطاق دايمًا (رسائل حالة مش عناصر تحكم).
      const sel = 'button,input,select,textarea,[role="button"],[role="tab"],a[href]';
      const out = [];
      const seen = new Set();
      for (const el of document.querySelectorAll(sel)) {
        const r = el.getBoundingClientRect();
        const y = Math.round(r.top + scrollY);
        if (r.width < 20 || r.height < 14 || y < 0 || y + r.height > maxTop) continue;
        const c = getComputedStyle(el);
        if (c.display === "none" || c.visibility === "hidden" || parseFloat(c.opacity) < 0.1) continue;
        const key = `${Math.round(r.left)},${y},${Math.round(r.width)}`;
        if (seen.has(key)) continue;
        seen.add(key);
        // المصيدة 8: عنصر مغطّى (توست/مودال) — نتأكد إن اللي في النقطة هو نفسه.
        const cx = Math.round(r.left + r.width / 2);
        const cy = Math.round(y + r.height / 2);
        const top = document.elementFromPoint(cx - scrollX, cy - scrollY);
        const covered = top ? !(el === top || el.contains(top) || top.contains(el)) : false;
        const bw = {
          t: parseFloat(c.borderTopWidth) || 0,
          r: parseFloat(c.borderRightWidth) || 0,
          b: parseFloat(c.borderBottomWidth) || 0,
          l: parseFloat(c.borderLeftWidth) || 0,
        };
        const borderW = Math.max(bw.t, bw.r, bw.b, bw.l);
        const shadow = c.boxShadow && c.boxShadow !== "none";
        out.push({
          tag: el.tagName.toLowerCase(),
          text: (el.textContent || el.getAttribute("aria-label") || "").replace(/\s+/g, " ").trim().slice(0, 34),
          rect: { x: Math.round(r.left), y, w: Math.round(r.width), h: Math.round(r.height) },
          bg: c.backgroundColor,
          parentBg: el.parentElement ? getComputedStyle(el.parentElement).backgroundColor : "",
          borderW,
          bw,
          hasShadow: !!shadow,
          shadowCss: shadow ? c.boxShadow : "none",
          borderColor: `${c.borderTopColor}|${c.borderRightColor}|${c.borderBottomColor}|${c.borderLeftColor}`,
          borderStyle: c.borderTopStyle,
          outline: `${c.outlineStyle} ${c.outlineWidth} ${c.outlineColor}`,
          covered,
          isLink: el.tagName === "A" && borderW === 0 && !shadow && c.backgroundColor === "rgba(0, 0, 0, 0)",
        });
      }
      return out;
    }, MAXTOP);

    const name = `${(route.replace(/\W/g, "") || "root")}-${theme}-${W}`;
    await page.screenshot({ path: `${OUT}/${name}.png` });
    manifest.push({ name, route, theme, width: W, els });
    console.log(name, "interactive", els.length);
    await ctx.close();
  }
}

fs.writeFileSync(`${OUT}/manifest.json`, JSON.stringify(manifest, null, 1));
await browser.close();
await close();
