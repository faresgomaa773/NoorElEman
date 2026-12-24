import { normalizeQuestionText } from "@/lib/quranAndQuizUtils";
import type { HadithBookEntry, HadithBookSection } from "@/data/hadithData";

/**
 * البحث والترقيم جوه كتاب حديث — منطق واحد بيستخدمه العامل والمسار المتزامن.
 *
 * الشرط: نتايج البحث لازم تفضل **زي ما هي بالحرف**. عشان كده المنطق هنا
 * منقول من `pages/Hadith.tsx` زي ما هو (نفس التطبيع، نفس مقارنة الرقم،
 * نفس ترتيب الشروط)، والاتنين بينادوا نفس الدالة.
 */

export interface BookContent {
  sections: HadithBookSection[];
  hadiths: HadithBookEntry[];
}

export interface BookIndex {
  /** مفتاح الحديث (edition-hadithnumber) → نص مطبّع للمتن ولعنوان الباب. */
  normalized: Map<string, { text: string; sectionTitle: string }>;
}

export interface BookQuery {
  section: number | "all";
  query: string;
  page: number;
  perPage: number;
}

export interface BookQueryResult {
  /** عدد الأحاديث المطابقة كلها، مش الصفحة. */
  total: number;
  hadiths: HadithBookEntry[];
}

export function entryKey(edition: string, hadithnumber: number): string {
  return `${edition}-${hadithnumber}`;
}

export function buildBookIndex(edition: string, content: BookContent): BookIndex {
  const normalized = new Map<string, { text: string; sectionTitle: string }>();
  for (const hadith of content.hadiths) {
    normalized.set(entryKey(edition, hadith.hadithnumber), {
      text: normalizeQuestionText(hadith.text),
      sectionTitle: normalizeQuestionText(hadith.sectionTitle),
    });
  }
  return { normalized };
}

export function queryBook(
  edition: string,
  content: BookContent,
  index: BookIndex,
  { section, query, page, perPage }: BookQuery,
): BookQueryResult {
  const bySection =
    section === "all"
      ? content.hadiths
      : content.hadiths.filter((h) => h.sectionNumber === section);

  const q = normalizeQuestionText(query);
  const matching = !q
    ? bySection
    : bySection.filter((h) => {
        if (String(h.hadithnumber) === q.trim()) return true;
        const normalized = index.normalized.get(entryKey(edition, h.hadithnumber));
        if (!normalized) return false;
        return normalized.text.includes(q) || normalized.sectionTitle.includes(q);
      });

  // نفس سلوك الشاشة القديمة: الصفحة بتتقصّ على آخر صفحة موجودة، فلو البحث
  // قلّل النتايج والمستخدم كان على صفحة بعيدة بيشوف آخر صفحة مش شاشة فاضية.
  const totalPages = Math.max(1, Math.ceil(matching.length / perPage));
  const safePage = Math.min(Math.max(1, page), totalPages);
  const start = (safePage - 1) * perPage;
  return { total: matching.length, hadiths: matching.slice(start, start + perPage) };
}
