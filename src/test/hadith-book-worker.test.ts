import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import type { HadithBookCollection } from "@/data/hadithData";
import type { RawEditionApiResponse } from "@/lib/hadithBook";

/**
 * عميل العامل (`lib/hadithBookClient.ts`): تحميل الكتاب مرة، صفحة لكل طلب،
 * ولو العامل مش موجود أو وقع الشاشة تكمل على المسار المتزامن ومتقفش.
 */

const PAYLOAD: RawEditionApiResponse = {
  metadata: {
    name: "كتاب اختبار",
    sections: { "1": "كتاب بدء الوحي", "2": "كتاب الإيمان" },
    section_detail: {
      "1": { hadithnumber_first: 1, hadithnumber_last: 60 },
      "2": { hadithnumber_first: 61, hadithnumber_last: 120 },
    },
  },
  hadiths: Array.from({ length: 120 }, (_, i) => {
    const number = i + 1;
    const book = number <= 60 ? 1 : 2;
    return {
      hadithnumber: number,
      arabicnumber: number,
      text: `حديث رقم ${number} في ${book === 1 ? "كتاب بدء الوحي" : "كتاب الإيمان"}`,
      reference: { book, hadith: number },
    };
  }),
};

const BOOK: HadithBookCollection = {
  id: "test-book",
  slug: "test-book",
  edition: "ara-test-book",
  title: "كتاب اختبار كامل",
  author: "مؤلف",
  fullTitle: "كتاب اختبار كامل — نسخة الاختبار",
  deathHijri: "٢٥٦هـ",
  gradeSummary: "صحيح",
  collectionGroup: "الكتب الستة (الأصول الستة)",
  totalHadiths: 120,
  totalSections: 2,
  description: "",
  fallbackSections: [
    { id: "1", number: 1, title: "كتاب بدء الوحي", hadithFirst: 1, hadithLast: 60, count: 60 },
    { id: "2", number: 2, title: "كتاب الإيمان", hadithFirst: 61, hadithLast: 120, count: 60 },
  ],
  fallbackHadiths: [],
} as unknown as HadithBookCollection;

const downloadMock = vi.fn(async () => PAYLOAD);
const readMock = vi.fn(async () => null as RawEditionApiResponse | null);

vi.mock("@/lib/hadithDownload", () => ({
  downloadBook: () => downloadMock(),
  readDownloadedBook: () => readMock(),
}));

type Client = typeof import("@/lib/hadithBookClient");

async function freshClient(): Promise<Client> {
  vi.resetModules();
  return import("@/lib/hadithBookClient");
}

beforeEach(() => {
  downloadMock.mockClear();
  readMock.mockClear();
  delete (globalThis as { Worker?: unknown }).Worker;
});

afterEach(() => {
  delete (globalThis as { Worker?: unknown }).Worker;
  vi.restoreAllMocks();
});

