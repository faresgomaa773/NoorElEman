/**
 * الورد والختمة: تتبّع شخصي محفوظ على جهاز القارئ، من غير حساب ومن غير نقاط.
 *
 * المنطق هنا نقي ومختبَر، والتخزين ملفوف في دوال صغيرة حتى يُختبر بـ Storage
 * مزيف. ما فيش أي اتصال بالشبكة: الورد ملك القارئ، ومحدش محتاج يعرف عنه حاجة.
 */

export interface WirdPosition {
  surahNumber: number;
  /** الاسم الإنجليزي زي ما الـ API بيرجّعه، عشان نبني منه رابط السورة. */
  englishName: string;
  surahName: string;
  ayahNumberInSurah: number;
}

export interface WirdState {
  /** مدة الختمة بالأيام. */
  days: 30 | 60;
  /** تاريخ البداية ISO. */
  startedAt: string;
  /** آخر موضع وصل له القارئ، أو null لو لسه ما علّمش. */
  position: WirdPosition | null;
  /** آخر مرة اتغيّر فيها الورد. */
  updatedAt: string;
}

export const WIRD_STORAGE_KEY = "noor-wird-v1";

/** عدد آيات المصحف كاملًا (رواية حفص عن عاصم). */
export const TOTAL_AYAHS = 6236;

/**
 * بدايات الأجزاء الثلاثين (سورة، آية) في مصحف حفص.
 * مأخوذة من بيانات alquran.cloud نفسها (api.alquran.cloud/v1/meta، قسم juzs)،
 * مش من الذاكرة: الجزء ١ = ١:١، ٢ = ٢:١٤٢، ٢٣ = ٣٦:٢٨، ٣٠ = ٧٨:١.
 */
export const JUZ_STARTS: readonly { surah: number; ayah: number }[] = [
  { surah: 1, ayah: 1 }, { surah: 2, ayah: 142 }, { surah: 2, ayah: 253 }, { surah: 3, ayah: 93 },
  { surah: 4, ayah: 24 }, { surah: 4, ayah: 148 }, { surah: 5, ayah: 82 }, { surah: 6, ayah: 111 },
  { surah: 7, ayah: 88 }, { surah: 8, ayah: 41 }, { surah: 9, ayah: 93 }, { surah: 11, ayah: 6 },
  { surah: 12, ayah: 53 }, { surah: 15, ayah: 1 }, { surah: 17, ayah: 1 }, { surah: 18, ayah: 75 },
  { surah: 21, ayah: 1 }, { surah: 23, ayah: 1 }, { surah: 25, ayah: 21 }, { surah: 27, ayah: 56 },
  { surah: 29, ayah: 46 }, { surah: 33, ayah: 31 }, { surah: 36, ayah: 28 }, { surah: 39, ayah: 32 },
  { surah: 41, ayah: 47 }, { surah: 46, ayah: 1 }, { surah: 51, ayah: 31 }, { surah: 58, ayah: 1 },
  { surah: 67, ayah: 1 }, { surah: 78, ayah: 1 },
];

/**
 * عدد آيات كل سورة بالترتيب، من ١ (الفاتحة) إلى ١١٤ (الناس).
 * الاختبار بيتأكد إن المجموع ٦٢٣٦ وإن السور المشهورة بأعدادها الصح.
 */
export const SURAH_AYAH_COUNTS: readonly number[] = [
  7, 286, 200, 176, 120, 165, 206, 75, 129, 109, 123, 111, 43, 52, 99, 128, 111, 110, 98, 135,
  112, 78, 118, 64, 77, 227, 93, 88, 69, 60, 34, 30, 73, 54, 45, 83, 182, 88, 75, 85, 54, 53,
  89, 59, 37, 35, 38, 29, 18, 45, 60, 49, 62, 55, 78, 96, 29, 22, 24, 13, 14, 11, 11, 18, 12, 12,
  30, 52, 52, 44, 28, 28, 20, 56, 40, 31, 50, 40, 46, 42, 29, 19, 36, 25, 22, 17, 19, 26, 30, 20,
  15, 21, 11, 8, 8, 19, 5, 8, 8, 11, 11, 8, 3, 9, 5, 4, 7, 3, 6, 3, 5, 4, 5, 6,
];

/** رقم الآية على مستوى المصحف كله (١ إلى ٦٢٣٦). */
export function globalAyahIndex(position: Pick<WirdPosition, "surahNumber" | "ayahNumberInSurah">): number {
  const surahIndex = Math.min(Math.max(position.surahNumber, 1), 114) - 1;
  let before = 0;
  for (let i = 0; i < surahIndex; i += 1) before += SURAH_AYAH_COUNTS[i];
  const ayah = Math.min(Math.max(position.ayahNumberInSurah, 1), SURAH_AYAH_COUNTS[surahIndex]);
  return before + ayah;
}

/** الجزء اللي فيه الموضع ده (١ إلى ٣٠). */
export function juzAt(position: Pick<WirdPosition, "surahNumber" | "ayahNumberInSurah">): number {
  const index = globalAyahIndex(position);
  let juz = 1;
  JUZ_STARTS.forEach((start, i) => {
    if (index >= globalAyahIndex({ surahNumber: start.surah, ayahNumberInSurah: start.ayah })) juz = i + 1;
  });
  return juz;
}

/** الورد اليومي بوحدات الجزء: جزء كامل في ٣٠ يوم، ونصف جزء في ٦٠. */
export function dailyTargetJuz(days: 30 | 60): number {
  return days === 30 ? 1 : 0.5;
}

