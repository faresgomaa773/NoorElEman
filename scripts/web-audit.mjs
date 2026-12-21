// جولة مشاكل الموقع: بتفتح كل مسار حقيقي على أحجام شاشة مختلفة ووضعين،
// بتصوّر سكرين شوت، وبتقيس بالـDOM: تجاوز أفقي، نص مقصوص، أهداف لمس صغيرة،
// عناصر بتخرج بره الشاشة، وصور من غير alt.
import puppeteer from "puppeteer-core";
import { mkdirSync, writeFileSync, appendFileSync } from "node:fs";
import { join } from "node:path";

const BASE = "https://nooreleman.site";
const OUT = "/downloads/web-audit";
mkdirSync(OUT, { recursive: true });

const ROUTES = [
  ["/", "home"],
  ["/search", "search"],
  ["/morning", "morning"],
  ["/evening", "evening"],
  ["/duas", "duas"],
  ["/duas/quranic-duas", "duas-quranic"],
  ["/hadith", "hadith"],
  ["/hadith/sahih-al-bukhari", "hadith-bukhari"],
  ["/quran", "quran"],
  ["/quran/1-al-fatiha", "quran-fatiha"],
  ["/tasbih", "tasbih"],
  ["/qibla", "qibla"],
  ["/quiz", "quiz"],
  ["/favorites", "favorites"],
];

const VIEWPORTS = {
  "390": { width: 390, height: 844, deviceScaleFactor: 2, isMobile: true, hasTouch: true },
  "768": { width: 768, height: 1024, deviceScaleFactor: 1.5, isMobile: true, hasTouch: true },
  "1280": { width: 1280, height: 900, deviceScaleFactor: 1, isMobile: false, hasTouch: false },
};

const size = process.argv[2]; // 390 | 768 | 1280
const theme = process.argv[3]; // light | dark
if (!VIEWPORTS[size]) throw new Error("حجم غلط: " + size);

const AUDIT_FN = () => {
  const vw = window.innerWidth;
  const docW = document.documentElement.scrollWidth;
  const problems = [];

  const label = (el) => {
    const text = (el.innerText || el.textContent || "").trim().replace(/\s+/g, " ").slice(0, 60);
    return `${el.tagName.toLowerCase()}${el.id ? "#" + el.id : ""}${text ? ` «${text}»` : ""}`;
  };

  const isVisible = (el) => {
    const cs = getComputedStyle(el);
    if (cs.display === "none" || cs.visibility === "hidden" || Number(cs.opacity) === 0) return false;
    const r = el.getBoundingClientRect();
    return r.width > 0 && r.height > 0;
  };

  // 1. تجاوز أفقي
  if (docW > vw + 1) {
    problems.push({ type: "overflow", detail: `الصفحة أعرض من الشاشة: ${docW}px مقابل ${vw}px` });
  }

  // 2. عناصر بتخرج بره الشاشة أفقيًا
  const offscreen = [];
  for (const el of document.querySelectorAll("body *")) {
    if (!isVisible(el)) continue;
    const r = el.getBoundingClientRect();
    if (r.width === 0) continue;
    if (r.right > vw + 2 || r.left < -2) {
      // بنتجاهل العناصر اللي جوا حاوية scroll أفقية مقصودة
      let parent = el.parentElement;
      let inScroller = false;
      while (parent) {
        const cs = getComputedStyle(parent);
        if (/(auto|scroll)/.test(cs.overflowX) && parent.scrollWidth > parent.clientWidth) {
          inScroller = true;
          break;
        }
        parent = parent.parentElement;
      }
      if (!inScroller) offscreen.push({ el: label(el), left: Math.round(r.left), right: Math.round(r.right) });
    }
  }
  if (offscreen.length) {
    problems.push({
      type: "offscreen",
      detail: `${offscreen.length} عنصر خارج الشاشة`,
      items: offscreen.slice(0, 8),
    });
  }

  // 3. نص مقصوص أفقيًا (scrollWidth > clientWidth)
  const clipped = [];
  for (const el of document.querySelectorAll("h1,h2,h3,h4,p,span,a,button,li,label,strong")) {
    if (!isVisible(el)) continue;
    const cs = getComputedStyle(el);
    if (cs.overflowX === "visible" && cs.textOverflow !== "ellipsis" && cs.whiteSpace !== "nowrap") continue;
    if (el.clientWidth <= 2) continue; // sr-only: عرض 1px مقصود
    if (el.scrollWidth > el.clientWidth + 2 && el.clientWidth > 0) {
      clipped.push({
        el: label(el),
        scrollWidth: el.scrollWidth,
        clientWidth: el.clientWidth,
        overflowX: cs.overflowX,
        textOverflow: cs.textOverflow,
        whiteSpace: cs.whiteSpace,
      });
    }
  }
  if (clipped.length) {
    problems.push({ type: "clipped", detail: `${clipped.length} نص مقصوص`, items: clipped.slice(0, 8) });
  }

  // 4. أهداف لمس أصغر من 44×44
  const small = [];
  for (const el of document.querySelectorAll("a,button,[role=button],input,select,textarea")) {
    if (!isVisible(el)) continue;
    const r = el.getBoundingClientRect();
    if (r.width === 0 || r.height === 0) continue;
    if (r.height < 44 || r.width < 44) {
      small.push({ el: label(el), w: Math.round(r.width), h: Math.round(r.height) });
    }
  }
  if (small.length) {
    problems.push({ type: "touch", detail: `${small.length} هدف لمس أصغر من 44×44`, items: small.slice(0, 8) });
  }

  // 5. صور من غير alt
  const noAlt = [...document.querySelectorAll("img")].filter(
    (img) => isVisible(img) && !img.getAttribute("alt") && !img.getAttribute("aria-hidden")
  );
  if (noAlt.length) {
    problems.push({ type: "img-alt", detail: `${noAlt.length} صورة من غير alt`, items: noAlt.slice(0, 5).map((i) => i.currentSrc || i.src) });
  }

  return { docWidth: docW, viewport: vw, problems };
};

const browser = await puppeteer.launch({
  executablePath: "/usr/bin/google-chrome",
  headless: "new",
  args: ["--no-sandbox", "--disable-dev-shm-usage", "--font-render-hinting=none", "--lang=ar"],
});

const page = await browser.newPage();
await page.setViewport(VIEWPORTS[size]);
await page.emulateMediaFeatures([{ name: "prefers-color-scheme", value: theme }]);
await page.setExtraHTTPHeaders({ "Accept-Language": "ar,en;q=0.9" });

const results = [];
for (const [route, name] of ROUTES) {
  const file = join(OUT, `${size}-${theme}-${name}.png`);
  try {
    const res = await page.goto(`${BASE}${route}`, { waitUntil: "networkidle2", timeout: 45000 });
    await new Promise((r) => setTimeout(r, 1200));
    const audit = await page.evaluate(AUDIT_FN);
    await page.screenshot({ path: file, fullPage: false });
    results.push({ route, name, status: res.status(), file, ...audit });
    const summary = audit.problems.map((p) => `${p.type}:${p.detail}`).join(" | ") || "نظيف";
    console.log(`${size}-${theme} ${route} → ${res.status()} | ${summary}`);
  } catch (error) {
    results.push({ route, name, error: String(error).slice(0, 200) });
    console.log(`${size}-${theme} ${route} → ERROR ${String(error).slice(0, 120)}`);
  }
}

writeFileSync(join(OUT, `audit-${size}-${theme}.json`), JSON.stringify(results, null, 2), "utf8");
appendFileSync(join(OUT, "run.log"), `${size}-${theme} done: ${results.length} routes\n`);
await browser.close();
