import { localPrayerDays, prayerClock, prayerDayKey, type PrayerKey, type PrayerLocation } from "@/lib/local-prayer-times";
import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { CITIES } from "@/lib/prayer-cities";
import { Link } from "react-router-dom";
import { dhikrWindow } from "@/lib/dhikr-window";
import { toArabicNumerals } from "@/lib/quranAndQuizUtils";

import {
  MapPin,
  Sun,
  Sunrise,
  Sunset,
  Moon,
  CloudSun,
  RefreshCw,
  Compass,
  ChevronDown,
  Clock3,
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
  const [expanded, setExpanded] = useState(false);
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

  const reminder = data && dhikrWindow(data.timings, prayerClock(now, location.zone));

  return (
    <div className="prayer-panel rounded-3xl text-panel-foreground shadow-e1">
      <div className="flex flex-wrap items-center justify-between gap-x-4 gap-y-1">
        <h2 className="inline-flex items-center gap-2 text-base font-bold">
          <Clock3 className="size-5 text-accent-on-emerald" aria-hidden /> مواقيت الصلاة
        </h2>
        <span className="text-label text-accent-on-emerald">{formatHijri(now, false, location.zone)}</span>
      </div>
      <div className="mt-2 flex flex-wrap items-center gap-2">
        <label className="inline-flex min-h-11 max-w-full items-center gap-1 rounded-xl border border-white/20 bg-black/10 px-2">
          <MapPin className="size-4 shrink-0" aria-hidden />
          <select id="prayer-city" aria-label="اختيار مدينة مواقيت الصلاة" value={cityId}
            onChange={e => selectCity(e.target.value)} className="min-h-11 min-w-0 bg-transparent px-1 text-label font-semibold">
            <option value="">موقعي الحالي</option>
            {CITIES.map(c => <option key={c.id} value={c.id}>{c.name}</option>)}
          </select>
        </label>
        <button onClick={requestLocation} disabled={loading} aria-label="استخدم موقعي في مواقيت الصلاة"
          className="grid size-11 place-items-center rounded-xl border border-white/20 hover:bg-white/10">
          <RefreshCw aria-hidden className={cn("size-4", loading && "animate-spin")} />
        </button>
      </div>
      {locationError && <p role="status" className="my-2 text-label">تعذّر تحديد موقعك. اختر مدينتك من القائمة.</p>}
      {data && next ? (
        <div className="my-4">
          <div className="text-label font-semibold text-accent-on-emerald">الصلاة القادمة</div>
          <div className="mt-1 flex flex-wrap items-baseline gap-x-4 gap-y-1">
            <strong className="text-3xl font-extrabold md:text-4xl">{next.ar}</strong>
            <span className="text-2xl font-bold tabular-nums">{fmt(prayerClock(next.time, location.zone))}</span>
          </div>
          <div className="mt-2 flex flex-wrap items-center gap-x-2 text-sm">
            <span>الوقت المتبقي</span>
            <bdi dir="ltr" role="timer" aria-label="الساعات والدقائق والثواني المتبقية"
              className="text-lg font-semibold tabular-nums text-accent-on-emerald">{[hh, mm, ss].map(pad).join(":")}</bdi>
          </div>
          <div aria-hidden className="mt-2 h-1 overflow-hidden rounded-full bg-white/20">
            <div className="h-full rounded-full bg-accent-on-emerald" style={{ width: progress + "%" }} />
          </div>
        </div>
      ) : <p role="status" className="my-4">تعذّر حساب المواقيت. اختر مدينة أخرى.</p>}

      <div className="flex flex-wrap items-center gap-x-5 gap-y-1 text-label font-bold">
        {data && next && <button type="button" onClick={() => setExpanded(v => !v)}
          aria-expanded={expanded} aria-controls="daily-prayers" className="inline-flex min-h-11 items-center gap-1">
          جميع المواقيت <ChevronDown aria-hidden className={cn("size-4", expanded && "rotate-180")} />
        </button>}
        <Link to="/qibla" className="inline-flex min-h-11 items-center gap-1 !text-accent-on-emerald">
          <Compass aria-hidden className="size-4" />اتجاه القبلة
        </Link>
      </div>
      {data && next && (
        <div id="daily-prayers" hidden={!expanded} className="mb-2 rounded-xl bg-surface p-2">
          <div className="prayer-grid">
          {PRAYERS.map((p) => {
              const Icon = p.icon;
              const active = next.key === p.key;
              return (
                <div
                  key={p.key}
                  aria-current={active ? "true" : undefined}
                  className={cn(
                    "relative flex min-h-[64px] flex-col items-center justify-center rounded-xl px-1 py-2 text-center transition-base",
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
                      "mb-0 text-caption font-semibold leading-tight",
                      active ? "text-primary" : "text-ink-soft"
                    )}
                  >
                    {p.ar}
                  </p>
                  <p
                    className={cn(
                      "mb-0 text-caption leading-tight tabular-numbers",
                      active ? "font-semibold text-primary" : "text-muted-foreground"
                    )}
                  >
                    {fmt(data.timings[p.key])}
                  </p>
                </div>
              );
            })}
          </div>

        </div>
      )}
      {reminder && (
        <Link to={reminder.href} className="mt-1 flex min-h-11 flex-wrap items-center justify-between gap-1 rounded-xl bg-surface px-3 py-2 text-label font-bold !text-ink">
          {reminder.label} <span>باقي {toArabicNumerals(reminder.minutesLeft)} دقيقة ←</span>
        </Link>
      )}
      <p className="mb-0 mt-1 text-caption text-panel-foreground">مواقيت تقريبية بطريقة أم القرى. راجع توقيت مسجدك المحلي.</p>
    </div>
  );
}
