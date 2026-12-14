import { localPrayerDays, prayerClock, prayerDayKey, type PrayerKey, type PrayerLocation } from "@/lib/local-prayer-times";
import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { motion, AnimatePresence } from "framer-motion";
import { Link } from "react-router-dom";
import { dhikrWindow } from "@/lib/dhikr-window";
import { toArabicNumerals } from "@/lib/quranAndQuizUtils";
import { IconMosque } from "@tabler/icons-react";
import {
  MapPin,
  Sun,
  Sunrise,
  Sunset,
  Moon,
  CloudSun,
  RefreshCw,
  Calendar,
} from "lucide-react";
import { cn } from "@/lib/utils";

const PRAYERS: { key: PrayerKey; ar: string; icon: typeof Sun }[] = [
  { key: "Fajr", ar: "الفجر", icon: Sunrise },
  { key: "Sunrise", ar: "الشروق", icon: Sun },
  { key: "Dhuhr", ar: "الظهر", icon: CloudSun },
  { key: "Asr", ar: "العصر", icon: Sun },
  { key: "Maghrib", ar: "المغرب", icon: Sunset },
  { key: "Isha", ar: "العشاء", icon: Moon },
];

const COUNTABLE = PRAYERS.filter((p) => p.key !== "Sunrise");

const CITY_STORAGE_KEY = "noor-prayer-city";

const CITIES: { id: string; name: string; lat: number; lon: number; zone: string }[] = [
  { id: "makkah", name: "مكة المكرمة", lat: 21.4225, lon: 39.8262, zone: "Asia/Riyadh" },
  { id: "madinah", name: "المدينة المنورة", lat: 24.4672, lon: 39.6111, zone: "Asia/Riyadh" },
  { id: "riyadh", name: "الرياض", lat: 24.7136, lon: 46.6753, zone: "Asia/Riyadh" },
  { id: "jeddah", name: "جدة", lat: 21.4858, lon: 39.1925, zone: "Asia/Riyadh" },
  { id: "dammam", name: "الدمام", lat: 26.4207, lon: 50.0888, zone: "Asia/Riyadh" },
  { id: "abha", name: "أبها", lat: 18.2164, lon: 42.5053, zone: "Asia/Riyadh" },
  { id: "tabuk", name: "تبوك", lat: 28.3835, lon: 36.5662, zone: "Asia/Riyadh" },
  { id: "cairo", name: "القاهرة", lat: 30.0444, lon: 31.2357, zone: "Africa/Cairo" },
  { id: "alexandria", name: "الإسكندرية", lat: 31.2001, lon: 29.9187, zone: "Africa/Cairo" },
  { id: "khartoum", name: "الخرطوم", lat: 15.5007, lon: 32.5599, zone: "Africa/Khartoum" },
  { id: "amman", name: "عمّان", lat: 31.9539, lon: 35.9106, zone: "Asia/Amman" },
  { id: "dubai", name: "دبي", lat: 25.2048, lon: 55.2708, zone: "Asia/Dubai" },
  { id: "doha", name: "الدوحة", lat: 25.2854, lon: 51.531, zone: "Asia/Qatar" },
  { id: "kuwait", name: "مدينة الكويت", lat: 29.3759, lon: 47.9774, zone: "Asia/Kuwait" },
  { id: "beirut", name: "بيروت", lat: 33.8938, lon: 35.5018, zone: "Asia/Beirut" },
  { id: "baghdad", name: "بغداد", lat: 33.3152, lon: 44.3661, zone: "Asia/Baghdad" },
  { id: "casablanca", name: "الدار البيضاء", lat: 33.5731, lon: -7.5898, zone: "Africa/Casablanca" },
  { id: "tunis", name: "تونس", lat: 36.8065, lon: 10.1815, zone: "Africa/Tunis" },
  { id: "algiers", name: "الجزائر", lat: 36.7538, lon: 3.0588, zone: "Africa/Algiers" },
  { id: "istanbul", name: "إسطنبول", lat: 41.0082, lon: 28.9784, zone: "Europe/Istanbul" },
  { id: "london", name: "لندن", lat: 51.5074, lon: -0.1278, zone: "Europe/London" },
];

/** Hijri date from one place, so the day, month and year never repeat. */
const formatHijri = (date: Date, withWeekday = true, timeZone?: string): string => {
  try {
    return new Intl.DateTimeFormat("ar-SA-u-ca-islamic-umalqura", {
      ...(withWeekday ? { weekday: "long" as const } : {}),
      timeZone,
      day: "numeric",
      month: "long",
      year: "numeric",
    }).format(date);
  } catch {
    return "";
  }
};

