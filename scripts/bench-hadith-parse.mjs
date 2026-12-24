#!/usr/bin/env node
/**
 * قياس توقّف الـmain thread في قراءة كتاب حديث كامل.
 *
 * بيقيس حاجتين على نفس الملف اللي القارئ بينزّله من jsDelivr:
 *   ١) `JSON.parse` لوحده.
 *   ٢) `parseCompleteBookResponse` (تحويل الرد لأقسام وأحاديث).
 *
 * الرقمين دول هما اللي بيجمّدوا الشاشة، لأنهم بيشتغلوا على الـmain thread.
 * بعد نقل التحويل لـWeb Worker المفروض الجزء ده كله يبقى صفر على الـmain.
 *
 * التشغيل: node scripts/bench-hadith-parse.mjs [edition]
 * محتاج شبكة أول مرة؛ بعد كده بيقرا الملف من /tmp.
 */
import { execFileSync } from "node:child_process";
import { existsSync, readFileSync, rmSync, writeFileSync } from "node:fs";

const edition = process.argv[2] ?? "bukhari";
const cachePath = `/tmp/hadith-${edition}.min.json`;
const url = `https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/${edition}.min.json`;

if (!existsSync(cachePath)) {
  const res = await fetch(url);
  if (!res.ok) throw new Error(`fetch ${res.status}`);
  writeFileSync(cachePath, Buffer.from(await res.arrayBuffer()));
}

const text = readFileSync(cachePath, "utf8");
const bytes = Buffer.byteLength(text);
console.log(`الكتاب: ${edition} — ${(bytes / 1024 / 1024).toFixed(2)} ميجا`);

// JSON.parse لوحده، ٣ مرات وناخد الأقصى
let parseMax = 0;
let parsed = null;
for (let i = 0; i < 3; i++) {
  const t0 = performance.now();
  parsed = JSON.parse(text);
  parseMax = Math.max(parseMax, performance.now() - t0);
}
console.log(`JSON.parse: أطول ${parseMax.toFixed(1)} مللي (${parsed.hadiths.length} حديث)`);

// التحويل عبر vite-node عشان الملف TypeScript
const tmp = new URL("./.bench-hadith-parse.ts", import.meta.url);
writeFileSync(
  tmp,
  `import { parseCompleteBookResponse } from "../src/lib/hadithBook";
import { HADITH_BOOKS } from "../src/data/hadithData";
import { readFileSync } from "node:fs";
const raw = JSON.parse(readFileSync(${JSON.stringify(cachePath)}, "utf8"));
const book = HADITH_BOOKS.find((b) => b.edition === ${JSON.stringify(edition)});
if (!book) throw new Error("book not found");
let worst = 0;
let last = null;
for (let i = 0; i < 3; i++) {
  const t0 = performance.now();
  last = parseCompleteBookResponse(book, raw);
  worst = Math.max(worst, performance.now() - t0);
}
console.log("parseCompleteBookResponse: أطول " + worst.toFixed(1) + " مللي (" + last.hadiths.length + " حديث، " + last.sections.length + " باب)");
// الـmain thread بعد نقل التحويل لعامل: بيدفع بس استقبال النتيجة (structured clone)
let cloneWorst = 0;
for (let i = 0; i < 3; i++) {
  const t0 = performance.now();
  structuredClone(last);
  cloneWorst = Math.max(cloneWorst, performance.now() - t0);
}
console.log("استقبال النتيجة على الـmain thread (structuredClone): أطول " + cloneWorst.toFixed(1) + " مللي");
// البديل: العامل يحتفظ بالكتاب ويرجّع صفحة واحدة بس (٣٠ حديث) + الأقسام
const pageOnly = { sections: last.sections, hadiths: last.hadiths.slice(0, 30) };
let pageWorst = 0;
for (let i = 0; i < 3; i++) {
  const t0 = performance.now();
  structuredClone(pageOnly);
  pageWorst = Math.max(pageWorst, performance.now() - t0);
}
console.log("استقبال صفحة واحدة (٣٠ حديث + الأقسام): أطول " + pageWorst.toFixed(2) + " مللي");
`,
);
try {
  execFileSync("npx", ["vite-node", tmp.pathname], { stdio: "inherit" });
} finally {
  rmSync(tmp, { force: true });
}
