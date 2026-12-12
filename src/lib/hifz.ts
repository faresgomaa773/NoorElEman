/**
 * وضع الحفظ: تكرار الآية، وإخفاء الكلمات تدريجيًا لحد «اختبرني»، وقائمة
 * مراجعة بسيطة. كل حاجة محلية على الجهاز، ومفيش أي تقييم للتلاوة بالصوت.
 */

export const HIFZ_STORAGE_KEY = "noor-hifz-review-v1";

/** مستويات الإخفاء: من النص كامل لحد إخفاء كل الكلمات. */
export const HIDE_LEVELS = [0, 25, 50, 75, 100] as const;
export type HideLevel = (typeof HIDE_LEVELS)[number];

export interface HifzItem {
  id: string;
  surahNumber: number;
  surahName: string;
  englishName: string;
  ayahNumberInSurah: number;
  text: string;
  addedAt: string;
}

export interface HifzWord {
  text: string;
  hidden: boolean;
}

/** الكلمات من غير ما نفقد علامات الوقف اللي جوه الآية. */
export function splitWords(text: string): string[] {
  return text.trim().split(/\s+/).filter(Boolean);
}

/**
 * بيوزّع الإخفاء من آخر الآية للأول: أول ما يبدأ الحفظ بيختفي آخر كلمة،
 * وكل ما المستوى يزيد بيختفي اللي قبلها. الترتيب ده بيخلّي القارئ يجرّب
 * يفتكر الباقي بدل ما يقرأ من فوق.
 */
export function hideWords(words: string[], level: HideLevel, revealFirst = false): HifzWord[] {
  if (level <= 0) return words.map((text) => ({ text, hidden: false }));
  const count = Math.max(1, Math.round((words.length * level) / 100));
  const firstShown = revealFirst ? 1 : 0;
  return words.map((text, index) => {
    const hideFrom = words.length - count;
    const hidden = index >= hideFrom && index >= firstShown;
    return { text, hidden };
  });
}

export function isHifzItem(value: unknown): value is HifzItem {
  if (!value || typeof value !== "object") return false;
  const item = value as Partial<HifzItem>;
  return (
    typeof item.id === "string" &&
    typeof item.surahNumber === "number" &&
    item.surahNumber >= 1 &&
    item.surahNumber <= 114 &&
    typeof item.ayahNumberInSurah === "number" &&
    item.ayahNumberInSurah >= 1 &&
    typeof item.text === "string" &&
    typeof item.surahName === "string" &&
    typeof item.englishName === "string"
  );
}

export function loadHifzList(
  storage: Pick<Storage, "getItem"> | undefined = typeof window !== "undefined" ? window.localStorage : undefined
): HifzItem[] {
  if (!storage) return [];
  try {
    const raw = storage.getItem(HIFZ_STORAGE_KEY);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    if (!Array.isArray(parsed)) return [];
    return parsed.filter(isHifzItem);
  } catch {
    return [];
  }
}

export function saveHifzList(
  items: HifzItem[],
  storage: Pick<Storage, "setItem"> | undefined = typeof window !== "undefined" ? window.localStorage : undefined
): HifzItem[] {
  if (storage) {
    try {
      storage.setItem(HIFZ_STORAGE_KEY, JSON.stringify(items));
    } catch {
      // مساحة التخزين مليانة: القائمة بتفضل في الذاكرة.
    }
  }
  return items;
}

export function hifzId(surahNumber: number, ayahNumberInSurah: number): string {
  return `${surahNumber}:${ayahNumberInSurah}`;
}

/** بيضيف الآية مرة واحدة بس، ويرجّع نفس القائمة لو كانت موجودة. */
export function addHifzItem(items: HifzItem[], item: Omit<HifzItem, "id" | "addedAt">, now: Date = new Date()): HifzItem[] {
  const id = hifzId(item.surahNumber, item.ayahNumberInSurah);
  if (items.some((existing) => existing.id === id)) return items;
  return [...items, { ...item, id, addedAt: now.toISOString() }];
}

export function removeHifzItem(items: HifzItem[], id: string): HifzItem[] {
  return items.filter((item) => item.id !== id);
}

/** الآيات اللي بقالها أطول وقت في القائمة، عشان المراجعة تبدأ بالقديم. */
export function reviewQueue(items: HifzItem[]): HifzItem[] {
  return [...items].sort((a, b) => a.addedAt.localeCompare(b.addedAt));
}
