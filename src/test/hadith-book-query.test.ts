import { describe, expect, it } from "vitest";
import { normalizeQuestionText } from "@/lib/quranAndQuizUtils";
import { buildBookIndex, queryBook, type BookContent } from "@/lib/hadithBookQuery";
import type { HadithBookEntry, HadithBookSection } from "@/data/hadithData";

/**
 * البحث والترقيم في `lib/hadithBookQuery.ts` لازم يطلّعوا **نفس** نتايج
 * الكود اللي كان في `pages/Hadith.tsx` بالحرف.
 *
 * الاختبار مش بيثق في الوصف: بياخد نسخة من المنطق القديم زي ما كان (فلترة
 * على الباب + تطبيع مرة واحدة + مطابقة الرقم + البحث في المتن والعنوان)،
 * ويقارن مخرجاته بمخرجات الدالة الجديدة على نفس البيانات.
 */

// نسخة من المنطق القديم زي ما كان في pages/Hadith.tsx قبل العامل
function legacyQuery(
  edition: string,
  content: BookContent,
  activeSectionNumber: number | "all",
  bookSearchQuery: string,
  currentPage: number,
  perPage: number
): { total: number; hadiths: HadithBookEntry[] } {
  const normalizedBookText = new Map<string, { text: string; sectionTitle: string }>();
  for (const hadith of content.hadiths) {
    normalizedBookText.set(`${edition}-${hadith.hadithnumber}`, {
      text: normalizeQuestionText(hadith.text),
      sectionTitle: normalizeQuestionText(hadith.sectionTitle),
    });
  }

  const bySection =
    activeSectionNumber === "all"
      ? content.hadiths
      : content.hadiths.filter((h) => h.sectionNumber === activeSectionNumber);

  const q = normalizeQuestionText(bookSearchQuery);
  const filtered = !q
    ? bySection
    : bySection.filter((h) => {
        if (String(h.hadithnumber) === q.trim()) return true;
        const normalized = normalizedBookText.get(`${edition}-${h.hadithnumber}`);
        if (!normalized) return false;
        return normalized.text.includes(q) || normalized.sectionTitle.includes(q);
      });

  const totalBookPages = Math.max(1, Math.ceil(filtered.length / perPage));
  const safePage = Math.min(currentPage, totalBookPages);
  const start = (safePage - 1) * perPage;
  return { total: filtered.length, hadiths: filtered.slice(start, start + perPage) };
}

const EDITION = "ara-test-book";
const PER_PAGE = 30;

const sections: HadithBookSection[] = [
  { id: "1", number: 1, title: "كتاب بدء الوحي", englishTitle: "Revelation", hadithFirst: 1, hadithLast: 47, count: 47 },
  { id: "2", number: 2, title: "كتاب الإيمان", englishTitle: "Faith", hadithFirst: 48, hadithLast: 94, count: 47 },
  { id: "3", number: 3, title: "كتاب العلم", englishTitle: "Knowledge", hadithFirst: 95, hadithLast: 140, count: 46 },
];

const phrases = [
  "بني الإسلام على خمس",
  "إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ",
  "من حسن إسلام المرء تركه ما لا يعنيه",
  "الدين النصيحة",
  "لا يؤمن أحدكم حتى يحب لأخيه ما يحب لنفسه",
  "الطهور شطر الإيمان",
];

const hadiths: HadithBookEntry[] = Array.from({ length: 140 }, (_, i) => {
  const number = i + 1;
  const sectionNumber = (i % 3) + 1;
  const section = sections[sectionNumber - 1];
  return {
    hadithnumber: number,
    text: `${phrases[i % phrases.length]} — حديث رقم ${number} في ${section.title}`,
    sectionNumber,
    sectionTitle: section.title,
    grade: "صحيح",
  };
});

const content: BookContent = { sections, hadiths };
const index = buildBookIndex(EDITION, content);

const sectionChoices: (number | "all")[] = ["all", 1, 2, 3, 4];
const queries = [
  "",
  "  ",
  "الإسلام",
  "الاسلام",
  "الأَعْمَالُ",
  "١٢٣",
  "123",
  "7",
  "كتاب العلم",
  "لا يوجد",
  "النِّيَّاتِ",
];
const pages = [1, 2, 3, 5, 40];

describe("hadithBookQuery — نفس نتايج البحث القديم بالحرف", () => {
  it("كل تركيبة (باب × بحث × صفحة) بتطلّع نفس العدد ونفس الأحاديث", () => {
    let compared = 0;
    for (const section of sectionChoices) {
      for (const query of queries) {
        for (const page of pages) {
          const expected = legacyQuery(EDITION, content, section, query, page, PER_PAGE);
          const actual = queryBook(EDITION, content, index, {
            section,
            query,
            page,
            perPage: PER_PAGE,
          });
          expect(actual.total, `total — باب ${section} بحث "${query}"`).toBe(expected.total);
          expect(
            actual.hadiths.map((h) => h.hadithnumber),
            `أحاديث — باب ${section} بحث "${query}" صفحة ${page}`
          ).toEqual(expected.hadiths.map((h) => h.hadithnumber));
          compared += 1;
        }
      }
    }
    expect(compared).toBe(sectionChoices.length * queries.length * pages.length);
  });

  it("مطابقة رقم الحديث بالرقم بتشتغل زي الأول", () => {
    const result = queryBook(EDITION, content, index, {
      section: "all",
      query: "42",
      page: 1,
      perPage: PER_PAGE,
    });
    expect(result.hadiths[0]?.hadithnumber).toBe(42);
  });

  it("البحث في عنوان الباب بيرجّع أحاديث الباب ده", () => {
    const result = queryBook(EDITION, content, index, {
      section: "all",
      query: "كتاب العلم",
      page: 1,
      perPage: PER_PAGE,
    });
    expect(result.total).toBeGreaterThan(0);
    expect(result.hadiths.every((h) => h.sectionNumber === 3)).toBe(true);
  });

  it("الصفحة اللي بعد الآخر بتتقصّ على آخر صفحة زي الشاشة القديمة", () => {
    const lastPage = Math.ceil(hadiths.length / PER_PAGE);
    const result = queryBook(EDITION, content, index, {
      section: "all",
      query: "",
      page: 99,
      perPage: PER_PAGE,
    });
    expect(result.total).toBe(hadiths.length);
    expect(result.hadiths[0]?.hadithnumber).toBe((lastPage - 1) * PER_PAGE + 1);
    expect(result.hadiths.length).toBeGreaterThan(0);
  });

  it("رقم صفحة صفر أو سالب مبيطلعش صفحة سالبة", () => {
    const result = queryBook(EDITION, content, index, {
      section: "all",
      query: "",
      page: 0,
      perPage: PER_PAGE,
    });
    expect(result.hadiths[0]?.hadithnumber).toBe(1);
  });

  it("الترقيم مقصوص على حجم الصفحة", () => {
    const result = queryBook(EDITION, content, index, {
      section: "all",
      query: "",
      page: 1,
      perPage: PER_PAGE,
    });
    expect(result.hadiths).toHaveLength(PER_PAGE);
  });
});
