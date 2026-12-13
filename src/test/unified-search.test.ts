import { describe, expect, it } from "vitest";
import { normalizeSearch, searchSection } from "@/lib/unified-search";
import { findAyahAlias } from "@/lib/search-aliases";

const entries = [
  { id: "body", title: "ذكر", text: "الْحَمْدُ لِلَّهِ والصلاة", href: "/morning" },
  { id: "title", title: "الصَّلَاة", text: "", href: "/duas" },
  { id: "other", title: "الحمد", text: "", href: "/quran" },
];

describe("unified search", () => {
  it("normalizes common Arabic letter and diacritic variants without changing display text", () => {
    expect(normalizeSearch("أَذكَارُ المَسَاءِ والصَّـلاة  ۚ")).toBe("اذكار المساء والصلاه");
    expect(normalizeSearch("ٱلْهُدَى")).toBe("الهدي");
    expect(searchSection(entries, "الصلاه")).toEqual([entries[1], entries[0]]);
  });
  it("requires each term and caps the results per section", () => {
    expect(searchSection(entries, "الصلاه الحمد")).toEqual([entries[0]]);
    expect(searchSection(entries, "الحمد", 1)).toEqual([entries[2]]);
    expect(searchSection(entries, "  ۚ  ")).toEqual([]);
  });
});

describe("search coverage", () => {
  it("matches words that only live in the extra keywords, without showing them", () => {
    const withKeywords = [
      { id: "azkar", title: "أذكار الصباح", text: "ذكر", href: "/morning", keywords: "آية الكرسي — سورة البقرة: 255 الصبح" },
      { id: "plain", title: "أذكار المساء", text: "ذكر", href: "/evening" },
    ];
    expect(searchSection(withKeywords, "آية الكرسي")).toEqual([withKeywords[0]]);
    expect(searchSection(withKeywords, "الصبح")).toEqual([withKeywords[0]]);
  });

  it("resolves the common names for well-known ayat", () => {
    expect(findAyahAlias("آية الكرسي")).toEqual({ name: "آية الكرسي", surah: 2, ayah: 255 });
    expect(findAyahAlias("اية الكرسي")?.ayah).toBe(255);
    expect(findAyahAlias("آية الدين")?.ayah).toBe(282);
    expect(findAyahAlias("الكهف")).toBeNull();
    expect(findAyahAlias("")).toBeNull();
  });
});
