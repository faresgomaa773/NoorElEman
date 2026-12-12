/**
 * تحميل صوت السورة للاستماع أوفلاين، عبر Cache API اللي المتصفح بيوفره أصلًا
 * (نفس اللي السيرفس ووركر بيستخدمه)، من غير أي مكتبة جديدة.
 */

export const AUDIO_CACHE_NAME = "noor-surah-audio-v1";

type CacheLike = {
  match: (request: string) => Promise<unknown>;
  put: (request: string, response: unknown) => Promise<void>;
  delete: (request: string) => Promise<boolean>;
  keys: () => Promise<readonly (string | { url?: string })[]>;
};

type CacheStorageLike = {
  open: (name: string) => Promise<CacheLike>;
};

const defaultStorage = (): CacheStorageLike | undefined =>
  typeof window !== "undefined" && "caches" in window ? (window.caches as unknown as CacheStorageLike) : undefined;

/** المفتاح اللي بنخزّن بيه الرابط، عشان نعرف نلاقيه ونمسحه بعدين. */
export function audioCacheKey(url: string): string {
  return `/__offline-audio/${encodeURIComponent(url.trim())}`;
}

export function formatMegabytes(bytes: number): string {
  if (!Number.isFinite(bytes) || bytes <= 0) return "٠ ميجا";
  const mb = bytes / (1024 * 1024);
  return `${mb.toFixed(1)} ميجا`;
}

export async function isAudioCached(
  url: string,
  storage: CacheStorageLike | undefined = defaultStorage()
): Promise<boolean> {
  if (!storage || !url) return false;
  try {
    const cache = await storage.open(AUDIO_CACHE_NAME);
    const hit = await cache.match(audioCacheKey(url));
    return Boolean(hit);
  } catch {
    return false;
  }
}

export async function readDownloadedAudio(url: string): Promise<Blob | null> {
  if (!url || typeof caches === "undefined") return null;
  try {
    const cached = await (await caches.open(AUDIO_CACHE_NAME)).match(audioCacheKey(url));
    if (!cached) return null;
    const blob = await cached.blob();
    return blob.size > 0 ? blob : null;
  } catch {
    return null;
  }
}

export async function downloadAudio(
  url: string,
  storage: CacheStorageLike | undefined = defaultStorage()
): Promise<"cached" | "failed"> {
  if (!storage || !url) return "failed";
  try {
    const response = await fetch(url);
    if (response.status !== 200 || !response.headers.get("content-type")?.startsWith("audio/")) return "failed";
    const cache = await storage.open(AUDIO_CACHE_NAME);
    await cache.put(audioCacheKey(url), response);
    return "cached";
  } catch {
    return "failed";
  }
}

export async function removeAudio(
  url: string,
  storage: CacheStorageLike | undefined = defaultStorage()
): Promise<void> {
  if (!storage || !url) return;
  try {
    const cache = await storage.open(AUDIO_CACHE_NAME);
    await cache.delete(audioCacheKey(url));
  } catch {
    // لا شيء: لو المسح فشل، الملف بيفضل متاح أوفلاين وده مش مشكلة.
  }
}

export async function listCachedAudio(
  storage: CacheStorageLike | undefined = defaultStorage()
): Promise<string[]> {
  if (!storage) return [];
  try {
    const cache = await storage.open(AUDIO_CACHE_NAME);
    const keys = await cache.keys();
    return keys
      // المتصفح بيرجّع Request، والنسخة الوهمية في الاختبار بترجّع نص.
      .map((key) => new URL(typeof key === "string" ? key : key.url ?? "", "https://local.invalid").pathname)
      .filter((key) => key.startsWith("/__offline-audio/"))
      .map((key) => decodeURIComponent(key.replace("/__offline-audio/", "")));
  } catch {
    return [];
  }
}
