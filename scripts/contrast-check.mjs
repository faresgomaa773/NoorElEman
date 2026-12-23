// قياس تباين حقيقي بالبكسل: بنصوّر الصفحة، وبنقرا لون الخلفية الفعلي تحت كل
// نص من الصورة نفسها (مش من computed style، اللي بيغلط على المتدرجات والصور)،
// وبنحسب النسبة مع لون النص من الـDOM ونطبّق حد WCAG.
import puppeteer from "puppeteer-core";

const BASE = process.env.BASE || "http://127.0.0.1:4173";
const THEMES = (process.env.THEMES || "light,dark").split(",");
const ROUTES = (process.env.ROUTES || "/,/morning,/evening,/duas,/hadith/sahih-al-bukhari,/quran/1-al-fatiha,/tasbih,/qibla,/search,/quiz").split(",");
const WIDTH = Number(process.env.WIDTH || 390);

const browser = await puppeteer.launch({
  executablePath: "/usr/bin/google-chrome",
  headless: "new",
  args: ["--no-sandbox", "--disable-dev-shm-usage"],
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
  await page.evaluateOnNewDocument((t) => {
    try { localStorage.setItem("theme", t); } catch {}
  }, theme);

  for (const route of ROUTES) {
    await page.goto(BASE + route, { waitUntil: "networkidle2", timeout: 45000 }).catch(() => {});
    await new Promise((r) => setTimeout(r, 900));

    const texts = await page.evaluate(() => {
      const out = [];
      const walker = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT);
      let node;
      while ((node = walker.nextNode())) {
        const text = (node.textContent || "").trim();
        if (text.length < 2) continue;
        const el = node.parentElement;
        if (!el) continue;
        const cs = getComputedStyle(el);
        if (cs.visibility === "hidden" || cs.display === "none" || Number(cs.opacity) === 0) continue;
        const range = document.createRange();
        range.selectNodeContents(node);
        const rect = range.getBoundingClientRect();
        if (rect.width < 4 || rect.height < 4) continue;
        // عنصر مخفي (زي روابط الديسكتوب على الموبايل) صندوقه صفر — مش مرئي أصلًا
        const box = el.getBoundingClientRect();
        if (box.width < 4 || box.height < 4) continue;
        if (rect.bottom < 0 || rect.top > window.innerHeight) continue;
        // خلفية صلبة (alpha ≥0.9) من الـDOM: أدق للشارات الصغيرة اللي نقطة
        // القياس حوالينها بتقع على العنصر اللي تحتها. المتدرجات شفافة فبترجع للبكسل.
        let ownBg = null;
        let anc = el;
        for (let i = 0; i < 4 && anc; i++) {
          const ancStyle = getComputedStyle(anc);
          if (ancStyle.backgroundImage && ancStyle.backgroundImage !== "none") { ownBg = null; break; }
          const b = ancStyle.backgroundColor;
          const m = b && b.match(/rgba?\(([^)]+)\)/);
          if (m) {
            const parts = m[1].split(",").map(Number);
            if ((parts[3] ?? 1) >= 0.9) { ownBg = [parts[0], parts[1], parts[2]]; break; }
          }
          anc = anc.parentElement;
        }
        out.push({
          text: text.slice(0, 32),
          color: cs.color,
          ownBg,
          fontSize: parseFloat(cs.fontSize),
          weight: Number(cs.fontWeight),
          rect: { x: rect.left, y: rect.top, w: rect.width, h: rect.height },
        });
      }
      return out.slice(0, 220);
    });

    const shot = await page.screenshot({ encoding: "base64", fullPage: false });

    // ٥ نقاط حوالين النص، وبناخد اللون الأكثر تكرارًا — نقطة واحدة ممكن تقع
    // على عنصر مجاور (زرار أو حدود) فتعطي قراءة غلط.
    const points = [];
    for (const t of texts) {
      const cy = t.rect.y + t.rect.h / 2;
      const right = t.rect.x + t.rect.w + 6;
      const left = t.rect.x - 6;
      const x = right + 6 < WIDTH ? right : left;
      // فوق وتحت سطر النص (٦px) — جوه الصندوق ممكن تقع على حرف فتعطي لون النص نفسه
      points.push(
        { x: t.rect.x + 2, y: t.rect.y - 6 },
        { x: t.rect.x + t.rect.w - 2, y: t.rect.y - 6 },
        { x: t.rect.x + 2, y: t.rect.y + t.rect.h + 6 },
        { x: t.rect.x + t.rect.w - 2, y: t.rect.y + t.rect.h + 6 },
        { x, y: cy },
      );
    }

    const sampled = await sample(shot, points);
    texts.forEach((t, i) => {
      if (t.ownBg) {
        const fg0 = parseColor(t.color);
        if (!fg0 || fg0[3] < 0.5) return;
        const r0 = ratio([fg0[0], fg0[1], fg0[2]], t.ownBg);
        const large0 = t.fontSize >= 24 || (t.fontSize >= 18.66 && t.weight >= 700);
        const min0 = large0 ? 3 : 4.5;
        if (r0 < min0) failures.push({ theme, route, ratio: Math.round(r0 * 100) / 100, min: min0, text: t.text, fg: t.color, bg: `rgb(${t.ownBg.join(",")})` });
        return;
      }
      const candidates = sampled.out.slice(i * 5, i * 5 + 5).filter(Boolean);
      if (!candidates.length) return;
      const counts = new Map();
      for (const c of candidates) {
        const key = `${c[0]},${c[1]},${c[2]}`;
        counts.set(key, (counts.get(key) ?? 0) + 1);
      }
      const best = [...counts.entries()].sort((a, b) => b[1] - a[1])[0][0].split(",").map(Number);
      const bg = [best[0], best[1], best[2], 255];
      const fg = parseColor(t.color);
      if (!fg || fg[3] < 0.5) return;
      const r = ratio([fg[0], fg[1], fg[2]], [bg[0], bg[1], bg[2]]);
      const large = t.fontSize >= 24 || (t.fontSize >= 18.66 && t.weight >= 700);
      const min = large ? 3 : 4.5;
      if (r < min) {
        failures.push({ theme, route, ratio: Math.round(r * 100) / 100, min, text: t.text, fg: t.color, bg: `rgb(${bg[0]},${bg[1]},${bg[2]})` });
      }
    });
  }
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
