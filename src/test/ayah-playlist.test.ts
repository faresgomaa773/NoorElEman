import { describe, it, expect } from "vitest";
import { buildAyahPlaylist, buildOfflineAyahUrls } from "../lib/quranAndQuizUtils";

// Per-ayah audio is what makes the highlight exact. These are the pieces that
// silently break it: the global ayah number, the order, and the fallbacks.

const ayahs = [
  { number: 1, numberInSurah: 1 },
  { number: 2, numberInSurah: 2 },
  { number: 3, numberInSurah: 3 },
];

describe("ayah playlist", () => {
  it("builds one item per ayah, in order, keyed by the global ayah number", () => {
    const playlist = buildAyahPlaylist(ayahs, "ar.husary");
    expect(playlist).toHaveLength(3);
    expect(playlist.map((p) => p.numberInSurah)).toEqual([1, 2, 3]);
    expect(playlist[0].audio).toBe("https://cdn.islamic.network/quran/audio/128/ar.husary/1.mp3");
    expect(playlist[2].audio).toBe("https://cdn.islamic.network/quran/audio/128/ar.husary/3.mp3");
  });

  it("keeps fallbacks after the primary url", () => {
    const [first] = buildAyahPlaylist(ayahs, "ar.alafasy");
    expect(first.audioUrls.some((u) => u.includes("/64/"))).toBe(true);
    expect(first.audioUrls.some((u) => u.includes("ar.husary"))).toBe(true);
  });

  it("drops ayahs without a usable global number", () => {
    const playlist = buildAyahPlaylist(
      [
        { number: 0, numberInSurah: 1 },
        { number: 6237, numberInSurah: 2 },
        { number: 5, numberInSurah: 3 },
      ],
      "ar.husary"
    );
    expect(playlist.map((p) => p.numberInSurah)).toEqual([3]);
  });
});

describe("offline per-ayah urls", () => {
  it("builds one file per ayah from a source that allows the browser to cache it", () => {
    const urls = buildOfflineAyahUrls(2, [{ numberInSurah: 1 }, { numberInSurah: 255 }], "ar.husary");
    expect(urls).toEqual([
      "https://everyayah.com/data/Husary_128kbps/002001.mp3",
      "https://everyayah.com/data/Husary_128kbps/002255.mp3",
    ]);
  });

  it("returns nothing for a reciter with no offline source instead of guessing a url", () => {
    expect(buildOfflineAyahUrls(1, [{ numberInSurah: 1 }], "ar.husarymujawwad")).toEqual([]);
  });
});
