// بيفشل لو أي كلاس utility مكتوب في المصدر مش موجود في الـCSS المبني.
// ده باج تايلوند صامت: كلاس غلط أو توكن مش مربوط = صفر ستايل، ومحدش بياخد باله.
// لازم يشتغل بعد `npm run build` (بيقرا dist).
import { readFileSync, readdirSync, existsSync, mkdirSync, writeFileSync } from "node:fs";
import { execSync } from "node:child_process";
import { join } from "node:path";

const CSS_DIR = "dist/assets";
if (!existsSync(CSS_DIR)) {
  console.error("مفيش dist — شغّل npm run build الأول");
  process.exit(2);
}
let css = readdirSync(CSS_DIR)
  .filter((f) => f.endsWith(".css"))
  .map((f) => readFileSync(join(CSS_DIR, f), "utf8"))
  .join("\n");
if (existsSync("dist/index.html")) css += readFileSync("dist/index.html", "utf8");

// كل عائلات utilities اللي بتولّد CSS فعليًا — عشان أي كلاس ميت يبان
const PREFIXES = [
  "bg-", "text-", "ring-", "border-", "fill-", "stroke-", "from-", "to-", "via-",
  "shadow-", "outline-", "divide-", "placeholder-", "decoration-", "accent-", "caret-",
  "p-", "px-", "py-", "pt-", "pb-", "pl-", "pr-", "ps-", "pe-", "m-", "mx-", "my-",
  "mt-", "mb-", "ml-", "mr-", "ms-", "me-", "gap-", "gap-x-", "gap-y-", "space-x-", "space-y-",
  "w-", "h-", "min-w-", "min-h-", "max-w-", "max-h-", "size-",
  "flex-", "grid-", "col-", "row-", "order-", "basis-", "grow-", "shrink-",
  "rounded-", "opacity-", "z-", "inset-", "top-", "bottom-", "left-", "right-", "start-", "end-",
  "translate-", "scale-", "rotate-", "skew-", "origin-", "duration-", "delay-", "ease-",
  "font-", "leading-", "tracking-", "indent-", "align-", "whitespace-", "break-", "truncate",
  "line-clamp-", "aspect-", "object-", "overflow-", "overscroll-", "cursor-", "select-",
  "pointer-events-", "resize", "scroll-", "snap-", "touch-", "will-change-", "transition",
  "animate-", "backdrop-", "blur-", "brightness-", "contrast-", "drop-shadow-", "grayscale",
  "invert", "saturate-", "sepia", "filter-", "sr-only", "not-sr-only", "list-", "table-",
  "columns-", "float-", "clear-", "isolate", "mix-blend-", "appearance-",
];
const escapeSel = (t) => t.replace(/([^a-zA-Z0-9_-])/g, "\\$1");

const files = [];
const walk = (dir) => {
  for (const e of readdirSync(dir, { withFileTypes: true })) {
    const p = join(dir, e.name);
    if (e.isDirectory()) walk(p);
    else if (/\.(tsx?|jsx?|html)$/.test(e.name)) {
      if (/\/test\//.test(p) || /\.test\./.test(p)) continue; // ملفات الاختبار فيها نصوص مش كلاسات
      files.push(p);
    }
  }
};
walk("src");
if (existsSync("index.html")) files.push("index.html");

const seen = new Map();
for (const f of files) {
  const lines = readFileSync(f, "utf8").split("\n");
  lines.forEach((line, i) => {
    for (const m of line.matchAll(/"([^"\n]*)"|'([^'\n]*)'|`([^`\n]*)`/g)) {
      const str = m[1] ?? m[2] ?? m[3] ?? "";
      if (!str || /[$?&{}@=]/.test(str)) continue;
      for (const raw of str.split(/\s+/)) {
        const tok = raw.trim();
        if (!tok || tok.length < 3) continue;
        const base = tok.replace(/^(?:[a-z0-9-]+:)+/, "").replace(/^!/, "");
        const isUtil =
          PREFIXES.some((p) => base.startsWith(p)) ||
          /^(flex|grid|block|inline|hidden|contents|static|fixed|absolute|relative|sticky|italic|underline|uppercase|lowercase|capitalize|visible|invisible|antialiased|transform|uppercase)$/.test(base);
        if (!isUtil) continue;
        if (!/^[a-z0-9./[\]%()#,_-]+$/i.test(base)) continue;
        if (!seen.has(tok)) seen.set(tok, `${f}:${i + 1}`);
      }
    }
  });
}

const dead = [];
for (const [tok, where] of seen) {
  if (!css.includes(escapeSel(tok))) dead.push([tok, where]);
}

mkdirSync("ci-results", { recursive: true });
const stampSha = process.env.GITHUB_SHA || execSync("git rev-parse HEAD").toString().trim();
const stampTime = new Date().toISOString().replace("T", " ").slice(0, 16) + " UTC";
writeFileSync(
  "ci-results/classcheck.md",
  `# فحص كلاسات تايلوند\n\n- الكوميت: ${stampSha}\n- وقت التشغيل: ${stampTime}\n\n- توكنات مفحوصة: ${seen.size}\n- كلاسات ميتة: ${dead.length}\n`,
  "utf8",
);
console.log(`توكنات مفحوصة: ${seen.size}`);
if (!dead.length) {
  console.log("صفر كلاس ميت.");
  process.exit(0);
}
console.error(`كلاسات ميتة: ${dead.length}`);
for (const [tok, where] of dead.sort()) console.error(`- ${tok}  (${where})`);
process.exit(1);
