// قياس تباين حقيقي بالبكسل: بنصوّر الصفحة، وبنقرا لون الخلفية الفعلي تحت كل
// نص من الصورة نفسها (مش من computed style، اللي بيغلط على المتدرجات والصور)،
// وبنحسب النسبة مع لون النص من الـDOM ونطبّق حد WCAG.
import puppeteer from "puppeteer-core";

const BASE = process.env.BASE || "http://127.0.0.1:4173";
const THEMES = (process.env.THEMES || "light,dark").split(",");
const ROUTES = (process.env.ROUTES || "/,/morning,/evening,/duas,/hadith/sahih-al-bukhari,/quran/1-al-fatiha,/tasbih,/qibla,/search,/quiz").split(",");
const WIDTH = Number(process.env.WIDTH || 390);

const browser = await puppeteer.launch({
  executablePath: process.env.CHROME_PATH || "/usr/bin/google-chrome",
  headless: "new",
  args: ["--no-sandbox", "--disable-dev-shm-usage", "--hide-scrollbars"],
});

// صفحة فاضية بتحوّل الـPNG لبيكسلات
const decoder = await browser.newPage();
const sample = async (pngBase64, points) => {
  return decoder.evaluate(async (b64, pts) => {
    const img = new Image();
    img.src = "data:image/png;base64," + b64;
    await img.decode();
    const canvas = document.createElement("canvas");
    canvas.width = img.width;
    canvas.height = img.height;
    const ctx = canvas.getContext("2d");
    ctx.drawImage(img, 0, 0);
    const out = [];
    for (const p of pts) {
      if (p.x < 0 || p.y < 0 || p.x >= img.width || p.y >= img.height) { out.push(null); continue; }
      const d = ctx.getImageData(Math.round(p.x), Math.round(p.y), 1, 1).data;
      out.push([d[0], d[1], d[2], d[3]]);
    }
    return { w: img.width, h: img.height, out };
  }, pngBase64, points);
};

const lum = ([r, g, b]) => {
  const f = (v) => {
    v /= 255;
    return v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
  };
  return 0.2126 * f(r) + 0.7152 * f(g) + 0.0722 * f(b);
};
const ratio = (a, b) => {
  const l1 = lum(a);
  const l2 = lum(b);
  return (Math.max(l1, l2) + 0.05) / (Math.min(l1, l2) + 0.05);
};
const parseColor = (css) => {
  const m = css.match(/rgba?\(([^)]+)\)/);
  if (!m) return null;
  const p = m[1].split(",").map(Number);
  return [p[0], p[1], p[2], p[3] ?? 1];
};

const page = await browser.newPage();
await page.setViewport({ width: WIDTH, height: 1000, deviceScaleFactor: 1, isMobile: WIDTH < 800, hasTouch: WIDTH < 800 });

const failures = [];
for (const theme of THEMES) {
  const initial = await page.evaluateOnNewDocument((value) => {
    localStorage.setItem("theme", value);
  }, theme);
  for (const route of ROUTES) {
    const response = await page.goto(BASE + route, { waitUntil: "networkidle2", timeout: 45000 });
    if (!response?.ok()) throw new Error(route + " HTTP " + response?.status());
    await page.waitForSelector("main h1", { timeout: 10000 });
    await page.addStyleTag({ content: "* { transition: none !important; }" });
    await page.evaluate(() => new Promise(resolve => requestAnimationFrame(() => requestAnimationFrame(resolve))));
    await page.evaluate(() => document.fonts.ready);
    if (await page.evaluate(() => document.documentElement.classList.contains("dark")) !== (theme === "dark")) {
      throw new Error("Theme did not load: " + theme);
    }

    const texts = await page.evaluate(() => {
      const out = [];
      const walker = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT);
      let node;
      while ((node = walker.nextNode())) {
        const el = node.parentElement;
        const text = node.textContent.trim();
        if (!text || !el || el.closest(".sr-only, [aria-hidden=true], :disabled")) continue;
        if (!el.checkVisibility({ opacityProperty: true, visibilityProperty: true })) continue;
        const cs = getComputedStyle(el);
        const range = document.createRange();
        range.selectNodeContents(node);
        for (const rect of range.getClientRects()) {
          const y = Math.floor(rect.top + rect.height / 2);
          if (rect.width < 4 || rect.height < 4 || y < 0 || y >= innerHeight) continue;
          const points = [0.25, 0.5, 0.75]
            .map((fraction) => ({ x: Math.floor(rect.left + fraction * rect.width), y }))
            .filter(({ x }) => el.contains(document.elementFromPoint(x, y)));
          if (!points.length) continue;
          out.push({
            text: text.slice(0, 32), color: cs.color, points,
            fontSize: parseFloat(cs.fontSize), weight: Number(cs.fontWeight),
            main: !!el.closest("main"),
          });
        }
      }
      return out;
    });
    if (!texts.some(t => t.main)) throw new Error("No visible content: " + route);

    // Hide glyphs without moving the text or changing currentColor backgrounds.
    await page.addStyleTag({ content: "* { -webkit-text-fill-color: transparent !important; text-shadow: none !important; }" });
    const shot = await page.screenshot({ encoding: "base64", fullPage: false });
    const sampled = await sample(shot, texts.flatMap(t => t.points));
    let offset = 0;
    for (const t of texts) {
      const fg = parseColor(t.color);
      if (!fg) throw new Error("Unsupported color " + t.color);
      const min = t.fontSize >= 24 || (t.fontSize >= 18.66 && t.weight >= 700) ? 3 : 4.5;
      for (const point of t.points) {
        const bg = sampled.out[offset++];
        if (!bg) throw new Error("Missing pixel at " + JSON.stringify(point));
        const blended = fg.slice(0, 3).map((v, i) => v * fg[3] + bg[i] * (1 - fg[3]));
        const r = ratio(blended, bg);
        if (r < min) {
          failures.push({ theme, route, ratio: Math.round(r * 100) / 100, min, text: t.text, fg: t.color, bg: "rgb(" + bg.slice(0, 3).join(",") + ")" });
        }
      }
    }
  }
  await page.removeScriptToEvaluateOnNewDocument(initial.identifier);
}

await browser.close();

if (!failures.length) {
  console.log(`OK: مفيش نص تحت حد التباين (${THEMES.join("+")} × ${ROUTES.length} مسار على ${WIDTH}px)`);
} else {
  console.log(`FAIL: ${failures.length} نص تحت الحد`);
  const seen = new Set();
  for (const f of failures) {
    const key = `${f.theme}|${f.route}|${f.text}`;
    if (seen.has(key)) continue;
    seen.add(key);
    console.log(`  [${f.theme}] ${f.route} ${f.ratio}<${f.min} «${f.text}» ${f.fg} على ${f.bg}`);
  }
  process.exit(1);
}
