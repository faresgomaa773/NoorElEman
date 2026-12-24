import { del, get, set } from "idb-keyval";

/**
 * IndexedDB cache for large content payloads (a complete hadith book is a few
 * megabytes, which localStorage cannot hold). React Query keeps the in-memory
 * copy for the session; this keeps it across visits and gives the service
 * worker something to serve offline.
 */
const PREFIX = "noor-content:";
const MAX_AGE_MS = 1000 * 60 * 60 * 24 * 30;

interface CachedPayload<T> {
  savedAt: number;
  data: T;
}

export interface ReadOptions {
  /** `null` يعني من غير صلاحية انتهاء (تنزيل متعمّد). */
  maxAgeMs?: number | null;
}

export async function readCachedContent<T>(
  key: string,
  { maxAgeMs = MAX_AGE_MS }: ReadOptions = {},
): Promise<T | null> {
  try {
    const entry = await get<CachedPayload<T>>(PREFIX + key);
    if (!entry) return null;
    if (maxAgeMs !== null && Date.now() - entry.savedAt > maxAgeMs) return null;
    return entry.data;
  } catch {
    // Private mode or a blocked database: behave as a cache miss.
    return null;
  }
}

/**
 * نسخة بترمي لو الكتابة فشلت.
 *
 * `writeCachedContent` بتاكل الخطأ عن قصد (الكاش التلقائي مش حرج)، لكن
 * التنزيل المتعمّد لازم يقول للمستخدم الحقيقة: لو المساحة مش كفاية أو
 * IndexedDB مقفول، «محفوظ على جهازك» تبقى كذبة.
 */
export async function writeCachedContentStrict<T>(key: string, data: T): Promise<void> {
  await set(PREFIX + key, { savedAt: Date.now(), data });
}

/** حذف بيرمي لو فشل، عشان «امسح» ما تقولش تم وهي لسه موجودة. */
export async function deleteCachedContentStrict(key: string): Promise<void> {
  await del(PREFIX + key);
}

export async function writeCachedContent<T>(key: string, data: T): Promise<void> {
  try {
    await set(PREFIX + key, { savedAt: Date.now(), data });
  } catch {
    // Quota or private mode: the page still works, it just will not cache.
  }
}
