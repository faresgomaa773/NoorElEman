import { parseCompleteBookResponse } from "@/lib/hadithBook";
import type { HadithBookCollection, HadithBookSection } from "@/data/hadithData";
import { downloadBook, readDownloadedBook } from "@/lib/hadithDownload";
import {
  buildBookIndex,
  queryBook,
  type BookContent,
  type BookIndex,
  type BookQuery,
  type BookQueryResult,
} from "@/lib/hadithBookQuery";

/**
 * واجهة صفحة الحديث مع العامل: تحميل الكتاب مرة، وبعدها صفحات وبحث.
 *
 * العامل بيحتفظ بالكتاب كامل ويرجّع صفحة واحدة بس (٣٠ حديث + الأقسام)،
 * فتكلفة الـmain thread بتفضل ثابتة مهما كبر الكتاب.
 *
 * لو Worker مش متاح (اختبارات، متصفح قديم) أو العامل وقع، الشاشة بتكمل
 * بنفس الدوال على الـmain thread — نفس المنطق بالحرف، أبطأ بس شغّالة.
 */

export interface BookLoaded {
  sections: HadithBookSection[];
  totalHadiths: number;
}

export interface BookWorkerRequest {
  id: number;
  kind: "load" | "query";
  book: HadithBookCollection;
  query?: BookQuery;
}

export type BookWorkerResponse =
  | { id: number; ok: true; loaded: BookLoaded }
  | { id: number; ok: true; result: BookQueryResult }
  | { id: number; ok: false; error: string };

interface Pending {
  resolve: (value: BookLoaded | BookQueryResult) => void;
  reject: (error: Error) => void;
}

let worker: Worker | null = null;
let sequence = 0;
const pending = new Map<number, Pending>();

function getWorker(): Worker | null {
  if (typeof Worker === "undefined") return null;
  if (!worker) {
    try {
      worker = new Worker(new URL("./hadithBook.worker.ts", import.meta.url), { type: "module" });
    } catch {
      return null;
    }
    worker.onmessage = (event: MessageEvent<BookWorkerResponse>) => {
      const message = event.data;
      const entry = pending.get(message.id);
      if (!entry) return;
      pending.delete(message.id);
      if ("error" in message) entry.reject(new Error(message.error));
      else if ("loaded" in message) entry.resolve(message.loaded);
      else entry.resolve(message.result);
    };
    worker.onerror = () => {
      // العامل وقع: نفشّل المعلّق كله ونرجّع الشاشة للمسار المتزامن.
      for (const [, entry] of pending) entry.reject(new Error("العامل وقع"));
      pending.clear();
      worker = null;
    };
  }
  return worker;
}

/** المسار المتزامن: نفس الدوال، بس على الـmain thread. */
const local = new Map<string, { content: BookContent; index: BookIndex }>();

async function localBook(book: HadithBookCollection) {
  const existing = local.get(book.edition);
  if (existing) return existing;
  const raw = (await readDownloadedBook(book.edition)) ?? (await downloadBook(book.edition));
  const content = parseCompleteBookResponse(book, raw);
  const loaded = { content, index: buildBookIndex(book.edition, content) };
  local.set(book.edition, loaded);
  return loaded;
}

function call<T extends BookLoaded | BookQueryResult>(
  request: Omit<BookWorkerRequest, "id">,
  fallback: () => Promise<T>,
): Promise<T> {
  const instance = getWorker();
  if (!instance) return fallback();

  const id = ++sequence;
  return new Promise<T>((resolve, reject) => {
    pending.set(id, { resolve: resolve as Pending["resolve"], reject });
    instance.postMessage({ ...request, id } satisfies BookWorkerRequest);
  }).catch(() => fallback());
}

export function loadBook(book: HadithBookCollection): Promise<BookLoaded> {
  return call<BookLoaded>({ kind: "load", book }, async () => {
    const { content } = await localBook(book);
    return { sections: content.sections, totalHadiths: content.hadiths.length };
  });
}

export function queryBookPage(
  book: HadithBookCollection,
  query: BookQuery,
): Promise<BookQueryResult> {
  return call<BookQueryResult>({ kind: "query", book, query }, async () => {
    const { content, index } = await localBook(book);
    return queryBook(book.edition, content, index, query);
  });
}
