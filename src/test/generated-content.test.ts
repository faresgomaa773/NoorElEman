import { describe, expect, it } from "vitest";
import { readFileSync } from "node:fs";
import path from "node:path";

/**
 * حارس الانحراف للنص الديني في التطبيق.
 *
 * `DuasHadithData.kt` ملف مولّد من `DEFAULT_DUAS` (islamicData.ts) و
 * `DEFAULT_HADITHS` (hadithData.ts). لو حد عدّل المصدر ونسي يعيد التوليد،
 * التطبيق هيفضل يعرض النص القديم من غير ما حد ياخد باله. الاختبار ده
 * بيقارن المعرّفات بالترتيب في الاتجاهين.
 *
 * إعادة التوليد: node scripts/export-duas-hadith-kotlin.mjs
 */
const root = path.resolve(__dirname, "../..");
const kotlin = readFileSync(
  path.join(root, "android-native/app/src/main/java/site/nooreleman/app/data/DuasHadithData.kt"),
  "utf8",
);
const duasSource = readFileSync(path.join(root, "src/data/islamicData.ts"), "utf8");
const hadithSource = readFileSync(path.join(root, "src/data/hadithData.ts"), "utf8");

const idsIn = (text: string, prefix: string) =>
  [...text.matchAll(new RegExp(`id:\\s*"(${prefix}[^"]+)"`, "g"))].map((m) => m[1]);

const kotlinDuaIds = [...kotlin.matchAll(/DuaItem\(\s*id = "(dua-[^"]+)"/g)].map((m) => m[1]);
const kotlinHadithIds = [...kotlin.matchAll(/HadithItem\(\s*id = "(hadith-[^"]+)"/g)].map((m) => m[1]);

const duasBlock = duasSource.slice(
  duasSource.indexOf("export const DEFAULT_DUAS"),
  duasSource.indexOf("export const DEFAULT_DUAS") + 200_000,
);
const hadithBlock = hadithSource.slice(hadithSource.indexOf("export const DEFAULT_HADITHS"));

describe("generated app content", () => {
  it("has the same dua ids in the same order as the site source", () => {
    const sourceIds = idsIn(duasBlock, "dua-");
    expect(sourceIds.length).toBeGreaterThan(0);
    expect(kotlinDuaIds).toEqual(sourceIds);
  });

  it("has the same hadith ids in the same order as the site source", () => {
    const sourceIds = idsIn(hadithBlock, "hadith-");
    expect(sourceIds.length).toBeGreaterThan(0);
    expect(kotlinHadithIds).toEqual(sourceIds);
  });

  it("says in the file header that it is generated", () => {
    expect(kotlin).toContain("ملف مولّد");
    expect(kotlin).toContain("node scripts/export-duas-hadith-kotlin.mjs");
  });
});
