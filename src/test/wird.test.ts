import { describe, expect, it } from "vitest";
import {
  dailyTargetJuz,
  juzAt,
  JUZ_STARTS,
  globalAyahIndex,
  loadWird,
  saveWird,
  startWird,
  SURAH_AYAH_COUNTS,
  TOTAL_AYAHS,
  wirdProgress,
  withPosition,
  WIRD_STORAGE_KEY,
  type WirdState,
} from "../lib/wird";

const memoryStorage = () => {
  const map = new Map<string, string>();
  return {
    getItem: (key: string) => map.get(key) ?? null,
    setItem: (key: string, value: string) => void map.set(key, value),
    removeItem: (key: string) => void map.delete(key),
    map,
  };
};

describe("wird ayah counts", () => {
  it("adds up to the whole mushaf", () => {
    expect(SURAH_AYAH_COUNTS).toHaveLength(114);
    expect(SURAH_AYAH_COUNTS.reduce((sum, n) => sum + n, 0)).toBe(TOTAL_AYAHS);
    expect(TOTAL_AYAHS).toBe(6236);
  });

  it("keeps the well-known counts right", () => {
    expect(SURAH_AYAH_COUNTS[0]).toBe(7); // الفاتحة
    expect(SURAH_AYAH_COUNTS[1]).toBe(286); // البقرة
    expect(SURAH_AYAH_COUNTS[35]).toBe(83); // يس
    expect(SURAH_AYAH_COUNTS[111]).toBe(4); // الإخلاص
    expect(SURAH_AYAH_COUNTS[113]).toBe(6); // الناس
  });
});

describe("wird progress", () => {
  it("counts from the first ayah of the mushaf", () => {
    expect(globalAyahIndex({ surahNumber: 1, ayahNumberInSurah: 1 })).toBe(1);
    expect(globalAyahIndex({ surahNumber: 2, ayahNumberInSurah: 1 })).toBe(8);
    expect(globalAyahIndex({ surahNumber: 114, ayahNumberInSurah: 6 })).toBe(TOTAL_AYAHS);
  });

  it("turns a plan into a daily target in juz", () => {
    expect(dailyTargetJuz(30)).toBe(1);
    expect(dailyTargetJuz(60)).toBe(0.5);
  });

  it("knows which juz a position falls in", () => {
    expect(JUZ_STARTS).toHaveLength(30);
    expect(juzAt({ surahNumber: 1, ayahNumberInSurah: 1 })).toBe(1);
    expect(juzAt({ surahNumber: 2, ayahNumberInSurah: 141 })).toBe(1);
    expect(juzAt({ surahNumber: 2, ayahNumberInSurah: 142 })).toBe(2);
    // يسٓ ٢٨ هي بداية الجزء ٢٣، ويسٓ ٢ قبلها في الجزء ٢٢.
    expect(juzAt({ surahNumber: 36, ayahNumberInSurah: 2 })).toBe(22);
    expect(juzAt({ surahNumber: 36, ayahNumberInSurah: 28 })).toBe(23);
    expect(juzAt({ surahNumber: 114, ayahNumberInSurah: 6 })).toBe(30);
  });

  it("reads zero progress before a position is set", () => {
    const state = startWird(30, new Date("2026-12-12T06:00:00Z"));
    const progress = wirdProgress(state, new Date("2026-12-12T09:00:00Z"));
    expect(progress.read).toBe(0);
    expect(progress.remaining).toBe(TOTAL_AYAHS);
    expect(progress.percent).toBe(0);
  });

  it("reports the position, what is left and whether the reader is behind", () => {
    const started = new Date("2026-12-01T06:00:00Z");
    const state = withPosition(
      startWird(30, started),
      { surahNumber: 2, ayahNumberInSurah: 142, englishName: "Al-Baqara", surahName: "البقرة" },
      started
    );
    const progress = wirdProgress(state, new Date("2026-12-06T09:00:00Z"));
    expect(progress.read).toBe(149);
    expect(progress.remaining).toBe(TOTAL_AYAHS - 149);
    expect(progress.juz).toBe(2);
    expect(progress.dailyJuz).toBe(1);
    // خمسة أيام مرّت والورد جزء في اليوم، والقارئ لسه في الجزء ٢، يعني متأخر.
    expect(progress.behindByDays).toBeGreaterThan(0);
  });

  it("does not go past the end of the mushaf", () => {
    const state = withPosition(startWird(60), {
      surahNumber: 114,
      ayahNumberInSurah: 6,
      englishName: "An-Nas",
      surahName: "الناس",
    });
    const progress = wirdProgress(state);
    expect(progress.remaining).toBe(0);
    expect(progress.juz).toBe(30);
    expect(progress.percent).toBeGreaterThan(99);
  });
});

describe("wird storage", () => {
  it("saves and reads back a plan", () => {
    const storage = memoryStorage();
    const state = withPosition(startWird(60), {
      surahNumber: 36,
      ayahNumberInSurah: 2,
      englishName: "Ya-Sin",
      surahName: "يسٓ",
    });
    saveWird(state, storage);
    expect(storage.map.get(WIRD_STORAGE_KEY)).toBeTruthy();
    const loaded = loadWird(storage);
    expect(loaded?.days).toBe(60);
    expect(loaded?.position?.surahNumber).toBe(36);
  });

  it("ignores a plan that is not 30 or 60 days", () => {
    const storage = memoryStorage();
    storage.setItem(WIRD_STORAGE_KEY, JSON.stringify({ days: 45, startedAt: new Date().toISOString() }));
    expect(loadWird(storage)).toBeNull();
  });

  it("survives broken storage", () => {
    const storage = memoryStorage();
    storage.setItem(WIRD_STORAGE_KEY, "{not json");
    expect(loadWird(storage)).toBeNull();
    expect(loadWird(undefined)).toBeNull();
  });

  it("drops a position that points outside the mushaf", () => {
    const storage = memoryStorage();
    storage.setItem(
      WIRD_STORAGE_KEY,
      JSON.stringify({
        days: 30,
        startedAt: "2026-12-01T00:00:00.000Z",
        position: { surahNumber: 300, ayahNumberInSurah: 1, englishName: "x", surahName: "x" },
      })
    );
    const loaded: WirdState | null = loadWird(storage);
    expect(loaded?.position).toBeNull();
  });
});
