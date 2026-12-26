import { describe, expect, it } from "vitest";
import { normalizeArabicText } from "@/lib/arabic-normalize";
import { normalizeSearch, searchSection } from "@/lib/unified-search";
import { normalizeQuestionText } from "@/lib/quranAndQuizUtils";

/**
 * مُطبِّع واحد للمشروع كله.
 *
 * كان فيه اتنين: `normalizeSearch` في `unified-search.ts` و
 * `normalizeQuestionText` في `quranAndQuizUtils.ts`. الاتنين بيطبّعوا الحروف
 * العربي بنفس الشكل تقريبًا، بس بيختلفوا في الرموز: واحد بيحوّل كل رمز لمسافة
 * والتاني بيسيب رموز زي `%` و`#` و`+`، فكان ممكن نفس الكويري يدوّر في شاشة
 * ويلاقي، وفي شاشة تانية ميطابقش.
 *
 * الاختبار ده بيثبت إن المدخلين بقوا بيدّوا نفس الناتج بالحرف على نفس الكويري.
 */

const QUERIES = [
  "الصلاة",
  "الصَّلَاة",
  "ٱلْهُدَى",
  "أَذكَارُ المَسَاءِ والصَّـلاة  ۚ",
  "سورة البقرة: 255",
  "آية الكرسي",
  "اية الكرسي",
  "50%",
  "#1",
  "دعاء+ذكر",
  "قرآن (كريم)",
  "الإخلاص - التوحيد",
  "  مسافات   كتير  ",
  "بِسْمِ اللَّهِ الرَّحْمَنِ الرَّحِيمِ",
  "اللهم إني أسألك",
  "123",
  "١٢٣",
  "ﷺ",
  "",
];

describe("مُطبِّع عربي واحد", () => {
  it("normalizeSearch و normalizeQuestionText بيدّوا نفس الناتج لكل كويري", () => {
    for (const query of QUERIES) {
      expect(normalizeSearch(query), `كويري: ${query}`).toBe(normalizeQuestionText(query));
    }
  });

  it("الاتنين بينادوا نفس الدالة الأساسية", () => {
    for (const query of QUERIES) {
      expect(normalizeSearch(query)).toBe(normalizeArabicText(query));
      expect(normalizeQuestionText(query)).toBe(normalizeArabicText(query));
    }
  });

  it("التطبيع بيتعامل صح مع الحروف والعلامات", () => {
    expect(normalizeArabicText("أَذكَارُ المَسَاءِ والصَّـلاة  ۚ")).toBe("اذكار المساء والصلاه");
    expect(normalizeArabicText("ٱلْهُدَى")).toBe("الهدي");
    expect(normalizeArabicText("سورة البقرة: 255")).toBe("سوره البقره 255");
    expect(normalizeArabicText("50%")).toBe("50");
    expect(normalizeArabicText("دعاء+ذكر")).toBe("دعاء ذكر");
    expect(normalizeArabicText("  مسافات   كتير  ")).toBe("مسافات كتير");
  });
});

describe("نتايج البحث واحدة من المدخلين", () => {
  const entries = [
    { id: "a", title: "سورة البقرة: 255", text: "آية الكرسي", href: "/quran/2" },
    { id: "b", title: "أذكار الصباح", text: "سبحان الله وبحمده", href: "/morning" },
    { id: "c", title: "دعاء الرزق", text: "اللهم ارزقني 50% زيادة", href: "/duas" },
  ];

  const queries = ["البقرة", "255", "آية الكرسي", "50%", "سبحان", "أذكار", "الصباح", "قرآن"];

  it("كل كويري بيرجّع نفس العناصر زي ما البحث بالنص المطبّع بيرجّع", () => {
    for (const query of queries) {
      const viaSearch = searchSection(entries, query).map((item) => item.id);
      const phrase = normalizeQuestionText(query);
      const viaQuestionText = entries
        .filter((item) => {
          const full = `${normalizeQuestionText(item.title)} ${normalizeQuestionText(item.text)}`;
          return phrase.split(" ").every((word) => full.includes(word));
        })
        .map((item) => item.id);
      expect(viaSearch, `كويري: ${query}`).toEqual(viaQuestionText);
    }
  });

  it("البحث بالرمز بيرجّع نفس نتيجة البحث بالكلمة", () => {
    expect(searchSection(entries, "50%").map((i) => i.id)).toEqual(searchSection(entries, "50").map((i) => i.id));
    expect(searchSection(entries, "البقرة:").map((i) => i.id)).toEqual(searchSection(entries, "البقرة").map((i) => i.id));
  });
});
