#!/usr/bin/env node
// بوابة CSP: مفيش سكربت مضمّن قابل للتنفيذ في HTML المبني.
//
// سبب وجودها: `script-src 'unsafe-inline'` اتشال من vercel.json. الحاجة الوحيدة
// اللي بتخلّي ده آمن إن كل <script> في المخرجات إما ليه src، أو نوعه بيانات
// مش كود (application/ld+json). لو أي حد ضاف سكربت مضمّن، الصفحة هتتكسر في
// المتصفح — والبوابة دي بتمسكه قبل النشر.
import { readFileSync, readdirSync, statSync, existsSync } from "node:fs";
import { join } from "node:path";

const DIST = join(process.cwd(), "dist");
const EXECUTABLE_TYPES = new Set([
  "",
  "module",
  "text/javascript",
  "application/javascript",
  "text/ecmascript",
  "application/ecmascript",
]);

function htmlFiles(dir) {
  const out = [];
  for (const entry of readdirSync(dir)) {
    const full = join(dir, entry);
    if (statSync(full).isDirectory()) out.push(...htmlFiles(full));
    else if (entry.endsWith(".html")) out.push(full);
  }
  return out;
}

if (!existsSync(DIST)) {
  console.error("مفيش dist/ — شغّل npm run build الأول");
  process.exit(1);
}

const files = htmlFiles(DIST);
let total = 0;
let dataBlocks = 0;
const offenders = [];

for (const file of files) {
  const html = readFileSync(file, "utf8");
  for (const match of html.matchAll(/<script\b([^>]*)>([\s\S]*?)<\/script>/gi)) {
    total += 1;
    const attrs = match[1];
    if (/\bsrc\s*=/i.test(attrs)) continue;
    const typeMatch = attrs.match(/\btype\s*=\s*["']([^"']*)["']/i);
    const type = (typeMatch ? typeMatch[1] : "").trim().toLowerCase();
    if (EXECUTABLE_TYPES.has(type)) {
      offenders.push({ file: file.replace(`${DIST}/`, ""), type: type || "(بدون نوع)", body: match[2].trim().slice(0, 80) });
    } else {
      dataBlocks += 1;
    }
  }
}

console.log(`صفحات: ${files.length} | سكربتات: ${total} | بلوكات بيانات (ld+json): ${dataBlocks} | مضمّن قابل للتنفيذ: ${offenders.length}`);

if (offenders.length > 0) {
  for (const o of offenders.slice(0, 10)) console.error(`::error file=${o.file}::سكربت مضمّن قابل للتنفيذ (${o.type}): ${o.body}`);
  process.exit(1);
}
console.log("كل السكربتات إما external أو بلوك بيانات — CSP من غير 'unsafe-inline' آمن.");
