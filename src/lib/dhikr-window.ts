/**
 * ربط الأذكار بوقتها من غير أي محتوى جديد: الموقع نفسه بيقول إن أذكار الصباح
 * «من الفجر إلى طلوع الشمس» وأذكار المساء «من العصر إلى المغرب»، فالمواقيت
 * اللي عندنا كفاية إننا نقول للقارئ دلوقتي وقت أنهي أذكار.
 *
 * مفيش هنا أي نص ديني جديد، ولا أي اجتهاد: الدالة بتقارن الساعة بمواقيت
 * الصلاة اللي راجعة من الـ API، وخلاص.
 */

export type DhikrWindowKey = "morning" | "evening";

export interface DhikrWindow {
  key: DhikrWindowKey;
  href: "/morning" | "/evening";
  label: string;
  /** الوقت اللي بتقف عنده التذكرة، بصيغة HH:MM. */
  endsAt: string;
  /** كام دقيقة باقية في النافذة. */
  minutesLeft: number;
}

const toMinutes = (value: string): number | null => {
  const match = /^(\d{1,2}):(\d{2})/.exec(value.trim());
  if (!match) return null;
  const hours = Number(match[1]);
  const minutes = Number(match[2]);
  if (!Number.isFinite(hours) || !Number.isFinite(minutes)) return null;
  if (hours > 23 || minutes > 59) return null;
  return hours * 60 + minutes;
};

/**
 * بيرجّع نافذة الذكر الحالية أو null.
 * الصباح: من الفجر لحد طلوع الشمس.
 * المساء: من العصر لحد المغرب.
 */
export function dhikrWindow(
  timings: Record<string, string | undefined>,
  now: Date | string = new Date()
): DhikrWindow | null {
  const currentMinutes = typeof now === "string" ? toMinutes(now) : now.getHours() * 60 + now.getMinutes();
  if (currentMinutes === null) return null;
  const fajr = timings.Fajr ? toMinutes(timings.Fajr) : null;
  const sunrise = timings.Sunrise ? toMinutes(timings.Sunrise) : null;
  const asr = timings.Asr ? toMinutes(timings.Asr) : null;
  const maghrib = timings.Maghrib ? toMinutes(timings.Maghrib) : null;

  if (fajr !== null && sunrise !== null) {
    const end = sunrise;
    if (currentMinutes >= fajr && currentMinutes < end) {
      return {
        key: "morning",
        href: "/morning",
        label: "وقت أذكار الصباح",
        endsAt: timings.Sunrise ?? `${Math.floor(end / 60)}:${String(end % 60).padStart(2, "0")}`,
        minutesLeft: end - currentMinutes,
      };
    }
  }

  if (asr !== null && maghrib !== null) {
    const end = maghrib;
    if (currentMinutes >= asr && currentMinutes < end) {
      return {
        key: "evening",
        href: "/evening",
        label: "وقت أذكار المساء",
        endsAt: timings.Maghrib ?? `${Math.floor(end / 60)}:${String(end % 60).padStart(2, "0")}`,
        minutesLeft: end - currentMinutes,
      };
    }
  }

  return null;
}
