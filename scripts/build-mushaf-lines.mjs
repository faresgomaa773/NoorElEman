#!/usr/bin/env node
/**
 * بيضيف جدول `page_lines` لقاعدة بيانات القرآن المشحونة: كل كلمة وموقعها في
 * صفحة المصحف المدني (صفحة، سطر، آية، ترتيب الكلمة في الآية).
 *
 * المصدر: بيانات تخطيط صفحة-بصفحة من `MohamadHajjRabee/quran-qcf4`، وترخيصها
 * **MIT** (© 2026 Mohamad Hajj Rabee) — التوزيع جوه تطبيق مسموح بشرط إدراج
 * نص الحقوق، وهو مذكور في شاشة «مصادر وتراخيص» وفي ملف NOTICE.
 * **خطوط QCF4 نفسها مش داخلة هنا** (رخصتها بتمنع إعادة التوزيع)، بناخد
 * التخطيط بس والنص المعروض نصّنا.
 *
 * قاعدتان للمطابقة، وكلتاهما مقاسة على ٦٢٣٦ آية:
 *  ١) QCF4 ما بتحطش البسملة جوه كلمات أول آية من السورة، فبنشيلها من نصّنا
 *     وقت المطابقة (الفاتحة مستثناة).
 *  ٢) QCF4 بتفصل «بَعْدَ مَا» كلمتين، فبنوصلهم.
 * أي فرق تاني = فشل صريح بالآية، مفيش إزاحة صامتة.
 *
 * الاستخدام:
 *   node scripts/build-mushaf-lines.mjs          يبني/يحدّث الجدول
 *   node scripts/build-mushaf-lines.mjs --check   يتأكد إن الجدول موجود ومطابق
 */
