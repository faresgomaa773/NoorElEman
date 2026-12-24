import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

/**
 * التنزيل المتعمّد لازم يكون صادق: لو الكتابة في IndexedDB فشلت، الحالة
 * ما تقولش «محفوظ». ولو الشبكة اتقفلت بعد التنزيل، الكتاب يفتح من الجهاز.
 *
 * بنموّك idb-keyval بمخزن في الذاكرة عشان نقدر نتحكم في الفشل والنجاح.
 */
const store = new Map<string, unknown>();
let failWrites = false;
let failDeletes = false;

vi.mock("idb-keyval", () => ({
  get: async (key: string) => store.get(key),
  set: async (key: string, value: unknown) => {
    if (failWrites) throw new Error("QuotaExceededError");
    store.set(key, value);
  },
  del: async (key: string) => {
    if (failDeletes) throw new Error("blocked");
    store.delete(key);
  },
}));

const {
  bookCacheKey,
  bookUrl,
  deleteDownloadedBook,
  downloadBook,
  formatBytes,
  loadBookForReading,
  readDownloadedBook,
} = await import("@/lib/hadithDownload");

const PAYLOAD = {
  metadata: { name: "Sahih al-Bukhari", sections: { "1": "Revelation" } },
  hadiths: [
    { hadithnumber: 1, arabicnumber: 1, text: "إنما الأعمال بالنيات", reference: { book: 1, hadith: 1 } },
  ],
};

function jsonStreamResponse(body: unknown) {
  const bytes = new TextEncoder().encode(JSON.stringify(body));
  const stream = new ReadableStream<Uint8Array>({
    start(controller) {
      controller.enqueue(bytes.slice(0, 20));
      controller.enqueue(bytes.slice(20));
      controller.close();
    },
  });
  return new Response(stream, {
    status: 200,
    headers: { "content-length": String(bytes.byteLength) },
  });
}

beforeEach(() => {
  store.clear();
  failWrites = false;
  failDeletes = false;
});

afterEach(() => {
  vi.unstubAllGlobals();
});

describe("تنزيل كتاب الحديث", () => {
  it("بيبني رابط المكتبة ومفتاح تنزيل منفصل عن كاش القراءة", () => {
    expect(bookUrl("ara-bukhari")).toBe(
      "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/ara-bukhari.min.json",
    );
    // التنزيل المتعمّد ليه مساحة اسمه، مش نفس كاش القراءة التلقائي (hadith:).
    expect(bookCacheKey("ara-bukhari")).toBe("noor-download:ara-bukhari");
    expect(bookCacheKey("ara-bukhari")).not.toBe("hadith:ara-bukhari");
  });

  it("بيبلّغ عن التقدّم وبيرجّع الكتاب محلّل", async () => {
    const fetchMock = vi.fn(async () => jsonStreamResponse(PAYLOAD));
    vi.stubGlobal("fetch", fetchMock);
    const progress: number[] = [];

    const data = await downloadBook("ara-bukhari", {
      onProgress: ({ received }) => progress.push(received),
    });

    expect(fetchMock).toHaveBeenCalledTimes(1);
    expect(progress.length).toBeGreaterThan(1);
    expect(progress.at(-1)).toBeGreaterThan(progress[0]);
    expect(data.hadiths?.[0]?.text).toBe("إنما الأعمال بالنيات");
  });

  it("بعد التنزيل بيفتح من الجهاز والشبكة مقفولة", async () => {
    vi.stubGlobal("fetch", vi.fn(async () => jsonStreamResponse(PAYLOAD)));
    await downloadBook("ara-bukhari");

    // الشبكة اتقفلت تمامًا: أي fetch بيرمي
    vi.stubGlobal(
      "fetch",
      vi.fn(async () => {
        throw new Error("offline");
      }),
    );

    const saved = await readDownloadedBook("ara-bukhari");
    expect(saved?.hadiths?.[0]?.text).toBe("إنما الأعمال بالنيات");

    // والتنزيل التاني ما بيلمسش الشبكة أصلًا
    const again = await downloadBook("ara-bukhari");
    expect(again.hadiths?.length).toBe(1);
  });

  it("بيرمي لو التخزين فشل بدل ما يقول محفوظ", async () => {
    failWrites = true;
    vi.stubGlobal("fetch", vi.fn(async () => jsonStreamResponse(PAYLOAD)));

    await expect(downloadBook("ara-bukhari")).rejects.toThrow(/مش قادر أحفظه/);
    expect(await readDownloadedBook("ara-bukhari")).toBeNull();
  });

  it("المسح بيرمي لو فشل، وبيشيل النسخة لو نجح", async () => {
    vi.stubGlobal("fetch", vi.fn(async () => jsonStreamResponse(PAYLOAD)));
    await downloadBook("ara-bukhari");

    failDeletes = true;
    await expect(deleteDownloadedBook("ara-bukhari")).rejects.toThrow();
    expect(await readDownloadedBook("ara-bukhari")).not.toBeNull();

    failDeletes = false;
    await deleteDownloadedBook("ara-bukhari");
    expect(await readDownloadedBook("ara-bukhari")).toBeNull();
  });

  it("بيرمي خطأ واضح لو السيرفر رد بغير 200", async () => {
    vi.stubGlobal("fetch", vi.fn(async () => new Response("nope", { status: 503 })));
    await expect(downloadBook("ara-bukhari")).rejects.toThrow(/تعذّر تنزيل الكتاب/);
  });

  it("بيقرا الأحجام بالعربي", () => {
    expect(formatBytes(900)).toBe("900 بايت");
    expect(formatBytes(2048)).toBe("2 كيلو");
    expect(formatBytes(3 * 1024 * 1024)).toBe("3.0 ميجا");
  });
});

