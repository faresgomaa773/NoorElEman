/**
 * المفضلة الموحّدة: نموذج واحد للموقع والتطبيق.
 *
 * بنحفظ مرجع العنصر مش نسخته: (type, refId) هي الهوية الثابتة، والنص بيتحل
 * وقت العرض من مصدره. كده نفس الآية/الذكر/الدعاء/الحديث هو نفس العنصر في
 * المنصتين، والمزامنة بعدين مش محتاجة ترحيل تاني.
 *
 * savedAt وقت الحفظ. deletedAt موجود عشان الحذف يتزامن: العنصر المحذوف بيفضل
 * كأثر (tombstone) في التخزين، ومش بيظهر في أي واجهة.
 */

export type BookmarkType = "ayah" | "azkar" | "dua" | "hadith";

export interface Bookmark {
  type: BookmarkType;
  /** مرجع العنصر في مصدره: "2:255" للآية، أو id الذكر/الدعاء/الحديث. */
  refId: string;
  /** وقت الحفظ بصيغة ISO. */
  savedAt: string;
  /** وقت الحذف بصيغة ISO؛ موجود يعني العنصر محذوف. */
  deletedAt?: string;
}

export interface BookmarkTarget {
  type: BookmarkType;
  refId: string;
}

/** مفتاح التخزين الجديد. المفتاح القديم بيتقرأ مرة واحدة للترحيل ومش بيتمسح. */
export const BOOKMARKS_STORAGE_KEY = "al_noor_bookmarks_v2";
export const LEGACY_FAVORITES_KEY = "al_noor_favorites_v1";
export const BOOKMARKS_CHANGE_EVENT = "al-noor-bookmarks-change";

export const BOOKMARK_TYPES: readonly BookmarkType[] = ["ayah", "azkar", "dua", "hadith"];

type ReadStorage = Pick<Storage, "getItem">;
type WriteStorage = Pick<Storage, "setItem">;

function defaultStorage(): Storage | undefined {
  return typeof window !== "undefined" ? window.localStorage : undefined;
}

export function isBookmarkType(value: unknown): value is BookmarkType {
  return typeof value === "string" && (BOOKMARK_TYPES as readonly string[]).includes(value);
}

/** هوية العنصر الواحدة المستخدمة في الواجهات والاختبارات. */
export function bookmarkId(target: BookmarkTarget): string {
  return `${target.type}:${target.refId}`;
}

export function ayahRefId(surah: number, ayah: number): string {
  return `${surah}:${ayah}`;
}

/** "2:255" → {surah: 2, ayah: 255}. أي شكل تاني بيرجع null. */
export function parseAyahRefId(refId: string): { surah: number; ayah: number } | null {
  const match = /^(\d{1,3}):(\d{1,3})$/.exec(refId.trim());
  if (!match) return null;
  const surah = Number(match[1]);
  const ayah = Number(match[2]);
  if (!Number.isInteger(surah) || surah < 1 || surah > 114) return null;
  if (!Number.isInteger(ayah) || ayah < 1) return null;
  return { surah, ayah };
}

function isIsoDate(value: unknown): value is string {
  if (typeof value !== "string" || value.length < 10) return false;
  return !Number.isNaN(Date.parse(value));
}

/** بيقرا عنصر مخزّن ويتأكد إنه سليم؛ أي حاجة ناقصة بترجع null. */
export function normaliseBookmark(raw: unknown): Bookmark | null {
  if (!raw || typeof raw !== "object") return null;
  const item = raw as Partial<Bookmark>;
  if (!isBookmarkType(item.type)) return null;
  if (typeof item.refId !== "string" || item.refId.trim() === "") return null;
  const bookmark: Bookmark = {
    type: item.type,
    refId: item.refId.trim(),
    savedAt: isIsoDate(item.savedAt) ? item.savedAt : new Date(0).toISOString(),
  };
  if (isIsoDate(item.deletedAt)) bookmark.deletedAt = item.deletedAt;
  return bookmark;
}

/**
 * ترحيل المفضلة القديمة (نسخة الويب الأولى) للنموذج الموحّد.
 *
 * القديم كان بيحفظ نسخة كاملة من النص في `al_noor_favorites_v1`، والأنواع
 * فيه أذكار/أدعية/أحاديث بس. بنحوّل كل عنصر لمرجع، وبنحافظ على وقت الحفظ.
 */
export function migrateLegacyFavorites(
  raw: string | null,
  now: () => Date = () => new Date()
): Bookmark[] {
  if (!raw) return [];
  let parsed: unknown;
  try {
    parsed = JSON.parse(raw);
  } catch {
    return [];
  }
  if (!Array.isArray(parsed)) return [];

  const migrated: Bookmark[] = [];
  const seen = new Set<string>();

  for (const entry of parsed) {
    if (!entry || typeof entry !== "object") continue;
    const item = entry as Record<string, unknown>;
    const type = item.type;
    if (!isBookmarkType(type) || type === "ayah") continue;

    let refId: unknown = item.sourceId;
    if (typeof refId !== "string" || refId.trim() === "") {
      const legacyId = typeof item.id === "string" ? item.id : "";
      const colon = legacyId.indexOf(":");
      refId = colon > 0 ? legacyId.slice(colon + 1) : "";
    }
    if (typeof refId !== "string" || refId.trim() === "") continue;

    const target: BookmarkTarget = { type, refId: refId.trim() };
    const id = bookmarkId(target);
    if (seen.has(id)) continue;
    seen.add(id);

    migrated.push({
      type,
      refId: target.refId,
      savedAt: isIsoDate(item.savedAt) ? item.savedAt : now().toISOString(),
    });
  }

  return migrated;
}