describe("hadithBookClient — مسار العامل والمسار المتزامن", () => {
  it("من غير Worker: التحميل بيرجّع الأقسام وعدد الأحاديث", async () => {
    const client = await freshClient();
    const loaded = await client.loadBook(BOOK);
    expect(loaded.totalHadiths).toBe(120);
    expect(loaded.sections.map((s) => s.number)).toEqual([1, 2]);
    expect(downloadMock).toHaveBeenCalledTimes(1);
  });

  it("من غير Worker: الصفحة والبحث بيرجّعوا نفس النتيجة المتوقعة", async () => {
    const client = await freshClient();
    await client.loadBook(BOOK);

    const firstPage = await client.queryBookPage(BOOK, {
      section: "all",
      query: "",
      page: 1,
      perPage: 30,
    });
    expect(firstPage.total).toBe(120);
    expect(firstPage.hadiths).toHaveLength(30);
    expect(firstPage.hadiths[0].hadithnumber).toBe(1);

    const sectionPage = await client.queryBookPage(BOOK, {
      section: 2,
      query: "",
      page: 1,
      perPage: 30,
    });
    expect(sectionPage.total).toBe(60);
    expect(sectionPage.hadiths[0].hadithnumber).toBe(61);

    const searched = await client.queryBookPage(BOOK, {
      section: "all",
      query: "رقم 77",
      page: 1,
      perPage: 30,
    });
    expect(searched.total).toBe(1);
    expect(searched.hadiths[0].hadithnumber).toBe(77);
  });

  it("الكتاب بيتحمّل مرة واحدة بس مهما طلبت صفحات", async () => {
    const client = await freshClient();
    await client.loadBook(BOOK);
    await client.queryBookPage(BOOK, { section: "all", query: "", page: 1, perPage: 30 });
    await client.queryBookPage(BOOK, { section: "all", query: "", page: 2, perPage: 30 });
    expect(downloadMock).toHaveBeenCalledTimes(1);
  });

  it("لو فيه نسخة منزّلة بيقراها من غير شبكة", async () => {
    readMock.mockResolvedValueOnce(PAYLOAD);
    const client = await freshClient();
    const loaded = await client.loadBook(BOOK);
    expect(loaded.totalHadiths).toBe(120);
    expect(downloadMock).not.toHaveBeenCalled();
  });

  it("لو إنشاء الـWorker رمى، الشاشة بتكمل على المسار المتزامن", async () => {
    class BrokenWorker {
      constructor() {
        throw new Error("Worker مش مدعوم");
      }
    }
    (globalThis as { Worker?: unknown }).Worker = BrokenWorker;

    const client = await freshClient();
    const loaded = await client.loadBook(BOOK);
    expect(loaded.totalHadiths).toBe(120);
    const page = await client.queryBookPage(BOOK, {
      section: "all",
      query: "",
      page: 1,
      perPage: 30,
    });
    expect(page.hadiths[0].hadithnumber).toBe(1);
  });

  it("لو العامل وقع بعد ما الطلب اتبعت، الطلب بيرجع من المسار المتزامن مش بيرمي", async () => {
    const workers: Array<{ onerror?: () => void }> = [];
    class CrashingWorker {
      onmessage: ((event: MessageEvent) => void) | null = null;
      onerror: (() => void) | null = null;
      constructor() {
        workers.push(this as unknown as { onerror?: () => void });
      }
      postMessage() {
        // العامل بياخد الطلب وبعدها بيموت من غير ما يرد
        setTimeout(() => this.onerror?.(), 0);
      }
    }
    (globalThis as { Worker?: unknown }).Worker = CrashingWorker;

    const client = await freshClient();
    const loaded = await client.loadBook(BOOK);
    expect(loaded.totalHadiths).toBe(120);
    expect(workers.length).toBe(1);

    const page = await client.queryBookPage(BOOK, {
      section: "all",
      query: "",
      page: 2,
      perPage: 30,
    });
    expect(page.total).toBe(120);
    expect(page.hadiths[0].hadithnumber).toBe(31);
  });

  it("العامل اللي بيرد فعلًا: الرد هو اللي بيوصل للشاشة", async () => {
    class EchoWorker {
      onmessage: ((event: MessageEvent) => void) | null = null;
      onerror: (() => void) | null = null;
      postMessage(request: { id: number; kind: string; query?: { page: number } }) {
        const reply =
          request.kind === "load"
            ? { id: request.id, ok: true, loaded: { sections: [], totalHadiths: 7 } }
            : {
                id: request.id,
                ok: true,
                result: { total: 7, hadiths: [{ hadithnumber: 999, text: "من العامل", sectionNumber: 1, sectionTitle: "باب", grade: "صحيح" }] },
              };
        setTimeout(() => this.onmessage?.({ data: reply } as MessageEvent), 0);
      }
    }
    (globalThis as { Worker?: unknown }).Worker = EchoWorker;

    const client = await freshClient();
    const loaded = await client.loadBook(BOOK);
    expect(loaded.totalHadiths).toBe(7);
    const page = await client.queryBookPage(BOOK, {
      section: "all",
      query: "",
      page: 1,
      perPage: 30,
    });
    expect(page.hadiths[0].hadithnumber).toBe(999);
  });

  it("العامل اللي بيرد بخطأ: الشاشة بترجع للمسار المتزامن", async () => {
    class ErrorWorker {
      onmessage: ((event: MessageEvent) => void) | null = null;
      onerror: (() => void) | null = null;
      postMessage(request: { id: number }) {
        setTimeout(
          () => this.onmessage?.({ data: { id: request.id, ok: false, error: "فشل التحميل" } } as MessageEvent),
          0
        );
      }
    }
    (globalThis as { Worker?: unknown }).Worker = ErrorWorker;

    const client = await freshClient();
    const loaded = await client.loadBook(BOOK);
    expect(loaded.totalHadiths).toBe(120);
  });
});
