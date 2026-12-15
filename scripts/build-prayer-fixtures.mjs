// يولّد مرجع مطابقة المواقيت من مكتبة adhan-js (نفس اللي الموقع بيستخدمها).
//
// ده مرجع مطابقة للبورت: بيثبت إن حساب Kotlin في التطبيق بيطابق المكتبة
// على نفس الطريقة. مش تحقق خارجي — التحقق الخارجي مسجّل في
// app/src/test/resources/prayer-times-external.tsv من AlAdhan API.
//
// الطريقة: أم القرى (فجر ١٨٫٥°، عشاء ٩٠ دقيقة بعد المغرب، ١٢٠ في رمضان،
// عصر الشافعي، وقاعدة نصف الليل في خطوط العرض العالية).
import { writeFileSync } from "node:fs";
import { CalculationMethod, Coordinates, PrayerTimes } from "adhan";

const CITIES = [
  { id: "makkah", name: "مكة المكرمة", lat: 21.4225, lon: 39.8262, zone: "Asia/Riyadh" },
  { id: "madinah", name: "المدينة المنورة", lat: 24.4672, lon: 39.6111, zone: "Asia/Riyadh" },
  { id: "dammam", name: "الدمام", lat: 26.4207, lon: 50.0888, zone: "Asia/Riyadh" },
  { id: "riyadh", name: "الرياض", lat: 24.7136, lon: 46.6753, zone: "Asia/Riyadh" },
  { id: "cairo", name: "القاهرة", lat: 30.0444, lon: 31.2357, zone: "Africa/Cairo" },
  { id: "london", name: "لندن", lat: 51.5074, lon: -0.1278, zone: "Europe/London" },
  { id: "istanbul", name: "إسطنبول", lat: 41.0082, lon: 28.9784, zone: "Europe/Istanbul" },
  { id: "casablanca", name: "الدار البيضاء", lat: 33.5731, lon: -7.5898, zone: "Africa/Casablanca" },
];

const KEYS = ["fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha"];
const clock = (date, zone) =>
  new Intl.DateTimeFormat("en-GB", { timeZone: zone, hourCycle: "h23", hour: "2-digit", minute: "2-digit" }).format(date);
const hijriMonth = (date) => new Intl.DateTimeFormat("en-u-ca-islamic-umalqura", { month: "numeric" }).format(date);

const rows = [];
for (const city of CITIES) {
  const coordinates = new Coordinates(city.lat, city.lon);
  for (let t = Date.UTC(2026, 11, 1, 12); t <= Date.UTC(2027, 11, 31, 12); t += 86400000) {
    const civil = new Date(t);
    const params = CalculationMethod.UmmAlQura();
    // قاعدة أم القرى في رمضان: العشاء ١٢٠ دقيقة بعد المغرب. الحكم لليوم نفسه،
    // مش لليوم اللي بعده.
    if (hijriMonth(civil) === "9") params.ishaInterval = 120;
    const times = new PrayerTimes(coordinates, civil, params);
    const cells = [city.id, civil.toISOString().slice(0, 10)];
    for (const key of KEYS) {
      const value = times[key];
      if (!Number.isFinite(value.getTime())) throw new Error(`${city.id} ${cells[1]} ${key} غير متاح`);
      cells.push(clock(value, city.zone));
    }
    rows.push(cells.join("\t"));
  }
}

const header = [
  "# مرجع مطابقة البورت — مولّد من adhan-js CalculationMethod.UmmAlQura.",
  "# مش تحقق خارجي: التحقق الخارجي في prayer-times-external.tsv.",
  "# أعِد التوليد بـ: node scripts/build-prayer-fixtures.mjs (بـTZ=UTC)",
  "# cities: id\tname\tlat\tlon\tzone",
  ...CITIES.map((city) => [city.id, city.name, city.lat, city.lon, city.zone].join("\t")),
  "# rows: city\tdate\tfajr\tsunrise\tdhuhr\tasr\tmaghrib\tisha",
];

const target = "android-native/app/src/test/resources/prayer-times-reference.tsv";
writeFileSync(target, header.concat(rows).join("\n") + "\n");
console.log(`rows=${rows.length} cities=${CITIES.length} file=${target}`);
console.log(rows[0]);
console.log(rows.find((row) => row.startsWith("dammam\t2026-12-15")));
console.log(rows.find((row) => row.startsWith("dammam\t2027-02-07")));
console.log(rows.find((row) => row.startsWith("dammam\t2027-02-08")));
