/// <reference lib="webworker" />
import { parseCompleteBookResponse } from "@/lib/hadithBook";
import type { HadithBookCollection } from "@/data/hadithData";
import { downloadBook, readDownloadedBook } from "@/lib/hadithDownload";
import { buildBookIndex, queryBook, type BookContent, type BookIndex } from "@/lib/hadithBookQuery";
import type { BookWorkerRequest, BookWorkerResponse } from "@/lib/hadithBookClient";

/**
 * عامل (Web Worker) بيحتفظ بالكتاب كامل وبيخدم الصفحات والبحث.
 *
 * ليه مش بيرجّع الكتاب كله: قياس على البخاري (٨٫٩٧ ميجا / ٧٥٨٠ حديث) طلّع
 * إن استقبال الكتاب كله على الـmain thread بيكلّف ٢٩–٣٩ مللي — يعني نفس
 * تكلفة التحويل اللي كنا بنهرّب منه. استقبال صفحة واحدة (٣٠ حديث +
 * الأقسام) بيكلّف ٠٫١٥ مللي.
 *
 * فالكتاب بيفضل هنا، والصفحة بتطلب: «الباب كذا، بحث بكذا، صفحة كذا».
 */
const worker = self as unknown as DedicatedWorkerGlobalScope;

interface LoadedBook {
  content: BookContent;
  index: BookIndex;
}

const books = new Map<string, LoadedBook>();
// طلبين في نفس اللحظة (StrictMode/دبل كليك) لازم ينزّلوا الكتاب مرة واحدة:
// بنحتفظ بالوعد نفسه مش بالنتيجة بس.
const loading = new Map<string, Promise<LoadedBook>>();

async function loadBook(book: HadithBookCollection): Promise<LoadedBook> {
  const existing = books.get(book.edition);
  if (existing) return existing;
  const inFlight = loading.get(book.edition);
  if (inFlight) return inFlight;

  const promise = (async () => {
    const raw = (await readDownloadedBook(book.edition)) ?? (await downloadBook(book.edition));
    const content = parseCompleteBookResponse(book, raw);
    const loaded: LoadedBook = { content, index: buildBookIndex(book.edition, content) };
    books.set(book.edition, loaded);
    return loaded;
  })();

  loading.set(book.edition, promise);
  try {
    return await promise;
  } finally {
    loading.delete(book.edition);
  }
}

worker.onmessage = async (event: MessageEvent<BookWorkerRequest>) => {
  const request = event.data;
  try {
    if (request.kind === "load") {
      const { content } = await loadBook(request.book);
      const response: BookWorkerResponse = {
        id: request.id,
        ok: true,
        loaded: { sections: content.sections, totalHadiths: content.hadiths.length },
      };
      worker.postMessage(response);
      return;
    }

    const { content, index } = await loadBook(request.book);
    const result = queryBook(request.book.edition, content, index, request.query);
    const response: BookWorkerResponse = { id: request.id, ok: true, result };
    worker.postMessage(response);
  } catch (error) {
    const response: BookWorkerResponse = {
      id: request.id,
      ok: false,
      error: error instanceof Error ? error.message : "تعذّر تجهيز الكتاب",
    };
    worker.postMessage(response);
  }
};