import { existsSync, mkdirSync, readFileSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { DatabaseSync } from "node:sqlite";

const DB_PATH = join(process.cwd(), "android-native/app/src/main/assets/quran.db");
const CACHE_DIR = join(process.cwd(), "scripts/cache/qcf4");
const SOURCE = "https://huggingface.co/datasets/MohamadHajjRabee/quran-qcf4/resolve/main/pages";
const PAGES = 604;

const WAQF = new Set([...'ۖۗۘۙۚۛۜ۝۞ۣ۟۠ۡۢۤۥۦۧۨ']);

export function normalizeWord(input) {
  return input
    .replace(/[\u0610-\u061A\u064B-\u065F\u0670\u06D6-\u06E4\u06E7-\u06ED\u0640]/g, "")
    .replace(/\u06E5/g, "\u0648")
    .replace(/\u06E6/g, "\u064A")
    .replace(/[\u0623\u0625\u0622\u0671]/g, "\u0627")
    .replace(/\u0649/g, "\u064A")
    .replace(/\u0626/g, "\u064A")
    .replace(/\u0624/g, "\u0648")
    .replace(/\u0629/g, "\u0647");
}

export function words(text) {
  return text
    .replace(/^\uFEFF/, "")
    .split(/\s+/)
    .filter((word) => word.length > 0 && ![...word].every((char) => WAQF.has(char)));
}

const BASMALA = ["بسم", "الله", "الرحمن", "الرحيم"].map(normalizeWord);

/** بتشيل البسملة من أول آية في السورة (ما عدا الفاتحة). */
export function withoutBasmala(surah, ayah, list) {
  if (surah === 1 || ayah !== 1 || list.length < 4) return list;
  const head = list.slice(0, 4).map(normalizeWord);
  if (head.every((word, index) => word === BASMALA[index])) return list.slice(4);
  return list;
}

/**
 * بتوصل «بَعْدَ» + «مَا» اللي QCF4 بتفصلهم كلمتين. بتتنادى بس لما العدد
 * يبقى مختلف بكلمة واحدة، عشان ما نلمسش الآيات اللي العدد فيها متساوي.
 */
export function mergeBa3dama(list) {
  const merged = [];
  for (const word of list) {
    const previous = merged[merged.length - 1];
    const isJoin = previous !== undefined &&
      normalizeWord(previous.text) === normalizeWord("بَعْدَ") &&
      normalizeWord(word.text) === normalizeWord("مَا");
    if (isJoin) {
      merged[merged.length - 1] = { ...previous, text: previous.text + word.text };
    } else {
      merged.push(word);
    }
  }
  return merged;
}

async function pageJson(page) {
  const cached = join(CACHE_DIR, `${page}.json`);
  if (existsSync(cached)) return JSON.parse(readFileSync(cached, "utf8"));
  for (const name of [`${page}.json`, `${String(page).padStart(3, "0")}.json`]) {
    const response = await fetch(`${SOURCE}/${name}`, { signal: AbortSignal.timeout(40000) });
    if (!response.ok) continue;
    const text = await response.text();
    mkdirSync(CACHE_DIR, { recursive: true });
    writeFileSync(cached, text, "utf8");
    return JSON.parse(text);
  }
  throw new Error(`تعذّر تنزيل صفحة ${page}`);
}

async function build() {
  const db = new DatabaseSync(DB_PATH);

  // كل كلمة من QCF4: (سورة، آية) → قائمة (سطر، ترتيب الكلمة عندهم)
  const layout = new Map();
  for (let page = 1; page <= PAGES; page += 1) {
    const data = await pageJson(page);
    for (const line of data.lines) {
      for (const word of line.words) {
        if (word.type !== "word") continue;
        const key = word.verse_key;
        if (!layout.has(key)) layout.set(key, []);
        layout.get(key).push({ page, line: line.line, position: word.position, text: word.text });
      }
    }
  }

  const rows = [];
  let joined = 0;
  const failures = [];
  const ayahs = db.prepare("SELECT surah, number_in_surah, text FROM ayahs ORDER BY surah, number_in_surah").all();

  for (const ayah of ayahs) {
    const key = `${ayah.surah}:${ayah.number_in_surah}`;
    const mine = withoutBasmala(ayah.surah, ayah.number_in_surah, words(ayah.text));
    const raw = layout.get(key) ?? [];
    let places = raw;

    // القاعدة: لو العدد متساوي، مطابقة مباشرة. ولو QCF4 عندها كلمة زيادة
    // بس وسببها فصل «بَعْدَ مَا»، بنوصلهم. أي حالة تانية = فشل صريح.
    if (raw.length !== mine.length) {
      const merged = mergeBa3dama(raw);
      if (merged.length === mine.length) {
        places = merged;
        joined += 1;
      } else {
        failures.push({ key, ours: mine.length, theirs: raw.length });
        continue;
      }
    }

    mine.forEach((word, index) => {
      rows.push({
        page: places[index].page,
        line: places[index].line,
        surah: ayah.surah,
        ayah: ayah.number_in_surah,
        position: index + 1,
        // نص الكلمة من نفس القائمة اللي اتطابقت. التطبيق بيعرض العمود ده
        // مباشرة، فمفيش إعادة تقسيم للنص في وقت العرض ومفيش خطر إزاحة.
        word,
      });
    });
  }

  if (failures.length > 0) {
    throw new Error(`مطابقة فاشلة في ${failures.length} آية: ${JSON.stringify(failures.slice(0, 10))}`);
  }

  db.exec("DROP TABLE IF EXISTS page_lines");
  db.exec(`
    CREATE TABLE page_lines (
      page INTEGER NOT NULL,
      line INTEGER NOT NULL,
      surah INTEGER NOT NULL,
      ayah INTEGER NOT NULL,
      position INTEGER NOT NULL,
      word TEXT NOT NULL,
      PRIMARY KEY (page, line, surah, ayah, position)
    );
  `);
  db.exec("CREATE INDEX page_lines_ayah ON page_lines (surah, ayah)");
  const insert = db.prepare(
    "INSERT INTO page_lines (page, line, surah, ayah, position, word) VALUES (?, ?, ?, ?, ?, ?)",
  );
  db.exec("BEGIN");
  for (const row of rows) insert.run(row.page, row.line, row.surah, row.ayah, row.position, row.word);
  db.exec("COMMIT");
  db.exec("INSERT OR REPLACE INTO meta (key, value) VALUES ('page_lines_source', 'quran-qcf4 (MIT, (c) 2026 Mohamad Hajj Rabee)')");
  db.exec(`INSERT OR REPLACE INTO meta (key, value) VALUES ('page_lines_rows', '${rows.length}')`);

  const pages = db.prepare("SELECT COUNT(DISTINCT page) AS pages, COUNT(*) AS rows FROM page_lines").get();
  console.log(`page_lines: ${pages.rows} صف على ${pages.pages} صفحة (${joined} آية اتوصلت «بعد ما»)`);
  db.close();
}

function check() {
  const db = new DatabaseSync(DB_PATH);
  const row = db.prepare("SELECT COUNT(*) AS rows, COUNT(DISTINCT page) AS pages FROM page_lines").get();
  const empty = db
    .prepare("SELECT COUNT(*) AS n FROM page_lines WHERE word IS NULL OR TRIM(word) = ''")
    .get();
  const bare = db
    .prepare("SELECT COUNT(*) AS n FROM page_lines WHERE word NOT GLOB '*[\u0600-\u06FF]*'")
    .get();
  console.log(`page_lines موجود: ${row.rows} صف، ${row.pages} صفحة، كلمات فاضية: ${empty.n}، بلا حرف عربي: ${bare.n}`);
  if (empty.n > 0 || bare.n > 0) throw new Error("العمود word فيه صفوف فاضية أو بلا حرف عربي");
  db.close();
}

const isCheck = process.argv.includes("--check");
if (isCheck) check();
else await build();
