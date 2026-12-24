import { afterEach, describe, expect, it, vi } from "vitest";
import {
  bookCacheKey,
  bookUrl,
  downloadBook,
  formatBytes,
} from "@/lib/hadithDownload";

const PAYLOAD = {
  metadata: { name: "Sahih al-Bukhari", sections: { "1": "Revelation" } },
  hadiths: [
    { hadithnumber: 1, arabicnumber: 1, text: "إنما الأعمال بالنيات", reference: { book: 1, hadith: 1 } },
  ],
};

function jsonStreamResponse(body: unknown, onChunk?: () => void) {
  const bytes = new TextEncoder().encode(JSON.stringify(body));
  const stream = new ReadableStream<Uint8Array>({
    start(controller) {
      // قطعتين عشان نتأكد إن التقدّم بيتبلّغ أكتر من مرة
      controller.enqueue(bytes.slice(0, 20));
      onChunk?.();
      controller.enqueue(bytes.slice(20));
      controller.close();
    },
  });
  return new Response(stream, {
    status: 200,
    headers: { "content-length": String(bytes.byteLength) },
  });
}

afterEach(() => {
  vi.unstubAllGlobals();
});

describe("تنزيل كتاب الحديث", () => {
  it("بيبني رابط المكتبة ومفتاح الكاش من الedition", () => {
    expect(bookUrl("bukhari")).toBe(
      "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/bukhari.min.json",
    );
    expect(bookCacheKey("bukhari")).toBe("hadith:bukhari");
  });

  it("بيبلّغ عن التقدّم وبيرجّع الكتاب محلّل", async () => {
    const fetchMock = vi.fn(async () => jsonStreamResponse(PAYLOAD));
    vi.stubGlobal("fetch", fetchMock);
    const progress: number[] = [];

    const data = await downloadBook("bukhari", {
      onProgress: ({ received }) => progress.push(received),
    });

    expect(fetchMock).toHaveBeenCalledTimes(1);
    expect(progress.length).toBeGreaterThan(1);
    expect(progress.at(-1)).toBeGreaterThan(progress[0]);
    expect(data.hadiths?.[0]?.text).toBe("إنما الأعمال بالنيات");
  });

  it("بيرمي خطأ واضح لو السيرفر رد بغير 200", async () => {
    vi.stubGlobal("fetch", vi.fn(async () => new Response("nope", { status: 503 })));
    await expect(downloadBook("bukhari")).rejects.toThrow(/تعذّر تنزيل الكتاب/);
  });

  it("بيقرا الأحجام بالعربي", () => {
    expect(formatBytes(900)).toBe("900 بايت");
    expect(formatBytes(2048)).toBe("2 كيلو");
    expect(formatBytes(3 * 1024 * 1024)).toBe("3.0 ميجا");
  });
});