export interface WirdProgress {
  /** الجزء اللي القارئ واقف فيه، أو null لو ما علّمش موضعه. */
  juz: number | null;
  /** الآيات المقروءة حسب الموضع الحالي. */
  read: number;
  remaining: number;
  /** نسبة الإنجاز ٠ إلى ١٠٠ محسوبة على الأجزاء، مش على عدد الآيات. */
  percent: number;
  /** الورد اليومي بالجزء. */
  dailyJuz: number;
  /** الأجزاء اللي فاضلة تقريبًا. */
  remainingJuz: number;
  /** هل القارئ متأخر عن جدول خطته؟ (بالأيام) */
  behindByDays: number;
}

/**
 * التقدم محسوب من الموضع فقط، مش من عدّاد منفصل، عشان ما يبقاش فيه رقمين
 * متضاربين: اللي بيعلّم موقفه هو اللي بيحدد تقدمه.
 *
 * النسبة على الأجزاء مش على عدد الآيات: عدد الآيات مش متوزّع بالتساوي على
 * الصفحات، فلو حسبناها بالآيات القارئ في يس يبان في ٥٩٪ وهو في الجزء ٢٣ من ٣٠.
 */
export function wirdProgress(state: WirdState, now: Date = new Date()): WirdProgress {
  const dailyJuz = dailyTargetJuz(state.days);
  const read = state.position ? globalAyahIndex(state.position) : 0;
  const remaining = Math.max(TOTAL_AYAHS - read, 0);
  const juz = state.position ? juzAt(state.position) : null;

  let percent = 0;
  if (state.position && juz) {
    const startIndex = globalAyahIndex({ surahNumber: JUZ_STARTS[juz - 1].surah, ayahNumberInSurah: JUZ_STARTS[juz - 1].ayah });
    const endIndex =
      juz < 30
        ? globalAyahIndex({ surahNumber: JUZ_STARTS[juz].surah, ayahNumberInSurah: JUZ_STARTS[juz].ayah })
        : TOTAL_AYAHS + 1;
    const withinJuz = Math.min(Math.max((read - startIndex) / (endIndex - startIndex), 0), 1);
    percent = Math.round(((juz - 1 + withinJuz) / 30) * 1000) / 10;
  }

  const started = new Date(state.startedAt).getTime();
  const elapsedDays = Number.isFinite(started)
    ? Math.max(0, Math.floor((now.getTime() - started) / 86_400_000))
    : 0;
  // آخر اليوم رقم (elapsedDays + 1)، يعني أول يوم مطلوب فيه ورد واحد فقط.
  const expectedJuz = Math.min(dailyJuz * (elapsedDays + 1), 30);
  const readJuz = percent / 100 * 30;

  return {
    juz,
    read,
    remaining,
    percent,
    dailyJuz,
    remainingJuz: Math.max(Math.round((30 - readJuz) * 10) / 10, 0),
    behindByDays: Math.round((expectedJuz - readJuz) / dailyJuz),
  };
}

function isPosition(value: unknown): value is WirdPosition {
  if (!value || typeof value !== "object") return false;
  const p = value as Partial<WirdPosition>;
  return (
    typeof p.surahNumber === "number" &&
    p.surahNumber >= 1 &&
    p.surahNumber <= 114 &&
    typeof p.ayahNumberInSurah === "number" &&
    p.ayahNumberInSurah >= 1 &&
    typeof p.englishName === "string" &&
    typeof p.surahName === "string"
  );
}

export function loadWird(
  storage: Pick<Storage, "getItem"> | undefined = typeof window !== "undefined" ? window.localStorage : undefined
): WirdState | null {
  if (!storage) return null;
  try {
    const raw = storage.getItem(WIRD_STORAGE_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as Partial<WirdState>;
    if (parsed.days !== 30 && parsed.days !== 60) return null;
    if (typeof parsed.startedAt !== "string") return null;
    return {
      days: parsed.days,
      startedAt: parsed.startedAt,
      position: isPosition(parsed.position) ? parsed.position : null,
      updatedAt: typeof parsed.updatedAt === "string" ? parsed.updatedAt : parsed.startedAt,
    };
  } catch {
    return null;
  }
}

export function saveWird(
  state: WirdState,
  storage: Pick<Storage, "setItem"> | undefined = typeof window !== "undefined" ? window.localStorage : undefined
): WirdState {
  if (storage) {
    try {
      storage.setItem(WIRD_STORAGE_KEY, JSON.stringify(state));
    } catch {
      // مساحة التخزين مليانة: الورد بيفضل شغّال في الذاكرة لحد ما الصفحة تقفل.
    }
  }
  return state;
}

export function clearWird(
  storage: Pick<Storage, "removeItem"> | undefined = typeof window !== "undefined" ? window.localStorage : undefined
): void {
  if (!storage) return;
  try {
    storage.removeItem(WIRD_STORAGE_KEY);
  } catch {
    // تجاهل
  }
}

export function startWird(days: 30 | 60, now: Date = new Date()): WirdState {
  const stamp = now.toISOString();
  return { days, startedAt: stamp, position: null, updatedAt: stamp };
}

export function withPosition(state: WirdState, position: WirdPosition, now: Date = new Date()): WirdState {
  return { ...state, position, updatedAt: now.toISOString() };
}

/** نص جاهز للعرض: «سورة البقرة • الآية ٥». */
export function formatWirdPosition(position: WirdPosition): string {
  return `سورة ${position.surahName} • الآية ${position.ayahNumberInSurah}`;
}