describe("loadBookForReading — القراءة مش تنزيل", () => {
  beforeEach(() => {
    store.clear();
    failWrites = false;
    failDeletes = false;
    vi.restoreAllMocks();
  });

  it("بينزّل ويحفظ في كاش القراءة التلقائي، ومبيسجّلش تنزيل", async () => {
    const fetchMock = vi.fn(async () => jsonStreamResponse(PAYLOAD));
    vi.stubGlobal("fetch", fetchMock);

    const data = await loadBookForReading("ara-bukhari");
    expect(data.hadiths?.length).toBe(1);
    expect(fetchMock).toHaveBeenCalledTimes(1);

    // اتكتب في الكاش التلقائي (الكتابة مش مستنية، فبنسيبها تكمل)
    await vi.waitFor(() =>
      expect(Array.from(store.keys()).some((k) => String(k).includes("hadith:ara-bukhari"))).toBe(true)
    );
    // ومفيش سجل تنزيل متعمّد
    expect(await readDownloadedBook("ara-bukhari")).toBeNull();
  });

  it("لو فيه كاش قراءة مش بينزل تاني", async () => {
    const fetchMock = vi.fn(async () => jsonStreamResponse(PAYLOAD));
    vi.stubGlobal("fetch", fetchMock);
    await loadBookForReading("ara-bukhari");
    await loadBookForReading("ara-bukhari");
    expect(fetchMock).toHaveBeenCalledTimes(1);
  });

  it("لو المستخدم نزّل الكتاب بنفسه بيقراه من النسخة المنزّلة من غير شبكة", async () => {
    vi.stubGlobal("fetch", vi.fn(async () => jsonStreamResponse(PAYLOAD)));
    await downloadBook("ara-bukhari");
    const fetchMock = vi.fn(async () => {
      throw new Error("الشبكة مقفولة");
    });
    vi.stubGlobal("fetch", fetchMock);

    const data = await loadBookForReading("ara-bukhari");
    expect(data.hadiths?.length).toBe(1);
    expect(fetchMock).not.toHaveBeenCalled();
  });
});
