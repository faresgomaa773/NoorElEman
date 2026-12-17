import { describe, expect, it } from "vitest";
import {
  BOOKMARKS_STORAGE_KEY,
  LEGACY_FAVORITES_KEY,
  activeBookmarks,
  ayahRefId,
  bookmarkId,
  clearBookmarks,
  isBookmarked,
  migrateLegacyFavorites,
  parseAyahRefId,
  readBookmarks,
  removeBookmark,
  toggleBookmark,
  writeBookmarks,
  type Bookmark,
} from "../lib/bookmarks";

/** تخزين في الذاكرة بنفس واجهة localStorage، عشان الاختبار ما يعتمدش على المتصفح. */
const memoryStorage = () => {
  const map = new Map<string, string>();
  return {
    getItem: (key: string) => map.get(key) ?? null,
    setItem: (key: string, value: string) => void map.set(key, value),
    removeItem: (key: string) => void map.delete(key),
    map,
  };
};

const fixedNow = (iso: string) => () => new Date(iso);

describe("bookmark identity", () => {
  it("uses type:refId as the one id", () => {
    expect(bookmarkId({ type: "ayah", refId: "2:255" })).toBe("ayah:2:255");
    expect(bookmarkId({ type: "dua", refId: "dua-1" })).toBe("dua:dua-1");
    expect(ayahRefId(2, 255)).toBe("2:255");
  });

  it("reads an ayah reference and rejects anything else", () => {
    expect(parseAyahRefId("2:255")).toEqual({ surah: 2, ayah: 255 });
    expect(parseAyahRefId("114:6")).toEqual({ surah: 114, ayah: 6 });
    expect(parseAyahRefId("115:1")).toBeNull();
    expect(parseAyahRefId("0:1")).toBeNull();
    expect(parseAyahRefId("2:0")).toBeNull();
    expect(parseAyahRefId("dua-1")).toBeNull();
    expect(parseAyahRefId("2-255")).toBeNull();
  });
});

describe("legacy favourites migration", () => {
  const legacyPayload = JSON.stringify([
    {
      id: "azkar:azkar-m-1",
      sourceId: "azkar-m-1",
      type: "azkar",
      text: "نص محفوظ قديم",
      category: "morning",
      savedAt: "2026-01-02T03:04:05.000Z",
    },
    {
      id: "dua:dua-7",
      sourceId: "dua-7",
      type: "dua",
      text: "نص دعاء قديم",
      category: "أدعية قرآنية",
      savedAt: "2026-02-03T04:05:06.000Z",
    },
  ]);

  it("turns every saved item into a reference and keeps its savedAt", () => {
    const migrated = migrateLegacyFavorites(legacyPayload);
    expect(migrated).toEqual([
      { type: "azkar", refId: "azkar-m-1", savedAt: "2026-01-02T03:04:05.000Z" },
      { type: "dua", refId: "dua-7", savedAt: "2026-02-03T04:05:06.000Z" },
    ]);
  });

  it("drops the stored text: the reference is the record now", () => {
    const migrated = migrateLegacyFavorites(legacyPayload);
    for (const item of migrated) {
      expect(Object.keys(item).sort()).toEqual(["refId", "savedAt", "type"]);
    }
  });

  it("derives the reference from the old id when sourceId is missing", () => {
    const migrated = migrateLegacyFavorites(
      JSON.stringify([{ id: "hadith:bukhari-1", type: "hadith", text: "نص" }]),
      fixedNow("2026-04-01T00:00:00.000Z")
    );
    expect(migrated).toHaveLength(1);
    expect(migrated[0].refId).toBe("bukhari-1");
    // العنصر القديم من غير وقت حفظ بياخد وقت الترحيل نفسه، مش وقت عشوائي.
    expect(migrated[0].savedAt).toBe("2026-04-01T00:00:00.000Z");
  });

  it("survives broken payloads without inventing entries", () => {
    expect(migrateLegacyFavorites(null)).toEqual([]);
    expect(migrateLegacyFavorites("not json")).toEqual([]);
    expect(migrateLegacyFavorites("{}")).toEqual([]);
    expect(migrateLegacyFavorites(JSON.stringify([{ type: "nope", sourceId: "x" }]))).toEqual([]);
    expect(migrateLegacyFavorites(JSON.stringify([{ type: "dua" }]))).toEqual([]);
  });

  it("reads the old key once, writes the new one, and leaves the old data in place", () => {
    const storage = memoryStorage();
    storage.setItem(LEGACY_FAVORITES_KEY, legacyPayload);

    const first = readBookmarks(storage);
    expect(first).toHaveLength(2);
    expect(storage.getItem(BOOKMARKS_STORAGE_KEY)).not.toBeNull();
    // بلا فقدان بيانات: النسخة القديمة ما اتلمستش، وده دليل إن مفيش حاجة ضاعت.
    expect(storage.getItem(LEGACY_FAVORITES_KEY)).toBe(legacyPayload);

    const stored = JSON.parse(storage.getItem(BOOKMARKS_STORAGE_KEY) as string);
    expect(stored).toHaveLength(2);
    expect(stored[0].refId).toBe("azkar-m-1");
  });

  it("does not resurrect old favourites after the user clears them", () => {
    const storage = memoryStorage();
    storage.setItem(LEGACY_FAVORITES_KEY, legacyPayload);
    readBookmarks(storage);

    const cleared = clearBookmarks(readBookmarks(storage), fixedNow("2026-05-05T10:00:00.000Z"));
    writeBookmarks(cleared, storage);

    expect(readBookmarks(storage).filter((item) => !item.deletedAt)).toEqual([]);
    expect(activeBookmarks(readBookmarks(storage))).toEqual([]);
  });
});

