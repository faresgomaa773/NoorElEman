import { normalizeSearch } from "@/lib/unified-search";

/**
 * Names visitors type for a specific ayah. The ayah text never contains these
 * names, so a text search can never find them. Names only: no scripture is
 * written here, and every name below is one the project's own data already uses
 * (see the quiz options and the adhkar sources in src/data/islamicData.ts).
 */
export type AyahAlias = { name: string; surah: number; ayah: number };

export const AYAH_ALIASES: AyahAlias[] = [
  { name: "آية الكرسي", surah: 2, ayah: 255 },
  { name: "أعظم آية", surah: 2, ayah: 255 },
  { name: "آية الدين", surah: 2, ayah: 282 },
];

/**
 * Everyday names for the adhkar sections. The section titles say "الصباح" and
 * "المساء"; visitors type "الصبح" and "المسا".
 */
export const AZKAR_KEYWORDS: Record<string, string> = {
  morning: "الصبح صباح الفجر أذكار الصباح",
  evening: "المسا مساء المغرب أذكار المساء",
};

export function findAyahAlias(query: string): AyahAlias | null {
  const phrase = normalizeSearch(query);
  if (!phrase) return null;
  return AYAH_ALIASES.find((alias) => {
    const name = normalizeSearch(alias.name);
    return phrase === name || phrase.includes(name);
  }) ?? null;
}
