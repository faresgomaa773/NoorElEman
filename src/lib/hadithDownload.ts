import {
  deleteCachedContentStrict,
  readCachedContent,
  writeCachedContent,
  writeCachedContentStrict,
} from "@/lib/content-cache";
import type { RawEditionApiResponse } from "@/lib/hadithBook";

/**
 * تنزيل كتاب حديث كامل مع تقدّم حقيقي.
 *
 * ليه مش `res.json()` مباشرة: الكتاب الكبير عدة ميجا، و`res.json()` بيستنى
 * الملف كله في الذاكرة قبل ما يرجّع حاجة، فالمستخدم بيشوف زرار ساكت. هنا
 * بنقرا الـstream ونبلّغ بالمستلم/الإجمالي، والنسخة بتتحفظ في IndexedDB عشان
 * القراءة تشتغل أوفلاين في الزيارة اللي بعدها.
 */

/**
 * مفتاح التنزيل المتعمّد — **منفصل** عن كاش القراءة التلقائي
 * (`hadith:<edition>` في content-cache، صلاحية ٣٠ يوم).
 *
 * السبب: فتح الكتاب أونلاين بيكتب كاش تلقائي، وده مش «المستخدم نزّل الكتاب».
 * وكمان التنزيل المتعمّد المفروض ما يبطلش بعد ٣٠ يوم — المستخدم طلبه.
 */
export const BOOK_DOWNLOAD_PREFIX = "noor-download:";

export function bookCacheKey(edition: string): string {
  return `${BOOK_DOWNLOAD_PREFIX}${edition}`;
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

/** نسخة منزّلة من غير شبكة، أو null لو مفيش. من غير صلاحية انتهاء. */
export function readDownloadedBook(edition: string): Promise<RawEditionApiResponse | null> {
  return readCachedContent<RawEditionApiResponse>(bookCacheKey(edition), { maxAgeMs: null });
}

/**
 * تحميل الكتاب **للقراءة**: مش تنزيل.
 *
 * الفرق مهم: لو فتحت الكتاب أونلاين ده مش معناه إن المستخدم نزّله. فالمسار ده
 * بيقرا كاش القراءة التلقائي (`hadith:<edition>`) أو النسخة اللي المستخدم
 * نزّلها بنفسه، ولو مفيش بينزّل ويكتب في الكاش التلقائي **بس** — عشان شارة
 * «محفوظ على جهازك» تفضل معناها إن المستخدم طلبه.
 */
export async function loadBookForReading(edition: string): Promise<RawEditionApiResponse> {
  const cached = await readCachedContent<RawEditionApiResponse>(`hadith:${edition}`);
  if (cached) return cached;

  const downloaded = await readDownloadedBook(edition);
  if (downloaded) return downloaded;

  const res = await fetch(bookUrl(edition));
  if (!res.ok) throw new Error(`تعذّر تنزيل الكتاب (${edition})`);
  const data = (await res.json()) as RawEditionApiResponse;
  void writeCachedContent(`hadith:${edition}`, data);
  return data;
}

/**
 * يمسح النسخة المنزّلة ويرمي لو المسح فشل — عشان «تم المسح» ما تطلعش كذبة.
 */
export async function deleteDownloadedBook(edition: string): Promise<void> {
  await deleteCachedContentStrict(bookCacheKey(edition));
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
  // كتابة صارمة: لو المساحة مش كفاية أو IndexedDB مقفول، المستخدم لازم يعرف
  // إن الكتاب **مش** محفوظ، مش يشوف «محفوظ على جهازك» وهو مش محفوظ.
  try {
    await writeCachedContentStrict(bookCacheKey(edition), data);
  } catch {
    throw new Error("الكتاب اتنزّل بس مش قادر أحفظه على الجهاز — المساحة ممكن تكون خلصت");
  }
  return data;
}

/** حجم مقروء للعين من عدد بايت. */
export function formatBytes(bytes: number): string {
  if (bytes >= 1024 * 1024) return `${(bytes / (1024 * 1024)).toFixed(1)} ميجا`;
  if (bytes >= 1024) return `${Math.round(bytes / 1024)} كيلو`;
  return `${bytes} بايت`;
}
