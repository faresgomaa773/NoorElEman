import { useMemo } from "react";
import { useQueries, useQuery } from "@tanstack/react-query";
import { supabase } from "@/integrations/supabase/client";
import { DEFAULT_AZKAR, DEFAULT_DUAS, DEFAULT_HADITHS } from "@/data/islamicData";
import { HADITH_BOOKS } from "@/data/hadithData";
import { POPULAR_SURAHS } from "@/lib/site";
import { readCachedContent, writeCachedContent } from "@/lib/content-cache";
import { bookmarkId, parseAyahRefId, type Bookmark } from "@/lib/bookmarks";

/**
 * بتحوّل مراجع المفضلة لنص بيتعرض.
 *
 * النص مش متخزّن مع المفضلة: الأذكار والأدعية والأحاديث بتيجي من نفس مصدر
 * الموقع (الباندل، وفوقه نسخة قاعدة البيانات لو موجودة)، والآية بتيجي من
 * نفس استعلام سورة في صفحة المصحف (فالكاش مشترك)، وحديث من قارئ الكتاب
 * بتيجي من نفس نسخة الكتاب اللي القارئ بيقراها.
 */

export interface BookmarkContent {
  type: Bookmark["type"];
  refId: string;
  id: string;
  title?: string;
  text: string;
  category: string;
  source?: string | null;
  virtue?: string | null;
  repeat_count?: number;
}

interface AzkarLike {
  id: string;
  category: string;
  text: string;
  repeat_count?: number;
  virtue?: string | null;
  source?: string | null;
}

interface DuaLike {
  id: string;
  title: string;
  category: string;
  text: string;
  source?: string | null;
}

interface HadithLike {
  id: string;
  title: string;
  narrator: string;
  text: string;
  category: string;
  explanation: string;
  source: string;
  grade: string;
}

const categoryLabel = (category: string): string =>
  category === "morning" ? "أذكار الصباح" : category === "evening" ? "أذكار المساء" : category;

function azkarContent(row: AzkarLike): BookmarkContent {
  return {
    type: "azkar",
    refId: row.id,
    id: bookmarkId({ type: "azkar", refId: row.id }),
    title: categoryLabel(row.category),
    text: row.text,
    category: categoryLabel(row.category),
    source: row.source ?? null,
    virtue: row.virtue ?? null,
    repeat_count: row.repeat_count ?? 1,
  };
}

function duaContent(row: DuaLike): BookmarkContent {
  return {
    type: "dua",
    refId: row.id,
    id: bookmarkId({ type: "dua", refId: row.id }),
    title: row.title,
    text: row.text,
    category: row.category,
    source: row.source ?? null,
  };
}

function hadithContent(row: HadithLike): BookmarkContent {
  return {
    type: "hadith",
    refId: row.id,
    id: bookmarkId({ type: "hadith", refId: row.id }),
    title: `${row.title} — عن ${row.narrator}`,
    text: row.text,
    category: row.category,
    virtue: row.explanation,
    source: `${row.source} (${row.grade})`,
  };
}

/** مرجع حديث قارئ الكتاب شكله "<edition>-<hadithnumber>". */
export function parseBookHadithRef(refId: string): { edition: string; number: number } | null {
  const dash = refId.lastIndexOf("-");
  if (dash <= 0) return null;
  const number = Number(refId.slice(dash + 1));
  if (!Number.isInteger(number) || number < 1) return null;
  return { edition: refId.slice(0, dash), number };
}

interface RawEdition {
  metadata?: { sections?: Record<string, string> };
  hadiths?: Array<{
    hadithnumber: number;
    text: string;
    reference?: { book?: number };
    grades?: Array<{ grade?: string }>;
  }>;
}

async function loadEdition(edition: string): Promise<RawEdition | null> {
  const cacheKey = `hadith:${edition}`;
  const cached = await readCachedContent<RawEdition>(cacheKey);
  if (cached) return cached;
  const res = await fetch(
    `https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/${edition}.min.json`
  );
  if (!res.ok) throw new Error(`تعذّر تحميل كتاب الحديث (${edition})`);
  const data = (await res.json()) as RawEdition;
  await writeCachedContent(cacheKey, data);
  return data;
}

function bookHadithContent(edition: string, number: number, raw: RawEdition): BookmarkContent | null {
  const entry = raw.hadiths?.find((item) => item.hadithnumber === number);
  if (!entry || !entry.text) return null;
  const book = HADITH_BOOKS.find((item) => item.edition === edition);
  const sectionTitle = raw.metadata?.sections?.[String(entry.reference?.book ?? "")] ?? "";
  const grade = entry.grades?.[0]?.grade ?? "";
  const title = book
    ? `${book.title} — حديث رقم ${number}`
    : `حديث رقم ${number}`;
  return {
    type: "hadith",
    refId: `${edition}-${number}`,
    id: bookmarkId({ type: "hadith", refId: `${edition}-${number}` }),
    title,
    text: entry.text,
    category: book?.title ?? "حديث",
    virtue: sectionTitle || null,
    source: [book?.title, grade].filter(Boolean).join(" — ") || null,
  };
}

