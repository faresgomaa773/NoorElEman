#!/usr/bin/env node
/**
 * بيبني قاعدة بيانات القرآن اللي بتتشحن مع تطبيق أندرويد.
 *
 * المصدر هو نفس المصدر اللي الموقع بيستخدمه: scripts/fetch-quran-text.mjs
 * (api.alquran.cloud/quran/quran-uthmani) مع بيانات السور من scripts/surahs.mjs.
 * يعني التطبيق والموقع ما يقدروش يختلفوا في النص.
 *
 * الاستخدام:
 *   node scripts/build-quran-db.mjs           يبني الملف
 *   node scripts/build-quran-db.mjs --check   يتأكد إن الملف الموجود مطابق للمصدر
 */
import { createHash } from "node:crypto";
import { existsSync, mkdirSync, readFileSync, rmSync, statSync } from "node:fs";
import { dirname, join } from "node:path";
import { DatabaseSync } from "node:sqlite";
import { loadQuranText } from "./fetch-quran-text.mjs";
import { SURAH_META } from "./surahs.mjs";

const DB_PATH = join(process.cwd(), "android-native/app/src/main/assets/quran.db");

/**
 * تطبيع النص للبحث: بيشيل التشكيل والعلامات القرآنية، ويوحّد الألف والهمزات
 * والتاء المربوطة والياء، ويقصّر المسافات.
 *
 * نفس القواعد دي مكتوبة بالكوتلن في data/ArabicText.kt — أي تغيير هنا لازم
 * يتغير هناك، والاختبارات على الجهتين بتحرس ده.
 */
export function normalizeArabic(input) {
  return input
    .replace(/[\u0610-\u061A\u064B-\u065F\u0670\u06D6-\u06E4\u06E7-\u06ED\u0640]/g, "")
    // الواو والياء الصغيرة (ۥ ۦ) حروف مش علامات: «إِبْرَٰهِۦمَ» لازم تلاقيها
    // لما يكتب «ابراهيم».
    .replace(/\u06E5/g, "\u0648")
    .replace(/\u06E6/g, "\u064A")
    .replace(/[\u0623\u0625\u0622\u0671]/g, "\u0627")
    .replace(/\u0649/g, "\u064A")
    .replace(/\u0626/g, "\u064A")
    .replace(/\u0624/g, "\u0648")
    .replace(/\u0629/g, "\u0647")
    .replace(/\s+/g, " ")
    .trim();
}

/**
 * تطبيع فضفاض لخطة ثانية: زيادة على التطبيع العادي بيشيل الهمزة وحروف المد
 * (ا و ي)، عشان «الصلوة» في الرسم العثماني تلاقيها لما يكتب «الصلاة»،
 * و«الحيوة» تلاقي «الحياة».
 *
 * ده **بديل** مش الأساس: بيتشغّل بس لما البحث العادي ما يلاقيش حاجة، لأن
 * شيل الحروف بيعمل ضجيج في الكلمات القصيرة.
 */
export function normalizeLoose(input) {
  return normalizeArabic(input)
    .replace(/[\u0621\u0627\u0648\u064A]/g, "")
    .replace(/\s+/g, " ")
    .trim();
}

const SCHEMA = `
CREATE TABLE surahs (
  number INTEGER PRIMARY KEY,
  name TEXT NOT NULL,
  english_name TEXT NOT NULL,
  ayah_count INTEGER NOT NULL,
  revelation_type TEXT NOT NULL,
  slug TEXT NOT NULL
);

CREATE TABLE ayahs (
  surah INTEGER NOT NULL,
  number_in_surah INTEGER NOT NULL,
  text TEXT NOT NULL,
  juz INTEGER NOT NULL,
  page INTEGER NOT NULL,
  search_text TEXT NOT NULL,
  search_loose TEXT NOT NULL,
  PRIMARY KEY (surah, number_in_surah)
);

CREATE INDEX ayahs_juz ON ayahs (juz);

CREATE TABLE juz (
  number INTEGER PRIMARY KEY,
  start_surah INTEGER NOT NULL,
  start_ayah INTEGER NOT NULL,
  ayah_count INTEGER NOT NULL
);

CREATE TABLE meta (
  key TEXT PRIMARY KEY,
  value TEXT NOT NULL
);
`;

