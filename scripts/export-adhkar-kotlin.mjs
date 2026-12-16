// يصدّر أذكار الموقع (DEFAULT_AZKAR في src/data/islamicData.ts) لملف Kotlin،
// عشان التطبيق يقرا نفس المصدر الموثّق بدل نص مكتوب بالإيد.
// التشغيل: node scripts/export-adhkar-kotlin.mjs
import { readFileSync, writeFileSync } from "node:fs";
import path from "node:path";

const SRC = path.resolve("src/data/islamicData.ts");
const OUT = path.resolve("android-native/app/src/main/java/site/nooreleman/app/data/AdhkarData.kt");

const source = readFileSync(SRC, "utf8");
const start = source.indexOf("export const DEFAULT_AZKAR");
if (start < 0) throw new Error("DEFAULT_AZKAR missing in islamicData.ts");
const end = source.indexOf("\nexport const DEFAULT_DUAS", start);
const block = source.slice(start, end > 0 ? end : source.length);

const items = [];
const itemRe = /\{\s*id: "([^"]+)",\s*category: "([^"]+)",\s*text:\s*("(?:[^"\\]|\\.)*"),\s*repeat_count: (\d+),\s*virtue: (null|"(?:[^"\\]|\\.)*"),\s*source: (null|"(?:[^"\\]|\\.)*"),\s*display_order: (\d+),/gs;
for (const m of block.matchAll(itemRe)) {
  const unquote = (raw) => (raw === "null" ? null : JSON.parse(raw));
  items.push({
    id: m[1],
    category: m[2],
    text: unquote(m[3]),
    repeatCount: Number(m[4]),
    virtue: unquote(m[5]),
    source: unquote(m[6]),
    order: Number(m[7]),
  });
}

if (items.length === 0) throw new Error("no azkar parsed - did the format change?");

const esc = (s) => s.replace(/\\/g, "\\\\").replace(/"/g, '\\"').replace(/\$/g, "\\$");
const kt = (v) => (v === null ? "null" : `"${esc(v)}"`);

const body = items
  .map(
    (a) => `    AdhkarItem(
        id = "${esc(a.id)}",
        category = AdhkarCategory.${a.category === "morning" ? "Morning" : "Evening"},
        text = ${kt(a.text)},
        repeatCount = ${a.repeatCount},
        virtue = ${kt(a.virtue)},
        source = ${kt(a.source)},
        order = ${a.order},
    ),`
  )
  .join("\n");

const file = `package site.nooreleman.app.data

/**
 * ملف مولّد من src/data/islamicData.ts (DEFAULT_AZKAR) — متعدّلوش بإيد.
 * أعِد التوليد بـ: node scripts/export-adhkar-kotlin.mjs
 *
 * النص الديني منقول من مصدر الموقع الموثّق، مش مكتوب بالإيد.
 */
enum class AdhkarCategory { Morning, Evening }

data class AdhkarItem(
    val id: String,
    val category: AdhkarCategory,
    val text: String,
    val repeatCount: Int,
    val virtue: String?,
    val source: String?,
    val order: Int,
)

object AdhkarData {
    val all: List<AdhkarItem> = listOf(
${body}
    )

    fun forCategory(category: AdhkarCategory): List<AdhkarItem> =
        all.filter { it.category == category }.sortedBy { it.order }
}
`;

writeFileSync(OUT, file);
const morning = items.filter((i) => i.category === "morning").length;
const evening = items.filter((i) => i.category === "evening").length;
console.log("wrote " + OUT + ": " + items.length + " items (morning " + morning + ", evening " + evening + ")");