const parseHoursMinutes = (t: string): [number, number] => {
  const clean = t.trim().split(" ")[0];
  const [h, m] = clean.split(":").map(Number);
  return [Number.isFinite(h) ? h : 0, Number.isFinite(m) ? m : 0];
};

const fmt = (t: string) => {
  const [h, m] = parseHoursMinutes(t);
  const p = h >= 12 ? "م" : "ص";
  return `${h % 12 || 12}:${m.toString().padStart(2, "0")} ${p}`;
};

const GEO_KEY = "noor-prayer-position-v1";
const defaultCity = CITIES[0];

function readPreference() {
  try {
    const preset = CITIES.find((item) => item.id === localStorage.getItem(CITY_STORAGE_KEY));
    if (preset) return { id: preset.id, location: preset };
    const geo = JSON.parse(localStorage.getItem(GEO_KEY) ?? "null");
    if (geo && Number.isFinite(geo.lat) && Math.abs(geo.lat) <= 90 &&
        Number.isFinite(geo.lon) && Math.abs(geo.lon) <= 180) {
      const zone = Intl.DateTimeFormat().resolvedOptions().timeZone;
      return { id: "", location: { lat: geo.lat, lon: geo.lon, zone, name: "موقعك" } };
    }
  } catch { /* Storage is optional. */ }
  return { id: defaultCity.id, location: defaultCity };
}

const pad = (n: number) => n.toString().padStart(2, "0");