async function build(targetPath) {
  const payload = await loadQuranText();
  if (!payload?.surahs?.length) throw new Error("Quran text source is unavailable");

  mkdirSync(dirname(targetPath), { recursive: true });
  rmSync(targetPath, { force: true });

  const db = new DatabaseSync(targetPath);
  db.exec(SCHEMA);

  const insertSurah = db.prepare(
    "INSERT INTO surahs (number, name, english_name, ayah_count, revelation_type, slug) VALUES (?, ?, ?, ?, ?, ?)",
  );
  const insertAyah = db.prepare(
    "INSERT INTO ayahs (surah, number_in_surah, text, juz, page, search_text, search_loose) VALUES (?, ?, ?, ?, ?, ?, ?)",
  );

  let ayahTotal = 0;
  const juzStarts = new Map();
  const juzCounts = new Map();

  db.exec("BEGIN");
  for (const meta of SURAH_META) {
    insertSurah.run(
      meta.number,
      meta.name,
      meta.englishName,
      meta.ayahs,
      meta.revelationType,
      meta.slug,
    );

    const surah = payload.surahs.find((item) => item.number === meta.number);
    if (!surah) throw new Error(`surah ${meta.number} is missing from the source`);
    if (surah.ayahs.length !== meta.ayahs) {
      throw new Error(`surah ${meta.number}: ${surah.ayahs.length} ayahs in the source, ${meta.ayahs} expected`);
    }

    for (const ayah of surah.ayahs) {
      insertAyah.run(meta.number, ayah.numberInSurah, ayah.text, ayah.juz, ayah.page, normalizeArabic(ayah.text), normalizeLoose(ayah.text));
      ayahTotal += 1;
      if (!juzStarts.has(ayah.juz)) juzStarts.set(ayah.juz, { surah: meta.number, ayah: ayah.numberInSurah });
      juzCounts.set(ayah.juz, (juzCounts.get(ayah.juz) ?? 0) + 1);
    }
  }
  db.exec("COMMIT");

  const insertJuz = db.prepare(
    "INSERT INTO juz (number, start_surah, start_ayah, ayah_count) VALUES (?, ?, ?, ?)",
  );
  db.exec("BEGIN");
  for (const juzNumber of [...juzStarts.keys()].sort((a, b) => a - b)) {
    const start = juzStarts.get(juzNumber);
    insertJuz.run(juzNumber, start.surah, start.ayah, juzCounts.get(juzNumber));
  }
  db.exec("COMMIT");

  const insertMeta = db.prepare("INSERT INTO meta (key, value) VALUES (?, ?)");
  insertMeta.run("source", payload.source ?? "api.alquran.cloud");
  insertMeta.run("surah_count", String(SURAH_META.length));
  insertMeta.run("ayah_count", String(ayahTotal));
  insertMeta.run("juz_count", String(juzStarts.size));

  db.close();
  return { ayahTotal, juzCount: juzStarts.size };
}

/**
 * بصمة المحتوى اللي السكربت ده بيملكه — مش بصمة الملف كله.
 *
 * بصمة الملف كله كانت بتفشل أول ما سكربت تاني يضيف جدول (زي `page_lines`
 * اللي بيضيفه build-mushaf-lines.mjs)، مع إن النصّ والترقيم سليمين. البصمة
 * هنا بتقارن الجداول اللي بيبنيها السكربت ده بالظبط، فلو النصّ أو الأجزاء
 * بقت قديمة الاختبار بيفشل، ولو جدول جديد اتضاف ما بيفشلش بالغلط.
 */
const OWNED_TABLES = [
  ["surahs", "SELECT number, name, english_name, ayah_count, revelation_type, slug FROM surahs ORDER BY number"],
  ["ayahs", "SELECT surah, number_in_surah, text, juz, page, search_text, search_loose FROM ayahs ORDER BY surah, number_in_surah"],
  ["juz", "SELECT number, start_surah, start_ayah, ayah_count FROM juz ORDER BY number"],
  // مفاتيح الميتا اللي بيكتبها السكربت ده بس؛ page_lines_* بيكتبها سكربت تاني.
  ["meta", "SELECT key, value FROM meta WHERE key IN ('source', 'surah_count', 'ayah_count', 'juz_count') ORDER BY key"],
];

function contentDigest(path) {
  const db = new DatabaseSync(path, { readOnly: true });
  const digests = {};
  for (const [name, sql] of OWNED_TABLES) {
    digests[name] = createHash("sha256").update(JSON.stringify(db.prepare(sql).all())).digest("hex");
  }
  db.close();
  return digests;
}

const check = process.argv.includes("--check");
const tempPath = join(process.cwd(), "scripts/cache/quran-check.db");
const result = await build(check ? tempPath : DB_PATH);

if (check) {
  if (!existsSync(DB_PATH)) {
    rmSync(tempPath, { force: true });
    console.error("quran.db is missing. Run: node scripts/build-quran-db.mjs");
    process.exit(1);
  }
  const shipped = contentDigest(DB_PATH);
  const fresh = contentDigest(tempPath);
  rmSync(tempPath, { force: true });
  const stale = Object.keys(fresh).filter((name) => shipped[name] !== fresh[name]);
  if (stale.length > 0) {
    console.error(`quran.db does not match its source (${stale.join(", ")}). Run: node scripts/build-quran-db.mjs`);
    process.exit(1);
  }
  console.log(`quran.db is in sync (${result.ayahTotal} ayahs, ${result.juzCount} juz)`);
} else {
  const size = statSync(DB_PATH).size;
  console.log(
    `wrote ${DB_PATH} (${(size / 1024).toFixed(0)} KB, ${result.ayahTotal} ayahs, ${result.juzCount} juz)`,
  );
}
