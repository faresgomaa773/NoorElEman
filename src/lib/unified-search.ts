import { normalizeArabicText } from "@/lib/arabic-normalize";

export type SearchResult = {
  id: string;
  title: string;
  text: string;
  href: string;
  /** Extra searchable words that are never displayed (sources, virtues, narrators, aliases). */
  keywords?: string;
};

export function normalizeSearch(text: string) {
  return normalizeArabicText(text);
}

export function searchSection(items: SearchResult[], query: string, limit = 6) {
  const phrase = normalizeSearch(query);
  if (!phrase) return [];
  const words = phrase.split(" ");
  return items.map((item) => {
    const title = normalizeSearch(item.title);
    const full = `${title} ${normalizeSearch(item.text)} ${normalizeSearch(item.keywords ?? "")}`;
    const score = title === phrase ? 3 : title.includes(phrase) ? 2 : full.includes(phrase) ? 1 : 0;
    return { item, score, matches: words.every((word) => full.includes(word)) };
  }).filter(({ matches }) => matches).sort((a, b) => b.score - a.score)
    .slice(0, limit).map(({ item }) => item);
}
