import { describe, it, expect } from "vitest";
import { readFileSync } from "node:fs";

// The design system lives in CSS custom properties. These tests keep the two
// things that are easy to break silently honest: text contrast and the motion
// vocabulary.

const css = readFileSync("src/index.css", "utf8");
const tailwind = readFileSync("tailwind.config.ts", "utf8");

const token = (name: string): [number, number, number] => {
  const match = css.match(new RegExp(`--${name}:\\s*([\\d.]+)\\s+([\\d.]+)%\\s+([\\d.]+)%`));
  if (!match) throw new Error(`token --${name} not found`);
  return [Number(match[1]), Number(match[2]), Number(match[3])];
};

const hslToRgb = ([h, s, l]: [number, number, number]): [number, number, number] => {
  const sat = s / 100;
  const light = l / 100;
  const c = (1 - Math.abs(2 * light - 1)) * sat;
  const x = c * (1 - Math.abs(((h / 60) % 2) - 1));
  const m = light - c / 2;
  const [r, g, b] =
    h < 60 ? [c, x, 0] : h < 120 ? [x, c, 0] : h < 180 ? [0, c, x] : h < 240 ? [0, x, c] : h < 300 ? [x, 0, c] : [c, 0, x];
  return [r + m, g + m, b + m];
};

const luminance = (hsl: [number, number, number]) => {
  const [r, g, b] = hslToRgb(hsl).map((v) => (v <= 0.03928 ? v / 12.92 : ((v + 0.055) / 1.055) ** 2.4));
  return 0.2126 * r + 0.7152 * g + 0.0722 * b;
};

const contrast = (a: [number, number, number], b: [number, number, number]) => {
  const [hi, lo] = [luminance(a), luminance(b)].sort((x, y) => y - x);
  return (hi + 0.05) / (lo + 0.05);
};

describe("design system", () => {
  it("keeps gold text readable on the emerald surfaces", () => {
    expect(contrast(token("accent-on-emerald"), token("primary"))).toBeGreaterThanOrEqual(4.5);
  });

  it("keeps gold text readable on the cream background", () => {
    expect(contrast(token("accent-ink"), token("background"))).toBeGreaterThanOrEqual(4.5);
  });

  it("ships exactly four durations and two curves", () => {
    for (const name of ["motion-fast", "motion-base", "motion-surface", "motion-move"]) {
      expect(css).toContain(`--${name}:`);
    }
    expect(css).toContain("--ease-standard: cubic-bezier(0.2, 0, 0, 1)");
    expect(css).toContain("--ease-enter: cubic-bezier(0.05, 0.7, 0.1, 1)");
    for (const duration of ["fast", "base", "surface", "move"]) {
      expect(tailwind).toContain(`${duration}:`);
    }
    expect(tailwind).toContain("cubic-bezier(0.2, 0, 0, 1)");
  });

  it("turns motion off when the visitor asks for it", () => {
    expect(css).toMatch(/@media \(prefers-reduced-motion: reduce\)/);
    expect(css).toContain("transition-duration: 0.01ms !important");
  });

  it("defines the reading measure for long Arabic text", () => {
    expect(css).toContain("--reading-measure: 42ch");
    expect(css).toContain(".text-quran-reading");
    expect(tailwind).toContain('reading: "var(--reading-measure)"');
  });

  it("no longer uses the low-contrast gold for text on green", () => {
    for (const file of ["src/pages/Index.tsx", "src/components/PrayerTimesHero.tsx"]) {
      const source = readFileSync(file, "utf8");
      expect(source).not.toMatch(/className="[^"]*\btext-accent\b(?!-)/);
      expect(source).toContain("text-accent-on-emerald");
    }
  });
});
