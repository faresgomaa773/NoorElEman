/**
 * أنواع بيانات القرآن المشتركة بين الصفحة والكومبوننتس.
 *
 * كانت معرّفة جوّه `pages/Quran.tsx`؛ اتفصلت في C6 عشان الكومبوننتس
 * المستخرجة تستخدم نفس التعريف من غير import دائري.
 */
export interface Surah {
  number: number;
  name: string;
  englishName: string;
  englishNameTranslation: string;
  numberOfAyahs: number;
  revelationType: string;
}

export interface Ayah {
  numberInSurah: number;
  number: number;
  text: string;
}