function parseStoredBookmarks(raw: string | null): Bookmark[] {
  if (!raw) return [];
  let parsed: unknown;
  try {
    parsed = JSON.parse(raw);
  } catch {
    return [];
  }
  if (!Array.isArray(parsed)) return [];
  const items: Bookmark[] = [];
  const seen = new Set<string>();
  for (const entry of parsed) {
    const bookmark = normaliseBookmark(entry);
    if (!bookmark) continue;
    const id = bookmarkId(bookmark);
    if (seen.has(id)) continue;
    seen.add(id);
    items.push(bookmark);
  }
  return items;
}

/**
 * قراءة المفضلة من التخزين. لو النسخة الجديدة مش موجودة والقديمة موجودة،
 * بترحّل مرة واحدة وبتكتب النسخة الجديدة، والقديمة بتفضل زي ما هي (احتياطي
 * ومصدر إثبات إن مفيش بيانات ضاعت).
 */
export function readBookmarks(storage: ReadStorage | undefined = defaultStorage()): Bookmark[] {
  if (!storage) return [];

  let current: string | null = null;
  let legacy: string | null = null;
  try {
    current = storage.getItem(BOOKMARKS_STORAGE_KEY);
    legacy = storage.getItem(LEGACY_FAVORITES_KEY);
  } catch {
    return [];
  }

  if (current === null && legacy !== null) {
    const migrated = migrateLegacyFavorites(legacy);
    const writable = storage as Partial<WriteStorage>;
    if (typeof writable.setItem === "function") {
      try {
        (writable as WriteStorage).setItem(BOOKMARKS_STORAGE_KEY, JSON.stringify(migrated));
      } catch {
        // مساحة ممتلئة: بنرجّع المُرحّل في الذاكرة، والمحاولة تتكرر في القراءة الجاية.
      }
    }
    return migrated;
  }

  return parseStoredBookmarks(current);
}

export function writeBookmarks(
  items: Bookmark[],
  storage: WriteStorage | undefined = defaultStorage()
): Bookmark[] {
  if (storage) {
    try {
      storage.setItem(BOOKMARKS_STORAGE_KEY, JSON.stringify(items));
    } catch {
      // مساحة ممتلئة أو وضع خاص: المفضلة بتفضل شغالة في الذاكرة.
    }
  }
  return items;
}

/** العناصر الظاهرة: اللي لسه محفوظة، الأحدث الأول. */
export function activeBookmarks(items: Bookmark[]): Bookmark[] {
  return items
    .filter((item) => !item.deletedAt)
    .slice()
    .sort((a, b) => Date.parse(b.savedAt) - Date.parse(a.savedAt));
}

export function findBookmark(items: Bookmark[], target: BookmarkTarget): Bookmark | undefined {
  const id = bookmarkId(target);
  return items.find((item) => bookmarkId(item) === id);
}

export function isBookmarked(
  items: Bookmark[],
  target: BookmarkTarget
): boolean {
  const found = findBookmark(items, target);
  return Boolean(found && !found.deletedAt);
}

/** بيضيف أو بيشيل (كأثر محذوف). بيرجّع القايمة الجديدة والحالة بعد التغيير. */
export function toggleBookmark(
  items: Bookmark[],
  target: BookmarkTarget,
  now: () => Date = () => new Date()
): { items: Bookmark[]; added: boolean } {
  const id = bookmarkId(target);
  const timestamp = now().toISOString();
  const existing = items.find((item) => bookmarkId(item) === id);

  if (!existing) {
    return { items: [...items, { ...target, savedAt: timestamp }], added: true };
  }

  if (existing.deletedAt) {
    const restored: Bookmark = { type: target.type, refId: target.refId, savedAt: timestamp };
    return {
      items: items.map((item) => (bookmarkId(item) === id ? restored : item)),
      added: true,
    };
  }

  return {
    items: items.map((item) =>
      bookmarkId(item) === id ? { ...item, deletedAt: timestamp } : item
    ),
    added: false,
  };
}

export function removeBookmark(
  items: Bookmark[],
  id: string,
  now: () => Date = () => new Date()
): Bookmark[] {
  const timestamp = now().toISOString();
  return items.map((item) =>
    bookmarkId(item) === id && !item.deletedAt ? { ...item, deletedAt: timestamp } : item
  );
}

export function clearBookmarks(
  items: Bookmark[],
  now: () => Date = () => new Date()
): Bookmark[] {
  const timestamp = now().toISOString();
  return items.map((item) => (item.deletedAt ? item : { ...item, deletedAt: timestamp }));
}
