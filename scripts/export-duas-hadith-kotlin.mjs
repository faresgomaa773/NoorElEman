// يصدّر أدعية الموقع (DEFAULT_DUAS في src/data/islamicData.ts) وأحاديثه
// (DEFAULT_HADITHS في src/data/hadithData.ts) لملف Kotlin واحد، عشان
// التطبيق يقرا نفس المصدر الموثّق بدل نص مكتوب بالإيد.
//
// التشغيل: node scripts/export-duas-hadith-kotlin.mjs
// للفحص بس (بدون كتابة): node scripts/export-duas-hadith-kotlin.mjs --check
import { readFileSync, writeFileSync } from "node:fs";
import path from "node:path";

const CHECK = process.argv.includes("--check");
const DUAS_SRC = path.resolve("src/data/islamicData.ts");
const HADITH_SRC = path.resolve("src/data/hadithData.ts");
const OUT = path.resolve("android-native/app/src/main/java/site/nooreleman/app/data/DuasHadithData.kt");

/** يرجّع نص المصفوفة من أول `marker` لحد آخر `];` قبل التالي. */
function arrayBlock(source, marker, nextMarker) {
  const start = source.indexOf(marker);
  if (start < 0) throw new Error(`${marker} missing`);
  const next = nextMarker ? source.indexOf(nextMarker, start + marker.length) : -1;
  return source.slice(start, next > 0 ? next : source.length);
}

/** يفصل كائنات `{ ... }` على مستوى الأقواس، مش بنص عشوائي. */
function objects(block) {
  const out = [];
  let depth = 0;
  let start = -1;
  let inString = null;
  for (let i = 0; i < block.length; i++) {
    const ch = block[i];
    if (inString) {
      if (ch === "\\") i++;
      else if (ch === inString) inString = null;
      continue;
    }
    if (ch === '"' || ch === "'" || ch === "`") {
      inString = ch;
      continue;
    }
    if (ch === "{") {
      if (depth === 0) start = i;
      depth++;
    } else if (ch === "}") {
      depth--;
      if (depth === 0 && start >= 0) {
        out.push(block.slice(start, i + 1));
        start = -1;
      }
    }
  }
  return out;
}

/** يقرا قيمة حقل: نص (بعد فكّ الـescape) أو null لو مش موجود. */
function field(obj, name) {
  const re = new RegExp(`${name}:\\s*("(?:[^"\\\\]|\\\\.)*")`, "s");
  const m = obj.match(re);
  return m ? JSON.parse(m[1]) : null;
}

function numberField(obj, name) {
  const m = obj.match(new RegExp(`${name}:\\s*(\\d+)`));
  return m ? Number(m[1]) : null;
}

const duas = objects(arrayBlock(readFileSync(DUAS_SRC, "utf8"), "export const DEFAULT_DUAS", "\nexport const "))
  .filter((o) => /id:\s*"dua-/.test(o))
  .map((o) => ({
    id: field(o, "id"),
    title: field(o, "title"),
    text: field(o, "text"),
    category: field(o, "category"),
    source: field(o, "source"),
    order: numberField(o, "display_order") ?? 0,
  }));

const hadiths = objects(arrayBlock(readFileSync(HADITH_SRC, "utf8"), "export const DEFAULT_HADITHS", "\nexport const "))
  .filter((o) => /id:\s*"hadith-/.test(o))
  .map((o) => ({
    id: field(o, "id"),
    number: numberField(o, "number") ?? 0,
    title: field(o, "title"),
    narrator: field(o, "narrator"),
    text: field(o, "text"),
    explanation: field(o, "explanation"),
    category: field(o, "category"),
    source: field(o, "source"),
    grade: field(o, "grade"),
  }));

if (duas.length === 0 || hadiths.length === 0) throw new Error("nothing parsed - did the format change?");
for (const d of duas) {
  for (const key of ["id", "title", "text", "category"]) {
    if (!d[key]) throw new Error(`dua ${d.id}: ${key} missing`);
  }
}
for (const h of hadiths) {
  for (const key of ["id", "title", "narrator", "text", "explanation", "category", "source", "grade"]) {
    if (!h[key]) throw new Error(`hadith ${h.id}: ${key} missing`);
  }
}

const esc = (s) => s.replace(/\\/g, "\\\\").replace(/"/g, '\\"').replace(/\$/g, "\\$").replace(/\n/g, "\\n");
const kt = (v) => (v === null || v === undefined ? "null" : `"${esc(v)}"`);

const duaBody = duas
  .map(
    (d) => `    DuaItem(
        id = "${esc(d.id)}",
        title = ${kt(d.title)},
        text = ${kt(d.text)},
        category = ${kt(d.category)},
        source = ${kt(d.source)},
        order = ${d.order},
    ),`,
  )
  .join("\n");

const hadithBody = hadiths
  .map(
    (h) => `    HadithItem(
        id = "${esc(h.id)}",
        number = ${h.number},
        title = ${kt(h.title)},
        narrator = ${kt(h.narrator)},
        text = ${kt(h.text)},
        explanation = ${kt(h.explanation)},
        category = ${kt(h.category)},
        source = ${kt(h.source)},
        grade = ${kt(h.grade)},
    ),`,
  )
  .join("\n");

const file = `package site.nooreleman.app.data

/**
 * ملف مولّد من مصدر الموقع — متعدّلوش بإيد:
 *   - الأدعية: \`DEFAULT_DUAS\` في src/data/islamicData.ts
 *   - الأحاديث: \`DEFAULT_HADITHS\` في src/data/hadithData.ts
 * أعِد التوليد بـ: node scripts/export-duas-hadith-kotlin.mjs
 *
 * النص الديني منقول من مصدر الموقع الموثّق حرف بحرف، مش مكتوب بالإيد.
 */
data class DuaItem(
    val id: String,
    val title: String,
    val text: String,
    val category: String,
    val source: String?,
    val order: Int,
)

data class HadithItem(
    val id: String,
    val number: Int,
    val title: String,
    val narrator: String,
    val text: String,
    val explanation: String,
    val category: String,
    val source: String,
    val grade: String,
)

object DuasHadithData {

    /** ${duas.length} دعاء، بترتيب \`display_order\` في المصدر. */
    val duas: List<DuaItem> = listOf(
${duaBody}
    )

    val duaCategories: List<String> = duas.map { it.category }.distinct()

    /** ${hadiths.length} حديث، بترتيب المصدر. */
    val hadiths: List<HadithItem> = listOf(
${hadithBody}
    )

    val hadithCategories: List<String> = hadiths.map { it.category }.distinct()

    fun duasIn(category: String): List<DuaItem> = duas.filter { it.category == category }

    fun hadithsIn(category: String): List<HadithItem> = hadiths.filter { it.category == category }
}
`;

const current = (() => {
  try {
    return readFileSync(OUT, "utf8");
  } catch {
    return null;
  }
})();

if (CHECK) {
  if (current !== file) {
    console.error(`${path.relative(process.cwd(), OUT)} متأخر عن المصدر — شغّل node scripts/export-duas-hadith-kotlin.mjs`);
    process.exit(1);
  }
  console.log("DuasHadithData.kt مطابق للمصدر");
} else {
  writeFileSync(OUT, file);
  console.log(`كتبت ${duas.length} دعاء و${hadiths.length} حديث في ${path.relative(process.cwd(), OUT)}`);
}