export function PrayerTimesHero() {
  const [{ id: cityId, location }, setPreference] = useState(readPreference);
  const [now, setNow] = useState(() => new Date());
  const [loading, setLoading] = useState(false);
  const [locationError, setLocationError] = useState(false);
  const requestId = useRef(0);

  useEffect(() => {
    const id = setInterval(() => setNow(new Date()), 1000);
    return () => clearInterval(id);
  }, []);

  const requestLocation = useCallback(() => {
    const id = ++requestId.current;
    setLocationError(false);
    if (!navigator.geolocation) { setLocationError(true); return; }
    setLoading(true);
    navigator.geolocation.getCurrentPosition(({ coords }) => {
      if (id !== requestId.current) return;
      const { latitude: lat, longitude: lon } = coords;
      const zone = Intl.DateTimeFormat().resolvedOptions().timeZone;
      const local = { lat, lon, zone, name: "موقعك" };
      try {
        localStorage.removeItem(CITY_STORAGE_KEY);
        localStorage.setItem(GEO_KEY, JSON.stringify({ lat, lon }));
      } catch { /* The current session still works. */ }
      setPreference({ id: "", location: local });
      setLoading(false);
    }, () => {
      if (id !== requestId.current) return;
      setLoading(false);
      setLocationError(true);
    }, { timeout: 8000 });
  }, []);

  const selectCity = (id: string) => {
    if (!id) { requestLocation(); return; }
    const preset = CITIES.find((item) => item.id === id);
    if (!preset) return;
    requestId.current += 1;
    setLoading(false);
    setLocationError(false);
    try { localStorage.setItem(CITY_STORAGE_KEY, id); } catch { /* Storage is optional. */ }
    setPreference({ id, location: preset });
  };

  const dayKey = prayerDayKey(now, location.zone);
  const data = useMemo(() => {
    try {
      const days = localPrayerDays(location, new Date());
      const times = days[1];
      return { timings: Object.fromEntries(PRAYERS.map(({ key }) => [key, prayerClock(times[key], location.zone)])),
        schedule: days.flatMap((day) => COUNTABLE.map((prayer) => ({ ...prayer, time: day[prayer.key] }))) };
    } catch { return null; }
    // dayKey تبعية حقيقية: الحساب بيتجدّد لما اليوم يتغيّر، والقاعدة مش شايفاها.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [dayKey, location]);
  const nextIndex = data?.schedule.findIndex(({ time }) => time.getTime() > now.getTime()) ?? -1;
  const next = nextIndex >= 0 ? data?.schedule[nextIndex] : null;
  const previous = nextIndex > 0 ? data?.schedule[nextIndex - 1] : null;
  const secs = next ? Math.ceil((next.time.getTime() - now.getTime()) / 1000) : 0;
  const hh = Math.floor(secs / 3600);
  const mm = Math.floor((secs % 3600) / 60);
  const ss = secs % 60;
  const progress = next && previous
    ? Math.max(0, Math.min(100, (now.getTime() - previous.time.getTime()) / (next.time.getTime() - previous.time.getTime()) * 100))
    : 0;

  return (
    <div className="relative overflow-hidden rounded-[1.75rem] bg-gradient-emerald text-panel-foreground shadow-emerald">
      {/* إطار ذهبي رفيع جوه البطاقة بدل الإطار الأخضر القديم */}
      <div
        className="pointer-events-none absolute inset-1.5 rounded-[1.45rem] border border-gold-500/20"
        aria-hidden="true"
      />
      <div className="absolute inset-0 pattern-arabesque opacity-[0.08]" aria-hidden="true" />

      <div className="relative px-5 pt-5 md:px-8 md:pt-7">
        {/* رأس البطاقة: المكان والتاريخ، والمدينة */}
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div className="flex items-center gap-2.5">
            <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-black/20 ring-1 ring-inset ring-gold-500/30">
              <IconMosque className="h-5 w-5 text-accent-on-emerald" stroke={1.6} />
            </span>
            <div>
              <h2 className="mb-0 font-display text-base font-bold leading-tight text-panel-foreground">
                مواقيت الصلاة
              </h2>
              <p className="mt-1 flex flex-wrap items-center gap-x-1.5 gap-y-0.5 text-[11px] text-panel-foreground">
                <MapPin className="h-3 w-3 shrink-0" />
                <span className="font-medium">{location.name}</span>
                <span aria-hidden="true" className="text-panel-foreground">•</span>
                <Calendar className="h-3 w-3 shrink-0" />
                <span className="whitespace-nowrap">{formatHijri(now, false, location.zone)}</span>
              </p>
            </div>
          </div>
          <div className="flex items-center gap-2">
            <label className="sr-only" htmlFor="prayer-city">
              اختيار مدينة مواقيت الصلاة
            </label>
            <select
              id="prayer-city"
              value={cityId}
              onChange={(e) => selectCity(e.target.value)}
              className="h-11 min-w-[8.5rem] rounded-xl border border-white/20 bg-black/20 px-2.5 text-[11px] font-medium text-panel-foreground transition-colors duration-fast hover:bg-black/25 focus-visible:ring-2 focus-visible:ring-gold-400"
            >
              <option value="" className="text-foreground">موقعي الحالي</option>
              {CITIES.map((c) => (
                <option key={c.id} value={c.id} className="text-foreground">
                  {c.name}
                </option>
              ))}
            </select>
            <button
              onClick={requestLocation}
              disabled={loading}
              aria-label="استخدم موقعي في مواقيت الصلاة"
              className="inline-flex h-11 w-11 items-center justify-center rounded-xl border border-white/20 bg-black/20 text-panel-foreground transition-colors duration-fast hover:bg-black/25 focus-visible:ring-2 focus-visible:ring-gold-400"
            >
              <RefreshCw className={cn("h-4 w-4", loading && "animate-spin")} />
            </button>
          </div>
        </div>

        {/* العدّاد التنازلي: قلب البطاقة */}
        {!data ? (
          <div className="py-10 text-center">
            <p className="mb-4 text-sm text-panel-foreground">تعذّر حساب المواقيت للموقع المحدد</p>
            <button
              onClick={requestLocation}
              className="inline-flex min-h-11 items-center gap-2 rounded-xl bg-black/25 px-4 text-sm font-semibold text-panel-foreground ring-1 ring-inset ring-white/25 transition-colors duration-fast hover:bg-black/30"
            >
              <RefreshCw className="h-4 w-4" /> إعادة المحاولة
            </button>
          </div>
        ) : data && next ? (
          <div className="mt-6 text-center">
            <p className="eyebrow eyebrow-on-emerald">الصلاة القادمة</p>
            <AnimatePresence mode="wait">
              <motion.p
                key={next.key}
                initial={{ opacity: 0, y: 6 }}
                animate={{ opacity: 1, y: 0 }}
                exit={{ opacity: 0, y: -6 }}
                transition={{ duration: 0.18 }}
                className="mb-0 mt-1 font-display text-3xl font-bold leading-tight md:text-4xl"
              >
                {next.ar}
              </motion.p>
            </AnimatePresence>
            <p className="mt-1 text-lg font-semibold tabular-numbers text-accent-on-emerald">
              {fmt(prayerClock(next.time, location.zone))}
            </p>

            <div className="mt-4 flex items-center justify-center gap-2 md:gap-3" dir="ltr">
              {[
                { v: hh, l: "ساعة" },
                { v: mm, l: "دقيقة" },
                { v: ss, l: "ثانية" },
              ].map((u, i) => (
                <div key={u.l} className="flex items-center gap-2 md:gap-3">
                  <div className="flex min-w-[3.5rem] flex-col items-center rounded-xl bg-black/20 px-3 py-2 ring-1 ring-inset ring-white/20 md:min-w-[4.25rem]">
                    <span className="font-display text-2xl font-bold tabular-numbers md:text-3xl">
                      {pad(u.v)}
                    </span>
                    <span className="mt-0.5 text-[10px] text-panel-foreground">{u.l}</span>
                  </div>
                  {i < 2 && <span className="text-xl font-bold text-panel-foreground">:</span>}
                </div>
              ))}
            </div>

            <div className="mx-auto mt-4 max-w-sm">
              <div className="h-1 overflow-hidden rounded-full bg-black/25">
                <motion.div
                  className="h-full rounded-full bg-gold-400"
                  initial={{ width: 0 }}
                  animate={{ width: `${progress}%` }}
                  transition={{ duration: 0.5, ease: "easeOut" }}
                />
              </div>
              <p className="mt-2 text-[10px] text-panel-foreground">
                {toArabicNumerals(Math.round(progress))}% من الوقت بين الصلاتين
              </p>
            </div>
          </div>
        ) : null}
      </div>

      {/* شريط الصلوات الست: سطح كريمي عائم على البطاقة الخضراء */}
      {data && next && (
        <div className="relative mx-2 mb-2 mt-6 rounded-[1.35rem] bg-surface p-2 shadow-e2 md:mx-3 md:mb-3">
          <div className="grid grid-cols-3 gap-1 md:grid-cols-6">
            {PRAYERS.map((p) => {
              const Icon = p.icon;
              const active = next.key === p.key;
              return (
                <div
                  key={p.key}
                  aria-current={active ? "true" : undefined}
                  className={cn(
                    "relative flex min-h-[64px] flex-col items-center justify-center rounded-xl px-1 py-2 text-center transition-colors duration-base",
                    active ? "bg-brand-50 ring-1 ring-inset ring-brand-500/25" : "hover:bg-surface-muted"
                  )}
                >
                  {active && (
                    <span
                      aria-hidden="true"
                      className="absolute inset-x-0 top-1.5 mx-auto h-0.5 w-5 rounded-full bg-gold-500"
                    />
                  )}
                  <Icon
                    className={cn("mb-1 h-4 w-4", active ? "text-primary" : "text-gold-600/80")}
                    aria-hidden="true"
                  />
                  <p
                    className={cn(
                      "mb-0 text-[11px] font-semibold leading-tight",
                      active ? "text-primary" : "text-ink-soft"
                    )}
                  >
                    {p.ar}
                  </p>
                  <p
                    className={cn(
                      "mb-0 text-[11px] leading-tight tabular-numbers",
                      active ? "font-semibold text-primary" : "text-muted-foreground"
                    )}
                  >
                    {fmt(data.timings[p.key])}
                  </p>
                </div>
              );
            })}
          </div>

          {/* أذكار وقتها: من نفس المواقيت، من غير أي محتوى جديد */}
          {(() => {
            const window = dhikrWindow(data.timings, prayerClock(now, location.zone));
            if (!window) return null;
            return (
              <div className="mt-2 flex flex-wrap items-center justify-between gap-2 rounded-xl bg-brand-50 px-3 py-2 ring-1 ring-inset ring-brand-500/15">
                <div className="min-w-0">
                  <p className="mb-0 text-xs font-bold text-primary">{window.label}</p>
                  <p className="mb-0 text-[11px] text-muted-foreground">
                    لحد {toArabicNumerals(window.endsAt)} — باقي {toArabicNumerals(window.minutesLeft)} دقيقة
                  </p>
                </div>
                <Link
                  to={window.href}
                  className="inline-flex min-h-9 items-center gap-1 rounded-lg bg-primary px-3 text-[11px] font-semibold text-panel-foreground transition-colors duration-fast hover:bg-brand-600"
                >
                  افتح الأذكار
                </Link>
              </div>
            );
          })()}
        </div>
      )}

      <p className="relative px-5 pb-4 text-[10px] leading-relaxed text-panel-foreground md:px-8">
        مواقيت تقريبية محسوبة على جهازك بطريقة أم القرى. راجع توقيت مسجدك المحلي.
        {locationError && <span role="status" className="block text-panel-foreground">تعذّر تحديد موقعك. تقدر تختار مدينتك من القائمة.</span>}
      </p>
    </div>
  );
}