function bundledContent(bookmarks: Bookmark[]): Map<string, BookmarkContent> {
  const resolved = new Map<string, BookmarkContent>();

  for (const bookmark of bookmarks) {
    if (bookmark.type === "azkar") {
      const row = DEFAULT_AZKAR.find((item) => item.id === bookmark.refId);
      if (row) resolved.set(bookmarkId(bookmark), azkarContent(row as AzkarLike));
    } else if (bookmark.type === "dua") {
      const row = DEFAULT_DUAS.find((item) => item.id === bookmark.refId);
      if (row) resolved.set(bookmarkId(bookmark), duaContent(row as DuaLike));
    } else if (bookmark.type === "hadith") {
      const row = DEFAULT_HADITHS.find((item) => item.id === bookmark.refId);
      if (row) resolved.set(bookmarkId(bookmark), hadithContent(row as HadithLike));
    }
  }

  return resolved;
}

function surahName(number: number, names: Record<number, string> | undefined): string {
  const fromIndex = names?.[number];
  if (fromIndex) return fromIndex;
  const popular = POPULAR_SURAHS.find((item) => item.number === number);
  if (popular) return `سُورَةُ ${popular.name}`;
  return `سورة ${number}`;
}

export function useBookmarkContents(bookmarks: Bookmark[]): {
  contents: Map<string, BookmarkContent>;
  pending: boolean;
} {
  const bundled = useMemo(() => bundledContent(bookmarks), [bookmarks]);

  const unresolvedAzkar = bookmarks.filter(
    (item) => item.type === "azkar" && !bundled.has(bookmarkId(item))
  );
  const unresolvedDuas = bookmarks.filter(
    (item) => item.type === "dua" && !bundled.has(bookmarkId(item))
  );
  const bookHadiths = bookmarks
    .filter((item) => item.type === "hadith" && !bundled.has(bookmarkId(item)))
    .map((item) => parseBookHadithRef(item.refId))
    .filter((value): value is { edition: string; number: number } => value !== null);
  const ayahRefs = bookmarks
    .filter((item) => item.type === "ayah")
    .map((item) => parseAyahRefId(item.refId))
    .filter((value): value is { surah: number; ayah: number } => value !== null);

  const surahNumbers = Array.from(new Set(ayahRefs.map((ref) => ref.surah))).sort(
    (a, b) => a - b
  );
  const editions = Array.from(new Set(bookHadiths.map((ref) => ref.edition)));

  // بنجيب الصفوف المفضّلة بس — مش الجدول كله. قبل كده كان `select("*")` على
  // `azkar` و`duas` كاملين عشان نعرض ٢–٣ عناصر، وده بيكبر مع كل ذكر جديد
  // في القاعدة وبيتبعت للموبايل على النت الضعيف.
  const azkarRefIds = useMemo(
    () => Array.from(new Set(unresolvedAzkar.map((item) => item.refId))).sort(),
    [unresolvedAzkar]
  );
  const duaRefIds = useMemo(
    () => Array.from(new Set(unresolvedDuas.map((item) => item.refId))).sort(),
    [unresolvedDuas]
  );

  const { data: azkarRows = [] } = useQuery<AzkarLike[]>({
    queryKey: ["bookmarks", "azkar", azkarRefIds],
    enabled: azkarRefIds.length > 0,
    staleTime: 5 * 60 * 1000,
    queryFn: async () => {
      try {
        const { data, error } = await supabase
          .from("azkar")
          .select("id, category, text, repeat_count, virtue, source")
          .in("id", azkarRefIds);
        if (error || !Array.isArray(data)) return [];
        return data as AzkarLike[];
      } catch {
        return [];
      }
    },
  });

  const { data: duaRows = [] } = useQuery<DuaLike[]>({
    queryKey: ["bookmarks", "duas", duaRefIds],
    enabled: duaRefIds.length > 0,
    staleTime: 5 * 60 * 1000,
    queryFn: async () => {
      try {
        const { data, error } = await supabase
          .from("duas")
          .select("id, title, category, text, source")
          .in("id", duaRefIds);
        if (error || !Array.isArray(data)) return [];
        return data as DuaLike[];
      } catch {
        return [];
      }
    },
  });

  const { data: surahIndex } = useQuery<Record<number, string>>({
    queryKey: ["quran", "surahs"],
    enabled: surahNumbers.length > 0,
    staleTime: 24 * 60 * 60 * 1000,
    queryFn: async ({ signal }) => {
      const cacheKey = "quran-surah-index-v1";
      const cached = await readCachedContent<Array<{ number: number; name: string }>>(cacheKey);
      if (cached) {
        return Object.fromEntries(cached.map((surah) => [surah.number, surah.name]));
      }
      const res = await fetch("https://api.alquran.cloud/v1/surah", { signal });
      if (!res.ok) throw new Error("تعذّر تحميل فهرس السور");
      const json = await res.json();
      const list: Array<{ number: number; name: string }> | undefined = json.data;
      if (!Array.isArray(list)) throw new Error("فهرس السور غير صالح");
      await writeCachedContent(cacheKey, list);
      return Object.fromEntries(list.map((surah) => [surah.number, surah.name]));
    },
  });

  const ayahResults = useQueries({
    queries: surahNumbers.map((number) => ({
      queryKey: ["quran", "ayahs-text", number],
      staleTime: 24 * 60 * 60 * 1000,
      queryFn: async ({ signal }: { signal: AbortSignal }) => {
        const cacheKey = `quran-uthmani-academy:${number}`;
        const cached = await readCachedContent<Array<{ numberInSurah: number; text: string }>>(cacheKey);
        if (cached) return cached;
        const res = await fetch(
          `https://api.alquran.cloud/v1/surah/${number}/quran-uthmani-quran-academy`,
          { signal }
        );
        if (!res.ok) throw new Error("تعذّر تحميل السورة");
        const json = await res.json();
        const verses: Array<{ numberInSurah: number; text: string }> | undefined = json.data?.ayahs;
        if (!Array.isArray(verses)) throw new Error("نص السورة غير صالح");
        const mapped = verses.map((ayah) => ({ numberInSurah: ayah.numberInSurah, text: ayah.text }));
        await writeCachedContent(cacheKey, mapped);
        return mapped;
      },
    })),
  });

  const editionResults = useQueries({
    queries: editions.map((edition) => ({
      queryKey: ["hadith-complete-book", edition],
      staleTime: 24 * 60 * 60 * 1000,
      queryFn: async () => {
        try {
          return await loadEdition(edition);
        } catch {
          return null;
        }
      },
    })),
  });

  const contents = useMemo(() => {
    const resolved = new Map(bundled);

    for (const row of azkarRows) {
      const id = bookmarkId({ type: "azkar", refId: row.id });
      if (!resolved.has(id) && unresolvedAzkar.some((item) => item.refId === row.id)) {
        resolved.set(id, azkarContent(row));
      }
    }
    for (const row of duaRows) {
      const id = bookmarkId({ type: "dua", refId: row.id });
      if (!resolved.has(id) && unresolvedDuas.some((item) => item.refId === row.id)) {
        resolved.set(id, duaContent(row));
      }
    }
    editions.forEach((edition, index) => {
      const data = editionResults[index]?.data;
      if (!data) return;
      for (const ref of bookHadiths.filter((item) => item.edition === edition)) {
        const content = bookHadithContent(edition, ref.number, data);
        if (content) resolved.set(content.id, content);
      }
    });
    surahNumbers.forEach((number, index) => {
      const verses = ayahResults[index]?.data;
      if (!verses) return;
      for (const ref of ayahRefs.filter((item) => item.surah === number)) {
        const verse = verses.find((ayah) => ayah.numberInSurah === ref.ayah);
        if (!verse) continue;
        const refId = `${ref.surah}:${ref.ayah}`;
        resolved.set(bookmarkId({ type: "ayah", refId }), {
          type: "ayah",
          refId,
          id: bookmarkId({ type: "ayah", refId }),
          title: surahName(ref.surah, surahIndex),
          text: verse.text,
          category: "القرآن الكريم",
          source: `${surahName(ref.surah, surahIndex)} — الآية ${ref.ayah}`,
        });
      }
    });

    return resolved;
  }, [
    bundled,
    azkarRows,
    duaRows,
    editionResults,
    bookHadiths,
    ayahResults,
    ayahRefs,
    surahIndex,
    unresolvedAzkar,
    unresolvedDuas,
    editions,
    surahNumbers,
  ]);

  const pending =
    (unresolvedAzkar.length > 0 && azkarRows.length === 0) ||
    (unresolvedDuas.length > 0 && duaRows.length === 0) ||
    ayahResults.some((item) => item.isPending) ||
    editionResults.some((item) => item.isPending);

  return { contents, pending };
}
