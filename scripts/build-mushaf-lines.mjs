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
 * تخطيط QCF4 يحدد المكان فقط. النص المعروض من ayahs.text بالحرف، بما فيه
 * علامات الوقف والبسملة. التطبيع أدناه بيحدد حالات المطابقة فقط، ولا يُشحن.
 *
 * الاستخدام:
 *   node scripts/build-mushaf-lines.mjs          يبني/يحدّث الجدول
 *   node scripts/build-mushaf-lines.mjs --check   يتأكد إن الجدول موجود ومطابق
 */
import { existsSync, mkdirSync, readFileSync, writeFileSync } from "node:fs";
import { join } from "node:path";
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

function isWaqf(token) {
  return [...token].every((ch) => WAQF.has(ch));
}

// Strip only the transport BOM before the first verse, never Quranic characters.
function displayText(ayah) {
  return ayah.surah === 1 && ayah.number_in_surah === 1
    ? ayah.text.replace(/^\uFEFF/, "") : ayah.text;
}

function groupWords(tokens) {
  const groups = [];
  const prefix = [];
  for (const token of tokens) {
    if (isWaqf(token)) {
      if (groups.length) groups[groups.length - 1] += ` ${token}`;
      else prefix.push(token);
    } else {
      groups.push([...prefix.splice(0), token].join(" "));
    }
  }
  if (prefix.length) throw new Error("Verse has signs but no words");
  return groups;
}

const BASMALA = ["بسم", "الله", "الرحمن", "الرحيم"].map(normalizeWord);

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
  const basmala = new Map();
  for (let page = 1; page <= PAGES; page += 1) {
    const data = await pageJson(page);
    let basmalaLine = null;
    for (const line of data.lines) {
      if (line.words.some((token) => token.type === "bismillah")) {
        if (basmalaLine !== null) throw new Error(`Consecutive basmala rows on page ${page}`);
        basmalaLine = line.line;
      }
      for (const word of line.words) {
        if (word.type !== "word") continue;
        const key = word.verse_key;
        if (basmalaLine !== null) {
          if (!key.endsWith(":1") || basmala.has(key)) throw new Error(`Unexpected basmala before ${key}`);
          basmala.set(key, { page, line: basmalaLine });
          basmalaLine = null;
        }
        if (!layout.has(key)) layout.set(key, []);
        layout.get(key).push({ page, line: line.line, position: word.position, text: word.text });
      }
    }
    if (basmalaLine !== null) throw new Error(`No verse after basmala on page ${page}`);
  }

  const rows = [];
  let joined = 0;
  const failures = [];
  const ayahs = db.prepare("SELECT surah, number_in_surah, text FROM ayahs ORDER BY surah, number_in_surah").all();

  for (const ayah of ayahs) {
    const key = `${ayah.surah}:${ayah.number_in_surah}`;
    const original = displayText(ayah);
    const tokens = original.split(" ");
    if (tokens.some((token) => !token || /\s/u.test(token))) throw new Error(`Unexpected whitespace in ${key}`);
    const opening = basmala.get(key);
    if (opening) {
      const invocation = tokens.splice(0, 4);
      if (!BASMALA.every((word, index) => normalizeWord(invocation[index] ?? "") === word)) {
        throw new Error(`Source basmala does not match layout at ${key}`);
      }
      rows.push({ ...opening, surah: ayah.surah, ayah: ayah.number_in_surah, position: 0, word: invocation.join(" ") });
    }
    const mine = groupWords(tokens);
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

  db.exec("BEGIN");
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
  for (const row of rows) insert.run(row.page, row.line, row.surah, row.ayah, row.position, row.word);
  db.exec("INSERT OR REPLACE INTO meta (key, value) VALUES ('page_lines_source', 'quran-qcf4 (MIT, (c) 2026 Mohamad Hajj Rabee)')");
  db.exec(`INSERT OR REPLACE INTO meta (key, value) VALUES ('page_lines_rows', '${rows.length}')`);

  verifyText(db);
  db.exec("COMMIT");
  const pages = db.prepare("SELECT COUNT(DISTINCT page) AS pages, COUNT(*) AS rows FROM page_lines").get();
  console.log(`page_lines: ${pages.rows} صف على ${pages.pages} صفحة (${joined} آية اتوصلت «بعد ما»)`);
  db.close();
}

function verifyText(db) {
  const ordered = db.prepare(`SELECT page, line, surah, ayah, position, word FROM page_lines
    ORDER BY page, line, surah, ayah, position`).all();
  const canon = db.prepare("SELECT surah, number_in_surah, text FROM ayahs ORDER BY surah, number_in_surah").all();
  const pages = new Set();
  let i = 0;
  for (const ayah of canon) {
    const expected = displayText(ayah);
    const start = i;
    while (ordered[i]?.surah === ayah.surah && ordered[i]?.ayah === ayah.number_in_surah) {
      const row = ordered[i++];
      if (row.page < 1 || row.page > PAGES || row.line < 1 || row.line > 15 || !row.word) {
        throw new Error(`Invalid layout at page ${row.page}, ayah ${row.surah}:${row.ayah}`);
      }
      if (row.position !== i - start - (ordered[start].position === 0 ? 1 : 0)) {
        throw new Error(`Wrong word order at page ${row.page}, ayah ${row.surah}:${row.ayah}, token ${row.position}`);
      }
      pages.add(row.page);
    }
    const actual = ordered.slice(start, i).map((row) => row.word).join(" ");
    if (actual !== expected) {
      let char = 0;
      while (char < expected.length && expected[char] === actual[char]) char++;
      const cp = (s) => s.codePointAt(char)?.toString(16).toUpperCase() ?? "end";
      throw new Error(`Page ${ordered[start]?.page}, ayah ${ayah.surah}:${ayah.number_in_surah}, char ${char + 1}: expected U+${cp(expected)}, found U+${cp(actual)}`);
    }
  }
  if (i !== ordered.length || pages.size !== PAGES) throw new Error("Wrong layout page or row count");
  return { pages: pages.size, ayahs: canon.length, rows: i };
}

function check() {
  const db = new DatabaseSync(DB_PATH, { readOnly: true });
  try {
    const result = verifyText(db);
    console.log(`Verified exact Quran text: ${result.pages} pages, ${result.ayahs} verses, ${result.rows} layout rows`);
  } finally {
    db.close();
  }
}

if (process.argv.includes("--check")) check();
else await build();
