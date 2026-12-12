import { localPrayerDays, prayerClock, prayerDayKey, type PrayerKey, type PrayerLocation } from "@/lib/local-prayer-times";
import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { motion, AnimatePresence } from "framer-motion";
import { Link } from "react-router-dom";
import { dhikrWindow } from "@/lib/dhikr-window";
import { toArabicNumerals } from "@/lib/quranAndQuizUtils";
import { IconMosque } from "@tabler/icons-react";
import {
  Clock,
  MapPin,
  Sun,
  Sunrise,
  Sunset,
  Moon,
  CloudSun,
  RefreshCw,
  Calendar,
} from "lucide-react";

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
    <motion.div
      initial={{ opacity: 0, y: 20 }}
      whileInView={{ opacity: 1, y: 0 }}
      viewport={{ once: true }}
      transition={{ duration: 0.6 }}
      className="relative overflow-hidden rounded-3xl bg-gradient-emerald p-1 shadow-glow"
    >
      <div className="rounded-[calc(1.5rem-4px)] bg-card p-6 md:p-10">
        {/* Header */}
        <div className="flex items-center justify-between gap-4 flex-wrap mb-8">
          <div className="flex items-center gap-3">
            <div className="flex h-12 w-12 items-center justify-center rounded-2xl bg-gradient-emerald shadow-glow">
              <IconMosque className="h-6 w-6 text-primary-foreground" stroke={1.7} />
            </div>
            <div>
              <h2 className="font-display text-xl md:text-2xl font-bold text-foreground leading-tight mb-0">
                مواقيت الصلاة
              </h2>
              <p className="text-xs md:text-sm text-muted-foreground flex flex-wrap items-center gap-x-1.5 gap-y-1 mt-1">
                <MapPin className="h-3.5 w-3.5 shrink-0 text-primary" />
                <span className="font-medium">{location.name}</span>
                <span className="opacity-40">•</span>
                <Calendar className="h-3.5 w-3.5 shrink-0 text-primary" />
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
              className="h-11 min-w-[9rem] rounded-xl border border-border bg-muted/50 px-3 text-xs font-medium text-foreground hover:bg-muted transition-smooth"
            >
              <option value="">موقعي الحالي</option>
              {CITIES.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name}
                </option>
              ))}
            </select>
            <button
              onClick={requestLocation}
              disabled={loading}
              className="inline-flex h-11 items-center gap-1.5 rounded-xl border border-border bg-muted/50 px-3 text-xs font-medium text-foreground hover:bg-muted transition-smooth"
            >
              <RefreshCw className={`h-3.5 w-3.5 ${loading ? "animate-spin" : ""}`} />
              استخدم موقعي
            </button>
          </div>
        </div>

        <p className="mb-4 text-xs text-muted-foreground">مواقيت تقريبية محسوبة على جهازك بطريقة أم القرى. راجع توقيت مسجدك المحلي.</p>
        {locationError && <p role="status" className="mb-4 text-sm text-muted-foreground">تعذّر تحديد موقعك. تقدر تختار مدينتك من القائمة.</p>}
        {!data ? (
          <div className="text-center py-12">
            <p className="text-destructive mb-4 text-sm">تعذّر حساب المواقيت للموقع المحدد</p>
            <button
              onClick={requestLocation}
              className="inline-flex items-center gap-2 rounded-xl bg-primary px-4 py-2 text-sm font-medium text-primary-foreground"
            >
              <RefreshCw className="h-4 w-4" /> إعادة المحاولة
            </button>
          </div>
        ) : data && next ? (
          <>
            {/* Countdown hero */}
            <div className="relative rounded-3xl bg-gradient-emerald text-primary-foreground p-7 md:p-10 mb-8 shadow-medium overflow-hidden">
              <div className="absolute inset-0 pattern-arabesque opacity-10" />
              <div className="relative text-center">
                <p className="text-[11px] md:text-xs uppercase tracking-[0.2em] opacity-90 mb-2">
                  الصلاة القادمة
                </p>
                <AnimatePresence mode="wait">
                  <motion.p
                    key={next.key}
                    initial={{ opacity: 0, y: 8 }}
                    animate={{ opacity: 1, y: 0 }}
                    exit={{ opacity: 0, y: -8 }}
                    className="font-display text-4xl md:text-5xl font-bold mb-2"
                  >
                    {next.ar}
                  </motion.p>
                </AnimatePresence>
                <p className="text-accent-on-emerald font-semibold text-lg md:text-xl mb-6">
                  {fmt(prayerClock(next.time, location.zone))}
                </p>

                {/* Live countdown */}
                <div
                  className="flex items-center justify-center gap-2 md:gap-3 mb-6"
                  dir="ltr"
                >
                  {[
                    { v: hh, l: "ساعة" },
                    { v: mm, l: "دقيقة" },
                    { v: ss, l: "ثانية" },
                  ].map((u, i) => (
                    <div key={i} className="flex items-center gap-2 md:gap-3">
                      <div className="flex flex-col items-center">
                        <div className="min-w-[3.75rem] md:min-w-[5rem] rounded-2xl bg-white/15 backdrop-blur-sm border border-white/25 px-3 py-3 md:py-4 font-mono text-3xl md:text-4xl font-bold tabular-nums shadow-soft">
                          {pad(u.v)}
                        </div>
                        <span className="text-[10px] md:text-xs mt-2 opacity-85 tracking-wider">
                          {u.l}
                        </span>
                      </div>
                      {i < 2 && (
                        <span className="text-3xl md:text-4xl font-bold opacity-50 -mt-6">
                          :
                        </span>
                      )}
                    </div>
                  ))}
                </div>

                {/* Progress bar */}
                <div className="mx-auto max-w-md">
                  <div className="h-1.5 rounded-full bg-white/15 overflow-hidden">
                    <motion.div
                      className="h-full bg-accent rounded-full"
                      initial={{ width: 0 }}
                      animate={{ width: `${progress}%` }}
                      transition={{ duration: 0.5, ease: "easeOut" }}
                    />
                  </div>
                  <p className="text-[10px] md:text-xs opacity-75 mt-2">
                    {Math.round(progress)}% من الوقت بين الصلاتين
                  </p>
                </div>
              </div>
            </div>

            {/* أذكار وقتها: من نفس مواقيت الصلاة، من غير أي محتوى جديد */}
            {(() => {
              const window = dhikrWindow(data.timings, prayerClock(now, location.zone));
              if (!window) return null;
              return (
                <motion.div
                  initial={{ opacity: 0, y: 8 }}
                  animate={{ opacity: 1, y: 0 }}
                  transition={{ duration: 0.4 }}
                  className="mb-6 flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-primary/25 bg-primary/5 p-4"
                >
                  <div>
                    <p className="text-sm font-semibold text-foreground">{window.label}</p>
                    <p className="text-xs text-muted-foreground">
                      لحد {toArabicNumerals(window.endsAt)} — باقي {toArabicNumerals(window.minutesLeft)} دقيقة
                    </p>
                  </div>
                  <Link
                    to={window.href}
                    className="inline-flex min-h-11 items-center gap-1.5 rounded-xl bg-primary px-4 text-sm font-semibold text-primary-foreground transition-smooth hover:bg-primary/90"
                  >
                    افتح الأذكار
                  </Link>
                </motion.div>
              );
            })()}

            {/* All prayers grid */}
            <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-3">
              {PRAYERS.map((p, idx) => {
                const Icon = p.icon;
                const active = next.key === p.key;
                return (
                  <motion.div
                    key={p.key}
                    initial={{ opacity: 0, y: 15 }}
                    whileInView={{ opacity: 1, y: 0 }}
                    viewport={{ once: true }}
                    transition={{ duration: 0.35, delay: idx * 0.05 }}
                    className={`relative rounded-2xl p-4 transition-smooth border ${
                      active
                        ? "bg-primary/10 border-primary/40 shadow-medium"
                        : "bg-muted/40 border-transparent hover:bg-muted/70 hover:border-border"
                    }`}
                  >
                    {active && (
                      <span className="absolute top-2 left-2 inline-flex h-2 w-2">
                        <span className="absolute inline-flex h-full w-full animate-ping rounded-full bg-primary opacity-60" />
                        <span className="relative inline-flex h-2 w-2 rounded-full bg-primary" />
                      </span>
                    )}
                    <div
                      className={`flex h-10 w-10 items-center justify-center rounded-xl mb-3 ${
                        active
                          ? "bg-gradient-emerald text-primary-foreground shadow-soft"
                          : "bg-background text-primary"
                      }`}
                    >
                      <Icon className="h-5 w-5" />
                    </div>
                    <p
                      className={`font-display text-sm font-bold mb-1 ${
                        active ? "text-primary" : "text-foreground"
                      }`}
                    >
                      {p.ar}
                    </p>
                    <p
                      className={`text-sm font-mono tabular-nums ${
                        active ? "text-primary" : "text-muted-foreground"
                      }`}
                    >
                      {fmt(data.timings[p.key])}
                    </p>
                  </motion.div>
                );
              })}
            </div>


          </>
        ) : null}
      </div>
    </motion.div>
  );
}
