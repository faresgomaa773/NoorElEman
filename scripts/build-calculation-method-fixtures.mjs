// يولّد مرجع مطابقة لكل طرق الحساب من adhan-js (نفس المكتبة اللي الموقع بيستخدمها).
//
// الهدف: لما المستخدم يختار طريقة غير أم القرى من الإعدادات، الرقم في التطبيق
// يطابق رقم المكتبة بالثانية — نفس منطق prayer-times-reference.tsv.
//
// التواريخ بعيدة عن رمضان عن قصد: التطبيق بيزوّد عشاء أم القرى لـ١٢٠ دقيقة في
// رمضان بقاعدة خاصة بيه، والمكتبة مش عارفة القاعدة دي، فمقارنتها في رمضان
// هتفشل لسبب مش خطأ.
//
// أعِد التوليد بـ: node scripts/build-calculation-method-fixtures.mjs
import { writeFileSync } from "node:fs";
import { CalculationMethod, Coordinates, PrayerTimes } from "adhan";

const METHODS = [
  { id: "umm_al_qura", factory: "UmmAlQura" },
  { id: "mwl", factory: "MuslimWorldLeague" },
  { id: "egyptian", factory: "Egyptian" },
  { id: "karachi", factory: "Karachi" },
  { id: "isna", factory: "NorthAmerica" },
];

const CITIES = [
  { id: "makkah", lat: 21.4225, lon: 39.8262 },
  { id: "cairo", lat: 30.0444, lon: 31.2357 },
  { id: "london", lat: 51.5074, lon: -0.1278 },
];

const KEYS = ["fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha"];
const DAYS = 30;
const START = Date.UTC(2026, 11, 1, 12);

const rows = [];
for (const method of METHODS) {
  const params = CalculationMethod[method.factory]();
  for (const city of CITIES) {
    const coordinates = new Coordinates(city.lat, city.lon);
    for (let day = 0; day < DAYS; day += 1) {
      const civil = new Date(START + day * 86400000);
      const times = new PrayerTimes(coordinates, civil, params);
      const cells = [method.id, city.id, civil.toISOString().slice(0, 10)];
      for (const key of KEYS) {
        const value = times[key];
        if (!Number.isFinite(value.getTime())) throw new Error(`${method.id} ${city.id} ${cells[2]} ${key} غير متاح`);
        cells.push(String(Math.floor(value.getTime() / 1000)));
      }
      rows.push(cells.join("\t"));
    }
  }
}

const header = [
  "# مرجع مطابقة طرق الحساب — مولّد من adhan-js (نفس المكتبة اللي الموقع بيستخدمها).",
  "# كل خانة وقت = لحظة UTC بالثواني (epoch seconds)، والمكتبة مقرّبة لأقرب دقيقة.",
  "# التواريخ بعيدة عن رمضان: قاعدة الـ١٢٠ دقيقة في رمضان خاصة بالتطبيق مش بالمكتبة.",
  "# أعِد التوليد بـ: node scripts/build-calculation-method-fixtures.mjs",
  "# rows: method\tcity\tdate\tfajr\tsunrise\tdhuhr\tasr\tmaghrib\tisha",
];

const target = "android-native/app/src/test/resources/calculation-methods.tsv";
writeFileSync(target, header.concat(rows).join("\n") + "\n");
console.log(`rows=${rows.length} methods=${METHODS.length} cities=${CITIES.length} days=${DAYS} file=${target}`);