describe("toggling and tombstones", () => {
  const empty: Bookmark[] = [];

  it("adds then removes, keeping a tombstone for sync", () => {
    const added = toggleBookmark(empty, { type: "ayah", refId: "2:255" }, fixedNow("2026-03-01T09:00:00.000Z"));
    expect(added.added).toBe(true);
    expect(added.items).toEqual([
      { type: "ayah", refId: "2:255", savedAt: "2026-03-01T09:00:00.000Z" },
    ]);
    expect(isBookmarked(added.items, { type: "ayah", refId: "2:255" })).toBe(true);

    const removed = toggleBookmark(added.items, { type: "ayah", refId: "2:255" }, fixedNow("2026-03-02T09:00:00.000Z"));
    expect(removed.added).toBe(false);
    expect(removed.items).toHaveLength(1);
    expect(removed.items[0].deletedAt).toBe("2026-03-02T09:00:00.000Z");
    expect(isBookmarked(removed.items, { type: "ayah", refId: "2:255" })).toBe(false);
    expect(activeBookmarks(removed.items)).toEqual([]);
  });

  it("brings an item back when it is saved again", () => {
    const added = toggleBookmark(empty, { type: "dua", refId: "dua-3" }, fixedNow("2026-03-01T09:00:00.000Z"));
    const removed = toggleBookmark(added.items, { type: "dua", refId: "dua-3" }, fixedNow("2026-03-02T09:00:00.000Z"));
    const back = toggleBookmark(removed.items, { type: "dua", refId: "dua-3" }, fixedNow("2026-03-03T09:00:00.000Z"));

    expect(back.added).toBe(true);
    expect(back.items).toHaveLength(1);
    expect(back.items[0].deletedAt).toBeUndefined();
    expect(back.items[0].savedAt).toBe("2026-03-03T09:00:00.000Z");
  });

  it("keeps the four types apart even when the refId is the same", () => {
    let items = toggleBookmark(empty, { type: "ayah", refId: "1:1" }, fixedNow("2026-03-01T09:00:00.000Z")).items;
    items = toggleBookmark(items, { type: "hadith", refId: "1:1" }, fixedNow("2026-03-01T09:01:00.000Z")).items;

    expect(activeBookmarks(items)).toHaveLength(2);
    expect(isBookmarked(items, { type: "ayah", refId: "1:1" })).toBe(true);
    expect(isBookmarked(items, { type: "hadith", refId: "1:1" })).toBe(true);
  });

  it("orders the list newest first", () => {
    let items = toggleBookmark(empty, { type: "azkar", refId: "azkar-m-1" }, fixedNow("2026-03-01T09:00:00.000Z")).items;
    items = toggleBookmark(items, { type: "azkar", refId: "azkar-e-1" }, fixedNow("2026-03-05T09:00:00.000Z")).items;
    items = toggleBookmark(items, { type: "ayah", refId: "18:10" }, fixedNow("2026-03-03T09:00:00.000Z")).items;

    expect(activeBookmarks(items).map((item) => bookmarkId(item))).toEqual([
      "azkar:azkar-e-1",
      "ayah:18:10",
      "azkar:azkar-m-1",
    ]);
  });

  it("removes by id and clears everything with tombstones", () => {
    let items = toggleBookmark(empty, { type: "dua", refId: "dua-1" }, fixedNow("2026-03-01T09:00:00.000Z")).items;
    items = toggleBookmark(items, { type: "dua", refId: "dua-2" }, fixedNow("2026-03-01T09:01:00.000Z")).items;

    const afterRemove = removeBookmark(items, "dua:dua-1", fixedNow("2026-03-04T09:00:00.000Z"));
    expect(activeBookmarks(afterRemove).map((item) => item.refId)).toEqual(["dua-2"]);

    const cleared = clearBookmarks(afterRemove, fixedNow("2026-03-06T09:00:00.000Z"));
    expect(activeBookmarks(cleared)).toEqual([]);
    expect(cleared).toHaveLength(2);
  });

  it("ignores junk written into storage by something else", () => {
    const storage = memoryStorage();
    storage.setItem(
      BOOKMARKS_STORAGE_KEY,
      JSON.stringify([
        { type: "ayah", refId: "2:255", savedAt: "2026-01-01T00:00:00.000Z" },
        { type: "quran", refId: "2:255", savedAt: "2026-01-01T00:00:00.000Z" },
        { type: "dua" },
        null,
        "نص",
      ])
    );
    const items = readBookmarks(storage);
    expect(items).toHaveLength(1);
    expect(bookmarkId(items[0])).toBe("ayah:2:255");
  });
});
