// يولّد مرجع مطابقة المواقيت من مكتبة adhan-js (نفس اللي الموقع بيستخدمها).
//
// ده مرجع مطابقة للبورت: بيثبت إن حساب Kotlin في التطبيق بيطابق المكتبة
// على نفس الطريقة. مش تحقق خارجي — التحقق الخارجي مسجّل في
// app/src/test/resources/prayer-times-external.tsv من AlAdhan API.
//
// الطريقة: أم القرى (فجر ١٨٫٥°، عشاء ٩٠ دقيقة بعد المغرب، ١٢٠ في رمضان،
// عصر الشافعي، وقاعدة نصف الليل في خطوط العرض العالية).
//
// المواقيت بتتخزن **لحظات UTC** (ثواني من ١٩٧٠) مش ساعة محلية: المكتبة بتقرّب
// لأقرب دقيقة قبل ما ترجع، فالرقم اللي هنا مطابق بالثانية لمخرجها. كده الاختبار
// مش بيتوقف على نسخة tzdata بتاعة الـJDK، واللي بتتغيّر (المغرب مثلًا: الدار
// البيضاء بقت UTC+0 من ٢٠٢٦-٠٩-٢٠ في tzdata 2026e) من غير ما حد يلمس الكود.
// العرض بالساعة المحلية بيتحسب في التطبيق من نفس اللحظة + منطقة المدينة.
import { writeFileSync } from "node:fs";
import { CalculationMethod, Coordinates, PrayerTimes } from "adhan";

// نفس قائمة PrayerCities.all في التطبيق. اختبار في الـKotlin بيتأكد إن
// القائمتين متطابقتين، فأي مدينة تتضاف هنا لازم تتضاف هناك والعكس.
const CITIES = [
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

const KEYS = ["fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha"];
const DAYS = 365;
const START = Date.UTC(2026, 11, 1, 12);
const hijriMonth = (date) => new Intl.DateTimeFormat("en-u-ca-islamic-umalqura", { month: "numeric" }).format(date);

const rows = [];
for (const city of CITIES) {
  const coordinates = new Coordinates(city.lat, city.lon);
  for (let day = 0; day < DAYS; day += 1) {
    const civil = new Date(START + day * 86400000);
    const params = CalculationMethod.UmmAlQura();
    // قاعدة أم القرى في رمضان: العشاء ١٢٠ دقيقة بعد المغرب. الحكم لليوم نفسه،
    // مش لليوم اللي بعده.
    if (hijriMonth(civil) === "9") params.ishaInterval = 120;
    const times = new PrayerTimes(coordinates, civil, params);
    const cells = [city.id, civil.toISOString().slice(0, 10)];
    for (const key of KEYS) {
      const value = times[key];
      if (!Number.isFinite(value.getTime())) throw new Error(`${city.id} ${cells[1]} ${key} غير متاح`);
      cells.push(String(Math.floor(value.getTime() / 1000)));
    }
    rows.push(cells.join("\t"));
  }
}

const header = [
  "# مرجع مطابقة البورت — مولّد من adhan-js CalculationMethod.UmmAlQura.",
  "# مش تحقق خارجي: التحقق الخارجي في prayer-times-external.tsv.",
  "# أعِد التوليد بـ: node scripts/build-prayer-fixtures.mjs (بـTZ=UTC)",
  "# كل خانة وقت = لحظة UTC بالثواني (epoch seconds)، والمكتبة نفسها مقرّبة لأقرب دقيقة.",
  "# عشان كده الاختبار مش بيعتمد على نسخة tzdata: تغيير منطقة زي المغرب مش بيحرّكه.",
  "# cities: id\tname\tlat\tlon\tzone",
  ...CITIES.map((city) => [city.id, city.name, city.lat, city.lon, city.zone].join("\t")),
  "# rows: city\tdate\tfajr\tsunrise\tdhuhr\tasr\tmaghrib\tisha",
];

const target = "android-native/app/src/test/resources/prayer-times-reference.tsv";
writeFileSync(target, header.concat(rows).join("\n") + "\n");
console.log(`rows=${rows.length} cities=${CITIES.length} days=${DAYS} file=${target}`);
console.log(rows[0]);
console.log(rows.find((row) => row.startsWith("dammam\t2026-12-15")));
console.log(rows.find((row) => row.startsWith("dammam\t2027-02-07")));
console.log(rows.find((row) => row.startsWith("dammam\t2027-02-08")));

// ---------------------------------------------------------------------------
// مرجع الطرق التانية: نفس المكتبة، نفس المدن، ٣٠ يوم — لكل طريقة من الخمسة.
//
// ده اللي بيثبت إن إعدادات كل طريقة في `CalculationMethods` (Kotlin) مطابقة
// لتعريف المكتبة، مش مكتوبة بالحدس. الاختبار `PrayerMethodsTest` بيقارن لحظة
// بلحظة (UTC epoch seconds).
// ---------------------------------------------------------------------------
const METHOD_KEYS = [
  { id: "umm_al_qura", adhan: "UmmAlQura" },
  { id: "mwl", adhan: "MuslimWorldLeague" },
  { id: "egyptian", adhan: "Egyptian" },
  { id: "karachi", adhan: "Karachi" },
  { id: "isna", adhan: "NorthAmerica" },
];
const METHOD_DAYS = 30;
const methodRows = [];
for (const method of METHOD_KEYS) {
  for (const city of CITIES) {
    const coordinates = new Coordinates(city.lat, city.lon);
    for (let day = 0; day < METHOD_DAYS; day += 1) {
      const civil = new Date(START + day * 86400000);
      const params = CalculationMethod[method.adhan]();
      if (method.id === "umm_al_qura" && hijriMonth(civil) === "9") params.ishaInterval = 120;
      const times = new PrayerTimes(coordinates, civil, params);
      const cells = [method.id, city.id, civil.toISOString().slice(0, 10)];
      for (const key of KEYS) {
        const value = times[key];
        if (!Number.isFinite(value.getTime())) throw new Error(`${method.id} ${city.id} ${cells[2]} ${key} غير متاح`);
        cells.push(String(Math.floor(value.getTime() / 1000)));
      }
      methodRows.push(cells.join("\t"));
    }
  }
}
const methodHeader = [
  "# مرجع الطرق — مولّد من adhan-js، طريقة لكل صف.",
  "# أعِد التوليد بـ: node scripts/build-prayer-fixtures.mjs",
  "# كل خانة وقت = لحظة UTC بالثواني (epoch seconds).",
  "# methods: id\tadhan-js",
  ...METHOD_KEYS.map((m) => "# " + [m.id, m.adhan].join("\t")),
  "# rows: method\tcity\tdate\tfajr\tsunrise\tdhuhr\tasr\tmaghrib\tisha",
];
const methodTarget = "android-native/app/src/test/resources/prayer-times-methods.tsv";
writeFileSync(methodTarget, methodHeader.concat(methodRows).join("\n") + "\n");
console.log(`methods rows=${methodRows.length} methods=${METHOD_KEYS.length} file=${methodTarget}`);
