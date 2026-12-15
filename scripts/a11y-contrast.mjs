// فحص تباين آلي: axe-core لكل الصفحات، وزائد قياس التدرجات اللي axe بيتخطاها.
// axe بيسيب أي نص فوق تدرج أو صورة في "incomplete" — يعني بيبقى أخضر وهو مش شايفها.
// عشان كده بنحسب خلفية كل عنصر نص من سلسلة الآباء (لون سادة + كل ألوان التدرج)
// وبناخد أسوأ نسبة، وبنفشل تحت 4.5 (أو 3 للنص الكبير).
// والحاجز بيتأكد إن الوضع الليلي اتطبق فعلًا (كلاس html.dark + خلفية مختلفة) قبل الفحص.
import { chromium } from "playwright";
import { AxeBuilder } from "@axe-core/playwright";
import { mkdirSync, writeFileSync, existsSync } from "node:fs";
import { execSync } from "node:child_process";

const BASE = process.env.A11Y_BASE_URL ?? "http://localhost:3000";
const ROUTES = (
  process.env.A11Y_ROUTES ??
  [
    "/", "/search",
    "/quran", "/quran/1-al-fatiha", "/quran/2-al-baqara", "/quran/18-al-kahf", "/quran/36-ya-sin",
    "/hadith", "/hadith/sahih-al-bukhari", "/hadith/sahih-muslim",
    "/duas", "/duas/quranic-duas", "/duas/prophetic-duas",
    "/morning", "/evening", "/tasbih", "/qibla", "/favorites", "/quiz", "/profile",
    "/auth", "/admin",
  ].join(",")
).split(",");
const MODES = (process.env.A11Y_MODES ?? "light,dark").split(",");
const WIDTHS = (process.env.A11Y_WIDTHS ?? "390,1280").split(",").map(Number);
// في CI بنستخدم كروم Playwright، ومحليًا كروم الجهاز لو موجود
const CHROME = process.env.CHROME_PATH ?? (existsSync("/usr/bin/google-chrome") ? "/usr/bin/google-chrome" : undefined);
const REPORT = process.env.A11Y_REPORT ?? "ci-results/a11y.md";
// بصمة التشغيل: من غيرها ملف بنتيجة متطابقة مابيتغيرش فمحدش يعرف إذا الفحص
// اشتغل أصلًا. الكوميت والوقت بيخلّوا كل تشغيل يكتب كوميت جديد.
const STAMP_SHA = process.env.GITHUB_SHA || execSync("git rev-parse HEAD").toString().trim();
const STAMP_TIME = new Date().toISOString().replace("T", " ").slice(0, 16) + " UTC";


const srgb = (v) => {
  const c = v / 255;
  return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
};
const lum = ([r, g, b]) => 0.2126 * srgb(r) + 0.7152 * srgb(g) + 0.0722 * srgb(b);
const ratio = (a, b) => {
  const la = lum(a), lb = lum(b);
  return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
};
const over = (fg, bg) => {
  const a = fg[3] ?? 1;
  return [
    Math.round(fg[0] * a + bg[0] * (1 - a)),
    Math.round(fg[1] * a + bg[1] * (1 - a)),
    Math.round(fg[2] * a + bg[2] * (1 - a)),
  ];
};
const hex = (c) => "#" + c.slice(0, 3).map((v) => v.toString(16).padStart(2, "0")).join("");

