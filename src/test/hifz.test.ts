import { describe, expect, it } from "vitest";
import {
  addHifzItem,
  hideWords,
  HIFZ_STORAGE_KEY,
  hifzId,
  loadHifzList,
  removeHifzItem,
  reviewQueue,
  saveHifzList,
  splitWords,
  type HifzItem,
} from "../lib/hifz";

const memoryStorage = () => {
  const map = new Map<string, string>();
  return {
    getItem: (k: string) => map.get(k) ?? null,
    setItem: (k: string, v: string) => void map.set(k, v),
    removeItem: (k: string) => void map.delete(k),
    map,
  };
};

const item = (ayah: number, addedAt: string): HifzItem => ({
  id: hifzId(2, ayah),
  surahNumber: 2,
  surahName: "البقرة",
  englishName: "Al-Baqara",
  ayahNumberInSurah: ayah,
  text: "نص",
  addedAt,
});

describe("hifz hiding", () => {
  const words = splitWords("اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ");

  it("shows everything at level zero", () => {
    expect(hideWords(words, 0).every((w) => !w.hidden)).toBe(true);
  });

  it("hides from the end of the ayah first", () => {
    const hidden = hideWords(words, 50);
    expect(hidden[0].hidden).toBe(false);
    expect(hidden[hidden.length - 1].hidden).toBe(true);
  });

  it("hides every word at test level", () => {
    expect(hideWords(words, 100).every((w) => w.hidden)).toBe(true);
  });

  it("can leave the first word as a prompt", () => {
    const hidden = hideWords(words, 100, true);
    expect(hidden[0].hidden).toBe(false);
    expect(hidden.slice(1).every((w) => w.hidden)).toBe(true);
  });

  it("hides at least one word once a level is chosen", () => {
    expect(hideWords(["واحد", "اثنان"], 25).filter((w) => w.hidden)).toHaveLength(1);
  });
});

describe("hifz review list", () => {
  it("adds an ayah once", () => {
    const once = addHifzItem([], { surahNumber: 2, surahName: "البقرة", englishName: "Al-Baqara", ayahNumberInSurah: 255, text: "نص" });
    expect(once).toHaveLength(1);
    expect(once[0].id).toBe("2:255");
    const twice = addHifzItem(once, { surahNumber: 2, surahName: "البقرة", englishName: "Al-Baqara", ayahNumberInSurah: 255, text: "نص" });
    expect(twice).toHaveLength(1);
  });

  it("removes and orders by age", () => {
    const list = [item(2, "2026-12-02T00:00:00.000Z"), item(1, "2026-12-01T00:00:00.000Z")];
    expect(reviewQueue(list).map((i) => i.id)).toEqual(["2:1", "2:2"]);
    expect(removeHifzItem(list, "2:1")).toHaveLength(1);
  });

  it("round-trips through storage and ignores junk", () => {
    const storage = memoryStorage();
    saveHifzList([item(3, "2026-12-01T00:00:00.000Z")], storage);
    expect(storage.map.get(HIFZ_STORAGE_KEY)).toBeTruthy();
    expect(loadHifzList(storage)).toHaveLength(1);
    storage.setItem(HIFZ_STORAGE_KEY, "[]");
    expect(loadHifzList(storage)).toHaveLength(0);
    storage.setItem(HIFZ_STORAGE_KEY, "{oops");
    expect(loadHifzList(storage)).toHaveLength(0);
    expect(loadHifzList(undefined)).toHaveLength(0);
  });
});
