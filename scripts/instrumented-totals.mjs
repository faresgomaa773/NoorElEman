#!/usr/bin/env node
/**
 * عدّ الاختبارات الـinstrumented اللي اشتغلت فعلًا.
 *
 * السبب: الجوب كان بيطلع أخضر من غير ما يشغّل ولا اختبار. الأرقام هنا من
 * تقارير الجهاز نفسها (`app/build/outputs/androidTest-results/connected`)،
 * ومفيش مسار «صفر اختبار = نجاح»: صفر معناها فشل.
 *
 * الاستخدام:  node scripts/instrumented-totals.mjs
 * المخرجات: ماركداون على stdout (بيتعلّق على الـPR)، وكود خروج:
 *   0 = فيه اختبارات اشتغلت ومفيش فشل
 *   1 = صفر اختبار، أو فيه فشل/خطأ
 */
import { readdirSync, readFileSync, statSync } from "node:fs";
import { join } from "node:path";

const ROOT = "android-native/app/build/outputs/androidTest-results/connected";

function walk(dir) {
  const out = [];
  let entries;
  try {
    entries = readdirSync(dir);
  } catch {
    return out;
  }
  for (const name of entries) {
    const full = join(dir, name);
    let info;
    try {
      info = statSync(full);
    } catch {
      continue;
    }
    if (info.isDirectory()) out.push(...walk(full));
    else if (name.endsWith(".xml")) out.push(full);
  }
  return out;
}

const attr = (tag, name) => {
  const match = new RegExp(`${name}="([0-9]+)"`).exec(tag);
  return match ? Number(match[1]) : 0;
};

const files = walk(ROOT);
const rows = [];
let total = 0;
let failures = 0;
let errors = 0;
let skipped = 0;

for (const file of files) {
  const xml = readFileSync(file, "utf8");
  // <testsuite ... tests="N" failures="N" errors="N" skipped="N" ...>
  const suite = /<testsuite\b[^>]*>/.exec(xml);
  if (!suite) continue;
  const tests = attr(suite[0], "tests");
  const bad = attr(suite[0], "failures");
  const errs = attr(suite[0], "errors");
  const skip = attr(suite[0], "skipped");
  const name = /name="([^"]*)"/.exec(suite[0])?.[1] ?? file;
  rows.push({ name, tests, failures: bad, errors: errs, skipped: skip });
  total += tests;
  failures += bad;
  errors += errs;
  skipped += skip;
}

const failedNames = [];
for (const file of files) {
  const xml = readFileSync(file, "utf8");
  for (const chunk of xml.split("<testcase").slice(1)) {
    const headEnd = chunk.indexOf(">");
    if (headEnd === -1) continue;
    const head = chunk.slice(0, headEnd + 1);
    if (/\/\s*>$/.test(head)) continue; // <testcase ... /> مفيش جواه فشل
    const name = /name="([^"]*)"/.exec(head)?.[1] ?? "";
    const body = chunk.slice(headEnd + 1);
    if (/<(failure|error)\b/.test(body)) failedNames.push(name);
  }
}

const lines = [];
lines.push("## الاختبارات الـinstrumented اللي اشتغلت فعلًا");
lines.push("");
if (rows.length === 0) {
  lines.push("**صفر اختبار: مفيش تقارير من الجهاز أصلًا.** الجوب ده فاشل، مش ناجح.");
} else {
  lines.push("```");
  for (const row of rows) {
    lines.push(
      `${row.name}: tests="${row.tests}" failures="${row.failures}" errors="${row.errors}" skipped="${row.skipped}"`
    );
  }
  lines.push("```");
  lines.push("");
  lines.push(
    `**الإجمالي: ${total} اختبار · ${failures} فشل · ${errors} خطأ · ${skipped} متخطّى**`
  );
}
if (failedNames.length > 0) {
  lines.push("");
  lines.push("### فشل");
  for (const name of failedNames.slice(0, 40)) lines.push(`- ${name}`);
}

process.stdout.write(lines.join("\n") + "\n");

if (total === 0) {
  process.stderr.write("صفر اختبار instrumented = فشل، مش نجاح.\n");
  process.exit(1);
}
if (failures > 0 || errors > 0) {
  process.stderr.write(`فيه ${failures} فشل و${errors} خطأ في اختبارات الجهاز.\n`);
  process.exit(1);
}
process.exit(0);