// بيتجري جوه الصفحة: بيرجّع لكل عقدة نص لونها وخلفياتها المحتملة
const measure = () => {
  const over = (fg, bg) => {
    const a = fg[3] ?? 1;
    return [
      Math.round(fg[0] * a + bg[0] * (1 - a)),
      Math.round(fg[1] * a + bg[1] * (1 - a)),
      Math.round(fg[2] * a + bg[2] * (1 - a)),
    ];
  };
  const cv = document.createElement("canvas");
  cv.width = cv.height = 1;
  const ctx = cv.getContext("2d");
  const toRgba = (css) => {
    ctx.clearRect(0, 0, 1, 1);
    ctx.fillStyle = "#000";
    ctx.fillStyle = css;
    ctx.fillRect(0, 0, 1, 1);
    const d = ctx.getImageData(0, 0, 1, 1).data;
    return [d[0], d[1], d[2], d[3] / 255];
  };
  const COLOR_RE = /(rgba?\([^)]*\)|hsla?\([^)]*\)|oklch\([^)]*\)|oklab\([^)]*\)|lab\([^)]*\)|lch\([^)]*\)|color\([^)]*\)|#[0-9a-fA-F]{3,8})/g;
  const stopsOf = (bgImage) => {
    if (!bgImage || bgImage === "none") return { stops: [], unknown: false };
    if (bgImage.includes("url(")) return { stops: [], unknown: true };
    const found = bgImage.match(COLOR_RE) ?? [];
    if (!found.length) return { stops: [], unknown: true };
    return { stops: found.map(toRgba), unknown: false };
  };

  const out = [];
  for (const el of document.querySelectorAll("body *")) {
    const ownText = [...el.childNodes]
      .filter((n) => n.nodeType === 3)
      .map((n) => n.textContent.trim())
      .join(" ")
      .trim();
    if (!ownText) continue;
    const cs = getComputedStyle(el);
    if (cs.visibility === "hidden" || cs.display === "none") continue;
    // العناصر المخفية جوه قائمة/دروار مقفول مالهاش مكان على الشاشة — مش بنقيسها
    const box = el.getBoundingClientRect();
    if (box.width < 1 || box.height < 1) continue;
    if (typeof el.checkVisibility === "function" && !el.checkVisibility({ checkOpacity: true, checkVisibilityCSS: true })) continue;
    // عناصر الأزرار المعطّلة معفاة من WCAG 1.4.3
    if (el.closest('button:disabled, [disabled], [aria-disabled="true"]')) continue;
    let alpha = 1;
    for (let p = el; p; p = p.parentElement) alpha *= +getComputedStyle(p).opacity;
    const col = toRgba(cs.color);
    const textAlpha = col[3] * alpha;
    if (textAlpha === 0) continue;

    // سلسلة الآباء من الجذر للعنصر، وبنبني كل الخلفيات المحتملة
    const chain = [];
    for (let p = el; p; p = p.parentElement) chain.push(p);
    chain.reverse();
    let base = [[255, 255, 255]];
    let unknown = false;
    for (const node of chain) {
      const ncs = getComputedStyle(node);
      const nodeAlpha = +ncs.opacity;
      const bgc = toRgba(ncs.backgroundColor);
      const { stops, unknown: u } = stopsOf(ncs.backgroundImage);
      if (u) unknown = true;
      // اللون السادة بيتحسب الأول (تحت التدرج)، وبعده ألوان التدرج فوقه
      let layer = base;
      if (bgc[3] > 0) {
        layer = base.map((b) => over([bgc[0], bgc[1], bgc[2], bgc[3] * nodeAlpha], b));
      }
      if (stops.length) {
        const out = [];
        for (const b of layer) for (const st of stops) out.push(over([st[0], st[1], st[2], (st[3] ?? 1) * nodeAlpha], b));
        base = out.slice(0, 24);
      } else {
        base = layer;
      }
    }

    const info = [];
    for (const node of chain) {
      const ncs2 = getComputedStyle(node);
      const bgi2 = ncs2.backgroundImage;
      const bgc2 = ncs2.backgroundColor;
      if ((bgi2 && bgi2 !== "none") || (bgc2 && bgc2 !== "rgba(0, 0, 0, 0)")) {
        info.push(`${node.tagName.toLowerCase()}.${(node.className?.toString?.() ?? "").split(" ").slice(0, 2).join(".")} bg=${bgc2}${bgi2 && bgi2 !== "none" ? " img=" + bgi2.slice(0, 90) : ""}`);
      }
    }
    const large = parseFloat(cs.fontSize) >= 24 || (parseFloat(cs.fontSize) >= 18.66 && (+cs.fontWeight || 400) >= 700);
    out.push({
      text: ownText.slice(0, 45),
      cls: (el.className?.toString?.() ?? "").slice(0, 70),
      color: [col[0], col[1], col[2], textAlpha],
      fontSize: parseFloat(cs.fontSize),
      weight: +cs.fontWeight || 400,
      large,
      backgrounds: base.slice(0, 24),
      info: info.join(" | ").slice(0, 260),
      unknown,
    });
  }
  return out;
};

const browser = await chromium.launch({ ...(CHROME ? { executablePath: CHROME } : {}), args: ["--no-sandbox"] });
const rows = [];
const backgrounds = new Map();
const unmeasured = [];

