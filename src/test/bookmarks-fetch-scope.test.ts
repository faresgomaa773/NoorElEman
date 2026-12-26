import { readFileSync } from "node:fs";
import path from "node:path";
import { describe, expect, it } from "vitest";

/**
 * المفضلة بتجيب الصفوف المفضّلة بس، والأعمدة اللي بتعرضها بس.
 *
 * قبل كده كانت `select("*")` على `azkar` و`duas` كاملين عشان تعرض ٢–٣
 * عناصر — وده بيكبر مع القاعدة وبيتبعت للموبايل كله على النت الضعيف.
 */
const source = readFileSync(path.resolve(__dirname, "../hooks/useBookmarkContents.ts"), "utf8");
// بنشيل التعليقات عشان الكلام عنها في تعليق مش كود
const code = source
  .split("\n")
  .filter((line) => !line.trim().startsWith("//") && !line.trim().startsWith("*"))
  .join("\n");

describe("نطاق تحميل المفضلة", () => {
  it("مفيش select(\"*\") في تحميل المفضلة", () => {
    expect(code).not.toContain('select("*")');
  });

  it("بيسأل على الأعمدة المستخدمة بس", () => {
    expect(source).toContain('.select("id, category, text, repeat_count, virtue, source")');
    expect(source).toContain('.select("id, title, category, text, source")');
  });

  it("بيفلتر على الـid المفضل بس مش الجدول كله", () => {
    expect(source).toContain('.in("id", azkarRefIds)');
    expect(source).toContain('.in("id", duaRefIds)');
    expect(source).toContain("azkarRefIds.length > 0");
    expect(source).toContain("duaRefIds.length > 0");
  });

  it("الطلب بيتبني من الـids نفسها، فالكاش بيتغيّر لما المفضلة تتغيّر", () => {
    expect(source).toContain('queryKey: ["bookmarks", "azkar", azkarRefIds]');
    expect(source).toContain('queryKey: ["bookmarks", "duas", duaRefIds]');
  });
});
