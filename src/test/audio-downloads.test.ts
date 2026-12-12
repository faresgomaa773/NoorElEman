import { describe, expect, it, vi } from "vitest";
import {
  AUDIO_CACHE_NAME,
  audioCacheKey,
  downloadAudio,
  formatMegabytes,
  isAudioCached,
  listCachedAudio,
  removeAudio,
} from "../lib/audio-downloads";

const fakeCaches = () => {
  const store = new Map<string, unknown>();
  const cache = {
    match: async (request: string) => store.get(request),
    put: async (request: string, response: unknown) => void store.set(request, response),
    delete: async (request: string) => store.delete(request),
    // المتصفح بيرجّع Request objects، فبنجرّب الشكل ده مش نص.
    keys: async () => [...store.keys()].map((url) => ({ url: `https://nooreleman.site${url}` })),
  };
  return {
    store,
    storage: {
      open: async (name: string) => {
        expect(name).toBe(AUDIO_CACHE_NAME);
        return cache;
      },
    },
  };
};

describe("audio cache keys", () => {
  it("round-trips a url through the key", () => {
    const url = "https://cdn.example.com/audio/36.mp3?x=1";
    const key = audioCacheKey(url);
    expect(key.startsWith("/__offline-audio/")).toBe(true);
    expect(decodeURIComponent(key.replace("/__offline-audio/", ""))).toBe(url);
  });

  it("formats sizes for display", () => {
    expect(formatMegabytes(5 * 1024 * 1024)).toBe("5.0 ميجا");
    expect(formatMegabytes(0)).toBe("٠ ميجا");
    expect(formatMegabytes(Number.NaN)).toBe("٠ ميجا");
  });
});

describe("audio download flow", () => {
  it("stores a successful response and reports it cached", async () => {
    const { storage, store } = fakeCaches();
    vi.stubGlobal("fetch", vi.fn(async () => new Response("audio", { headers: { "content-type": "audio/mpeg" } })));
    await expect(downloadAudio("https://cdn.example.com/36.mp3", storage)).resolves.toBe("cached");
    expect(store.has(audioCacheKey("https://cdn.example.com/36.mp3"))).toBe(true);
    await expect(isAudioCached("https://cdn.example.com/36.mp3", storage)).resolves.toBe(true);
    vi.unstubAllGlobals();
  });

  it("does not store a failed response", async () => {
    const { storage, store } = fakeCaches();
    vi.stubGlobal("fetch", vi.fn(async () => ({ ok: false })));
    await expect(downloadAudio("https://cdn.example.com/37.mp3", storage)).resolves.toBe("failed");
    expect(store.size).toBe(0);
    vi.unstubAllGlobals();
  });

  it("survives a network error", async () => {
    const { storage } = fakeCaches();
    vi.stubGlobal("fetch", vi.fn(async () => {
      throw new Error("offline");
    }));
    await expect(downloadAudio("https://cdn.example.com/38.mp3", storage)).resolves.toBe("failed");
    vi.unstubAllGlobals();
  });

  it("removes and lists what is stored", async () => {
    const { storage } = fakeCaches();
    vi.stubGlobal("fetch", vi.fn(async () => new Response("audio", { headers: { "content-type": "audio/mpeg" } })));
    await downloadAudio("https://cdn.example.com/36.mp3", storage);
    await downloadAudio("https://cdn.example.com/37.mp3", storage);
    expect((await listCachedAudio(storage)).sort()).toEqual([
      "https://cdn.example.com/36.mp3",
      "https://cdn.example.com/37.mp3",
    ]);
    await removeAudio("https://cdn.example.com/36.mp3", storage);
    expect(await listCachedAudio(storage)).toEqual(["https://cdn.example.com/37.mp3"]);
    vi.unstubAllGlobals();
  });

  it("is a no-op without cache storage", async () => {
    expect(await isAudioCached("https://x/y.mp3", undefined)).toBe(false);
    expect(await downloadAudio("https://x/y.mp3", undefined)).toBe("failed");
    expect(await listCachedAudio(undefined)).toEqual([]);
    await expect(removeAudio("https://x/y.mp3", undefined)).resolves.toBeUndefined();
  });
});
