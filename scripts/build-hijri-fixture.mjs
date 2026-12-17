// يولّد مرجع التقويم الهجري من Intl بتاعة Node (islamic-umalqura) — نفس
// تقويم أم القرى اللي التطبيق بيستخدمه من java.time.HijrahDate.
//
// الهدف: نثبت بالأرقام إن السطر الهجري في الشاشة مطابق لأم القرى، ونقيس
// أقصى فرق على سنة كاملة (بما فيها حدود الشهور والسنين الكبيسة).
//
// التشغيل: node scripts/build-hijri-fixture.mjs
import { writeFileSync } from "node:fs";

const fmt = new Intl.DateTimeFormat("en-u-ca-islamic-umalqura", {
  year: "numeric",
  month: "numeric",
  day: "numeric",
  timeZone: "UTC",
});
const rows = [];
let t = Date.UTC(2026, 0, 1);
const end = Date.UTC(2027, 11, 31);
while (t <= end) {
  const date = new Date(t);
  const parts = fmt.formatToParts(date);
  const get = (k) => parts.find((p) => p.type === k).value;
  rows.push(
    [date.toISOString().slice(0, 10), get("year").replace(/[^0-9]/g, ""), get("month"), get("day")].join("\t"),
  );
  t += 86400000;
}
const header = [
  "# مرجع التقويم الهجري — مولّد من Intl (islamic-umalqura) بتاعة Node.",
  "# أعِد التوليد بـ: node scripts/build-hijri-fixture.mjs",
  "# rows: date\tyear\tmonth\tday",
];
const target = "android-native/app/src/test/resources/hijri-umalqura.tsv";
writeFileSync(target, header.concat(rows).join("\n") + "\n");
console.log(`rows=${rows.length} file=${target}`);
