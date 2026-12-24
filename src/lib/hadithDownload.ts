import { readCachedContent, writeCachedContent } from "@/lib/content-cache";
import type { RawEditionApiResponse } from "@/lib/hadithBook";

/**
 * تنزيل كتاب حديث كامل مع تقدّم حقيقي.
 *
 * ليه مش `res.json()` مباشرة: الكتاب الكبير عدة ميجا، و`res.json()` بيستنى
 * الملف كله في الذاكرة قبل ما يرجّع حاجة، فالمستخدم بيشوف زرار ساكت. هنا
 * بنقرا الـstream ونبلّغ بالمستلم/الإجمالي، والنسخة بتتحفظ في IndexedDB عشان
 * القراءة تشتغل أوفلاين في الزيارة اللي بعدها.
 */

export const BOOK_CACHE_PREFIX = "hadith:";

export function bookCacheKey(edition: string): string {
  return `${BOOK_CACHE_PREFIX}${edition}`;
}

export function bookUrl(edition: string): string {
  return `https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/${edition}.min.json`;
}

export interface DownloadProgress {
  received: number;
  total: number | null;
}

export interface DownloadOptions {
  onProgress?: (progress: DownloadProgress) => void;
  signal?: AbortSignal;
}

/** نسخة محفوظة من غير شبكة، أو null لو مفيش. */
export function readDownloadedBook(edition: string): Promise<RawEditionApiResponse | null> {
  return readCachedContent<RawEditionApiResponse>(bookCacheKey(edition));
}

/**
 * ينزّل الكتاب ويحفظه، ويرجّع النسخة المحلّلة.
 * لو فيه نسخة محفوظة صالحة بيرجّعها على طول من غير شبكة.
 */
export async function downloadBook(
  edition: string,
  { onProgress, signal }: DownloadOptions = {},
): Promise<RawEditionApiResponse> {
  const cached = await readDownloadedBook(edition);
  if (cached) {
    onProgress?.({ received: 0, total: null });
    return cached;
  }

  const response = await fetch(bookUrl(edition), { signal });
  if (!response.ok) {
    throw new Error(`تعذّر تنزيل الكتاب (${response.status})`);
  }

  const totalHeader = Number(response.headers.get("content-length") ?? "");
  const total = Number.isFinite(totalHeader) && totalHeader > 0 ? totalHeader : null;

  let text: string;
  if (response.body) {
    const reader = response.body.getReader();
    const decoder = new TextDecoder();
    let received = 0;
    let acc = "";
    for (;;) {
      const { done, value } = await reader.read();
      if (done) break;
      received += value.byteLength;
      acc += decoder.decode(value, { stream: true });
      onProgress?.({ received, total });
    }
    acc += decoder.decode();
    text = acc;
  } else {
    text = await response.text();
  }

  const data = JSON.parse(text) as RawEditionApiResponse;
  await writeCachedContent(bookCacheKey(edition), data);
  return data;
}

/** حجم مقروء للعين من عدد بايت. */
export function formatBytes(bytes: number): string {
  if (bytes >= 1024 * 1024) return `${(bytes / (1024 * 1024)).toFixed(1)} ميجا`;
  if (bytes >= 1024) return `${Math.round(bytes / 1024)} كيلو`;
  return `${bytes} بايت`;
}