for (const width of WIDTHS) {
  for (const mode of MODES) {
    const context = await browser.newContext({
      viewport: { width, height: 900 },
      colorScheme: mode,
      reducedMotion: "reduce",
    });
    const page = await context.newPage();
    for (const route of ROUTES) {
      await page.goto(`${BASE}${route}`, { waitUntil: "load", timeout: 60000 });
      await page.waitForTimeout(1200);
      const applied = await page.evaluate(() => ({
        dark: document.documentElement.classList.contains("dark"),
        scheme: window.matchMedia("(prefers-color-scheme: dark)").matches,
        bg: getComputedStyle(document.body).backgroundColor,
      }));
      if (mode === "dark" && !applied.dark) {
        rows.push({ route, width, mode, nodes: 1, details: [{
          target: "html.dark",
          summary: `الوضع الليلي مش متطبق (scheme=${applied.scheme}، الخلفية ${applied.bg})`,
        }] });
        continue;
      }
      const key = `${route}@${width}`;
      if (mode === "light") backgrounds.set(key, applied);
      else {
        const light = backgrounds.get(key);
        if (light && light.bg === applied.bg) {
          rows.push({ route, width, mode, nodes: 1, details: [{
            target: "html.dark",
            summary: `الخلفية زي النهاري بالظبط (${applied.bg}) — الوضع الليلي مش متطبق`,
          }] });
          continue;
        }
      }

      const details = [];
      const results = await new AxeBuilder({ page }).withTags(["wcag2aa", "wcag21aa"]).analyze();
      for (const v of results.violations.filter((x) => x.id === "color-contrast")) {
        for (const n of v.nodes) {
          details.push({
            target: n.target.join(" "),
            summary: (n.failureSummary ?? "").replace(/\s+/g, " "),
            source: "axe",
          });
        }
      }

      const measured = await page.evaluate(measure);
      for (const m of measured) {
        if (m.unknown) {
          unmeasured.push(`${route} · ${width}px · ${mode}: "${m.text}"`);
          continue;
        }
        let worst = null;
        for (const bg of m.backgrounds) {
          const fg = over(m.color, bg);
          const cr = ratio(fg, bg);
          if (!worst || cr < worst.cr) worst = { cr, fg: hex(fg), bg: hex(bg) };
        }
        if (!worst) continue;
        const need = m.large ? 3 : 4.5;
        if (worst.cr < need) {
          details.push({
            target: `"${m.text}"${m.cls ? " ." + m.cls.split(" ").slice(0, 2).join(".") : ""}`,
            summary: `تباين ${worst.cr.toFixed(2)} (المطلوب ${need}) — نص ${worst.fg} على خلفية ${worst.bg}، خط ${m.fontSize}px/${m.weight} — ${m.info}`,
            source: "gradient",
          });
        }
      }
      rows.push({ route, width, mode, nodes: details.length, details });
    }
    await context.close();
  }
}

await browser.close();

const failing = rows.filter((r) => (r.nodes ?? 0) > 0);
const total = rows.reduce((sum, r) => sum + (r.nodes ?? 0), 0);

const lines = [
  "# نتيجة فحص التباين",
  "",
  `- الصفحات: ${ROUTES.length} · الأوضاع: ${MODES.length} · العروض: ${WIDTHS.length}`,
  `- إجمالي الفحوصات: ${rows.length}`,
  `- فحوصات فيها انتهاكات: ${failing.length}`,
  `- إجمالي العقد النصية المخالفة: ${total}`,
  "- الطريقة: axe-core (wcag2aa/wcag21aa) + حساب أسوأ لون خلفية من سلسلة الآباء والتدرجات",
  "- الوضع الليلي: اتأكد على كل صفحة (كلاس html.dark + خلفية مختلفة عن النهاري)",
  "",
];
if (failing.length === 0) lines.push("مفيش انتهاكات تباين.");
else {
  lines.push("## الانتهاكات");
  for (const row of failing) {
    lines.push(`### ${row.route} · ${row.width}px · ${row.mode}`);
    for (const d of row.details ?? []) lines.push(`- ${d.target} — ${d.summary}`);
    lines.push("");
  }
}
if (unmeasured.length) {
  lines.push("## عناصر خلفيتها صورة (مش مقاسة آليًا)");
  lines.push(...unmeasured.slice(0, 40).map((u) => `- ${u}`));
}

mkdirSync("ci-results", { recursive: true });
const stamped = [lines[0], "", `- الكوميت: ${STAMP_SHA}`, `- وقت التشغيل: ${STAMP_TIME}`, ...lines.slice(1)];
writeFileSync(REPORT, stamped.join("\n") + "\n", "utf8");
console.log(lines.slice(0, 8).join("\n"));
if (failing.length > 0) {
  console.error(`فشل: ${failing.length} فحص فيه انتهاكات تباين`);
  process.exit(1);
}
