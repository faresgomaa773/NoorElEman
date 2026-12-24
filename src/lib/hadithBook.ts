import {
  translateHadithGrade,
  translateHadithSectionTitle,
  type HadithBookCollection,
  type HadithBookEntry,
  type HadithBookSection,
} from "@/data/hadithData";

/**
 * قراءة رد مكتبة الحديث كامل وتحويله لأقسام وأحاديث التطبيق.
 *
 * الملف ده مفصول من `pages/Hadith.tsx` (C6): دالة تحويل بيانات خالصة،
 * مالهاش أي علاقة بالعرض، وبتتختبر لوحدها.
 */

export interface RawEditionApiResponse {
  metadata?: {
    name?: string;
    sections?: Record<string, string>;
    section_detail?: Record<
      string,
      {
        hadithnumber_first?: number;
        hadithnumber_last?: number;
        arabicnumber_first?: number;
        arabicnumber_last?: number;
      }
    >;
  };
  hadiths?: Array<{
    hadithnumber: number;
    arabicnumber?: number;
    text: string;
    grades?: Array<{ name?: string; grade?: string }>;
    reference?: { book?: number; hadith?: number };
  }>;
}

export const HADITHS_PER_PAGE = 30;

export function parseCompleteBookResponse(
  book: HadithBookCollection,
  raw: RawEditionApiResponse | null | undefined
): { sections: HadithBookSection[]; hadiths: HadithBookEntry[] } {
  if (!raw || !Array.isArray(raw.hadiths) || raw.hadiths.length === 0) {
    return {
      sections: book.fallbackSections,
      hadiths: book.fallbackHadiths,
    };
  }

  const rawSections = raw.metadata?.sections ?? {};
  const rawDetails = raw.metadata?.section_detail ?? {};
  const sectionTitleMap = new Map<number, string>();
  const parsedSections: HadithBookSection[] = [];

  for (const [key, rawName] of Object.entries(rawSections)) {
    const secNum = Number(key);
    if (!Number.isFinite(secNum) || secNum <= 0) continue;
    if (!rawName && Object.keys(rawSections).length > 1) continue;

    const detail = rawDetails[key];
    const first = detail?.hadithnumber_first ?? 0;
    const last = detail?.hadithnumber_last ?? 0;
    const arabicTitle = translateHadithSectionTitle(rawName, secNum);
    sectionTitleMap.set(secNum, arabicTitle);

    parsedSections.push({
      id: key,
      number: secNum,
      title: arabicTitle,
      englishTitle: rawName,
      hadithFirst: first,
      hadithLast: last,
      count: last >= first && first > 0 ? last - first + 1 : 0,
    });
  }

  if (parsedSections.length === 0) {
    for (const fb of book.fallbackSections) {
      sectionTitleMap.set(fb.number, fb.title);
      parsedSections.push(fb);
    }
  }

  // A1: قبل اللوب مرة واحدة، مش لكل حديث.
  // قبل كده كل حديث كان بيعمل find على الأقسام، وفي حالة الفشل كان بيعمل
  // [...parsedSections].reverse().find — نسخة كاملة من المصفوفة + عكس لكل حديث.
  // دلوقتي: الأقسام اللي عندها مدى أرقام مرتبة مرة واحدة، والبحث فيها ثنائي.
  const rangedSections = parsedSections
    .filter((section) => section.hadithFirst > 0)
    .sort((a, b) => a.hadithFirst - b.hadithFirst);
  const fallbackTitleByNumber = new Map(book.fallbackSections.map((section) => [section.number, section.title]));

  const sectionFor = (hadithNumber: number): { exact: number | null; preceding: number | null } => {
    let low = 0;
    let high = rangedSections.length - 1;
    let precedingIndex = -1;
    while (low <= high) {
      const mid = (low + high) >> 1;
      if (rangedSections[mid].hadithFirst <= hadithNumber) {
        precedingIndex = mid;
        low = mid + 1;
      } else {
        high = mid - 1;
      }
    }
    if (precedingIndex < 0) return { exact: null, preceding: null };
    const candidate = rangedSections[precedingIndex];
    const withinRange = hadithNumber <= candidate.hadithLast;
    return {
      exact: withinRange ? candidate.number : null,
      preceding: candidate.number,
    };
  };

  const parsedHadiths: HadithBookEntry[] = [];
  for (const item of raw.hadiths) {
    const cleanText = item.text?.trim();
    if (!cleanText) continue;

    let secNum = item.reference?.book ?? 0;
    if (!secNum || !sectionTitleMap.has(secNum)) {
      const { exact, preceding } = sectionFor(item.hadithnumber);
      secNum = exact ?? preceding ?? parsedSections[0]?.number ?? 1;
    }

    const secTitle =
      sectionTitleMap.get(secNum) ??
      fallbackTitleByNumber.get(secNum) ??
      book.title;

    const rawGrade = item.grades?.[0]?.grade;
    const grade = rawGrade ? translateHadithGrade(rawGrade) : book.gradeSummary.split(" ")[0] || "صحيح";

    parsedHadiths.push({
      hadithnumber: item.hadithnumber,
      arabicnumber: item.arabicnumber,
      text: cleanText,
      sectionNumber: secNum,
      sectionTitle: secTitle,
      grade,
      referenceHadith: item.reference?.hadith,
    });
  }

  // Recompute exact counts per section
  const countsBySec = new Map<number, number>();
  for (const h of parsedHadiths) {
    countsBySec.set(h.sectionNumber, (countsBySec.get(h.sectionNumber) ?? 0) + 1);
  }
  const enrichedSections = parsedSections.map((s) => ({
    ...s,
    count: countsBySec.get(s.number) ?? s.count,
  }));

  return {
    sections: enrichedSections,
    hadiths: parsedHadiths.length > 0 ? parsedHadiths : book.fallbackHadiths,
  };
}

