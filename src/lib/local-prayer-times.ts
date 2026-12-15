import { CalculationMethod, Coordinates, PrayerTimes } from "adhan";

export const PRAYER_KEYS = ["Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha"] as const;
export type PrayerKey = (typeof PRAYER_KEYS)[number];
export type PrayerLocation = { lat: number; lon: number; zone: string; name: string };

function localDay(now: Date, zone: string) {
  const parts = new Intl.DateTimeFormat("en-US", {
    timeZone: zone, year: "numeric", month: "numeric", day: "numeric",
  }).formatToParts(now);
  return ["year", "month", "day"].map((key) => Number(parts.find((part) => part.type === key)?.value));
}

export function prayerDayKey(now: Date, zone: string) {
  return localDay(now, zone).join("-");
}

export function prayerClock(time: Date, zone: string) {
  return new Intl.DateTimeFormat("en-GB", {
    timeZone: zone, hourCycle: "h23", hour: "2-digit", minute: "2-digit",
  }).format(time);
}

export function localPrayerDays(location: PrayerLocation, now: Date) {
  const [year, month, day] = localDay(now, location.zone);
  const coordinates = new Coordinates(location.lat, location.lon);
  return [-1, 0, 1].map((delta) => {
    // Adhan reads the host calendar fields as the requested civil date.
    const civil = new Date(year, month - 1, day + delta, 12);
    const params = CalculationMethod.UmmAlQura();
    const hijriMonth = new Intl.DateTimeFormat("en-u-ca-islamic-umalqura", { month: "numeric" });
    // قاعدة رمضان بتخص اليوم اللي بنحسبه نفسه: أول يوم رمضان ١٢٠ دقيقة، وآخر
    // يوم قبله وآخر يوم بعده على ٩٠. (قبل كده كانت بتقرا بكرة، فكانت بتقدّم
    // القاعدة يوم وبتأخّرها يوم.)
    if (hijriMonth.format(civil) === "9") params.ishaInterval = 120;
    const times = new PrayerTimes(coordinates, civil, params);
    const daily = { Fajr: times.fajr, Sunrise: times.sunrise, Dhuhr: times.dhuhr,
      Asr: times.asr, Maghrib: times.maghrib, Isha: times.isha };
    if (!PRAYER_KEYS.every((key) => Number.isFinite(daily[key].getTime()))) throw new Error("Prayer times unavailable");
    return daily;
  });
}
