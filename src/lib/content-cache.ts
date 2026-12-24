import { get, set } from "idb-keyval";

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

export async function readCachedContent<T>(key: string): Promise<T | null> {
  try {
    const entry = await get<CachedPayload<T>>(PREFIX + key);
    if (!entry) return null;
    if (Date.now() - entry.savedAt > MAX_AGE_MS) return null;
    return entry.data;
  } catch {
    // Private mode or a blocked database: behave as a cache miss.
    return null;
  }
}

export async function writeCachedContent<T>(key: string, data: T): Promise<void> {
  try {
    await set(PREFIX + key, { savedAt: Date.now(), data });
  } catch {
    // Quota or private mode: the page still works, it just will not cache.
  }
}

/** حذف نسخة محفوظة (زر «امسح التنزيل»). */
export async function deleteCachedContent(key: string): Promise<void> {
  try {
    const { del } = await import("idb-keyval");
    await del(PREFIX + key);
  } catch {
    // Private mode or a blocked database: nothing to delete.
  }
}

/** هل فيه نسخة محفوظة صالحة للمفتاح ده؟ */
export async function hasCachedContent(key: string): Promise<boolean> {
  return (await readCachedContent<unknown>(key)) !== null;
}
