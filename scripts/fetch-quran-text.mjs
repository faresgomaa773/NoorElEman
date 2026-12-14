#!/usr/bin/env node
// Fetches the Uthmani text once and keeps it next to the build so prerendered
// surah pages can carry the verses themselves instead of an empty shell.
// Cached at scripts/cache/quran-uthmani.json (gitignored); the prerender step
// runs without content if the fetch fails, so a build never depends on the API.
import { mkdirSync, existsSync, readFileSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";

const CACHE_PATH = join(process.cwd(), "scripts/cache/quran-uthmani.json");
const SOURCE = "https://api.alquran.cloud/v1/quran/quran-uthmani";
const MAX_AGE_MS = 1000 * 60 * 60 * 24 * 30;

export async function loadQuranText({ force = false } = {}) {
  if (!force && existsSync(CACHE_PATH)) {
    const stats = JSON.parse(readFileSync(CACHE_PATH, "utf8"));
    if (Date.now() - new Date(stats.fetchedAt).getTime() < MAX_AGE_MS) return stats;
  }

  try {
    const response = await fetch(SOURCE, { signal: AbortSignal.timeout(20000) });
    if (!response.ok) throw new Error(`HTTP ${response.status}`);
    const json = await response.json();
    const surahs = json.data.surahs.map((surah) => ({
      number: surah.number,
      ayahs: surah.ayahs.map((ayah) => ({
        numberInSurah: ayah.numberInSurah,
        text: ayah.text,
        // الجزء والصفحة بيتحفظوا كمان عشان التطبيق يبني فهرس الأجزاء من نفس المصدر.
        juz: ayah.juz,
        page: ayah.page,
      })),
    }));
    const payload = { fetchedAt: new Date().toISOString(), source: SOURCE, surahs };
    mkdirSync(dirname(CACHE_PATH), { recursive: true });
    writeFileSync(CACHE_PATH, JSON.stringify(payload), "utf8");
    return payload;
  } catch (error) {
    if (existsSync(CACHE_PATH)) {
      console.warn(`[quran-text] fetch failed (${error.message}); using the cached copy`);
      return JSON.parse(readFileSync(CACHE_PATH, "utf8"));
    }
    console.warn(`[quran-text] fetch failed (${error.message}); prerendering titles only`);
    return null;
  }
}

if (import.meta.url === `file://${process.argv[1]}`) {
  const payload = await loadQuranText({ force: true });
  console.log(payload ? `cached ${payload.surahs.length} surahs` : "no text cached");
}
