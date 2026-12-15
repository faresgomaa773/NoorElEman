import { describe, it, expect } from "vitest";
import { readFileSync } from "node:fs";

// design/tokens.json هو المصدر الوحيد للتوكنز.
// الاختبار ده بيحرس حاجتين: إن توكنز كومبوز المولّدة في التطبيق جاية من
// نفس المصدر، وإن أي لون الويب معرّفه لسه بنفس القيمة.

type ColorToken = { hsl: string; cssVar?: string; role?: string };

const tokens = JSON.parse(readFileSync("design/tokens.json", "utf8")) as {
  colors: Record<string, ColorToken>;
  type: Record<string, { sizeSp: number; lineHeightSp: number }>;
  spacing: Record<string, number>;
  touchTargetDp: number;
  touchTargetDpAndroid: number;
};

const css = readFileSync("src/index.css", "utf8");
const kotlinDimens = readFileSync(
  "android-native/app/src/main/java/site/nooreleman/app/ui/theme/Dimens.kt",
  "utf8",
);
const kotlinColors = readFileSync(
  "android-native/app/src/main/java/site/nooreleman/app/ui/theme/Color.kt",
  "utf8",
);

const hslToHex = (hsl: string): string => {
  const [h, s, l] = hsl.split(/\s+/).map((part) => Number(part.replace("%", "")));
  const sat = s / 100;
  const light = l / 100;
  const c = (1 - Math.abs(2 * light - 1)) * sat;
  const x = c * (1 - Math.abs(((h / 60) % 2) - 1));
  const m = light - c / 2;
  const [r, g, b] =
    h < 60 ? [c, x, 0] : h < 120 ? [x, c, 0] : h < 180 ? [0, c, x] : h < 240 ? [0, x, c] : h < 300 ? [x, 0, c] : [c, 0, x];
  return (
    "#" +
    [r, g, b]
      .map((value) => Math.round((value + m) * 255).toString(16).padStart(2, "0"))
      .join("")
      .toUpperCase()
  );
};

describe("design tokens", () => {
  it("keeps the Compose theme generated from design/tokens.json", () => {
    for (const [name, token] of Object.entries(tokens.colors)) {
      const kotlinName = name.charAt(0).toUpperCase() + name.slice(1);
      const expected = `val ${kotlinName} = Color(0xFF${hslToHex(token.hsl).slice(1)})`;
      expect(kotlinColors, name).toContain(expected);
    }
  });

  // من بعد دمج #55 قيم الـCSS هي نفسها قيم design/tokens.json،
  // فالمقارنة بقت صارمة قيمة بقيمة.
  it("keeps every mapped colour in src/index.css identical to design/tokens.json", () => {
    for (const [name, token] of Object.entries(tokens.colors)) {
      if (!token.cssVar) continue;
      expect(css, `${name} -> ${token.cssVar}`).toContain(`${token.cssVar}: ${token.hsl};`);
    }
  });

  it("documents a type scale with roomier Arabic line heights", () => {
    const body = tokens.type.body;
    const quran = tokens.type.quran;
    expect(quran.sizeSp).toBeGreaterThan(body.sizeSp);
    expect(quran.lineHeightSp / quran.sizeSp).toBeGreaterThan(2);
    expect(body.lineHeightSp / body.sizeSp).toBeGreaterThan(1.7);
  });

  it("keeps a growing spacing scale and a 44dp touch target", () => {
    const steps = ["xs", "sm", "md", "lg", "xl", "xxl"].map((key) => tokens.spacing[key]);
    expect(steps).toEqual([...steps].sort((a, b) => a - b));
    expect(new Set(steps).size).toBe(steps.length);
    expect(tokens.touchTargetDp).toBeGreaterThanOrEqual(44);

    // الانحراف بين المنصتين مقصود: 44px للويب و48dp لأندرويد.
    // الاختبار ده بيمنع إن توليد جديد يرجع التطبيق لـ44dp من غير ما حد ياخد باله.
    expect(tokens.touchTargetDpAndroid).toBeGreaterThanOrEqual(48);
    expect(kotlinDimens).toContain(`val MinTouchTarget = ${tokens.touchTargetDpAndroid}.dp`);
  });
});
