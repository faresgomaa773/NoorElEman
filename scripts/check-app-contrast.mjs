#!/usr/bin/env node
/**
 * بوّابة تباين لتوكنز التطبيق.
 *
 * بتقرا design/tokens.json (نفس مصدر ألوان الويب والتطبيق) وبتقيس WCAG
 * لكل زوج نص/خلفية مستخدم فعليًا في التطبيق، في الوضعين. أي زوج تحت
 * الحد بيفشّل السكربت، فالـCI بيفشل.
 *
 * الحدود: 4.5:1 للنص العادي، 3:1 للنص الكبير (>= 24px أو 18.66px عريض).
 * شغّله بـ: node scripts/check-app-contrast.mjs
 */
import { readFileSync } from "node:fs";

const tokens = JSON.parse(readFileSync("design/tokens.json", "utf8"));

const hslToRgb = (hsl) => {
  const [h, s, l] = hsl.split(/\s+/).map((p) => Number(p.replace("%", "")));
  const sat = s / 100, light = l / 100;
  const c = (1 - Math.abs(2 * light - 1)) * sat;
  const x = c * (1 - Math.abs(((h / 60) % 2) - 1));
  const m = light - c / 2;
  const [r, g, b] = h < 60 ? [c, x, 0] : h < 120 ? [x, c, 0] : h < 180 ? [0, c, x] : h < 240 ? [0, x, c] : h < 300 ? [x, 0, c] : [c, 0, x];
  return [r, g, b].map((v) => Math.round((v + m) * 255));
};
const lum = ([r, g, b]) => {
  const f = (v) => { v /= 255; return v <= 0.03928 ? v / 12.92 : ((v + 0.055) / 1.055) ** 2.4; };
  return 0.2126 * f(r) + 0.7152 * f(g) + 0.0722 * f(b);
};
const ratio = (a, b) => {
  const la = lum(a), lb = lum(b);
  return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
};

const light = tokens.colors;
const dark = tokens.darkMode.colors;
const darkMap = {
  Background: "background", Surface: "surface", SurfaceMuted: "surface-muted", SurfaceSunken: "surface-sunken",
  Border: "border", Ink: "ink", InkSoft: "ink-soft", InkMuted: "muted-foreground",
  Emerald500: "primary", PrimaryForeground: "primary-foreground", Gold500: "accent",
  AccentOnEmerald: "accent-on-emerald", AccentInk: "accent-ink", Error: "destructive",
  Panel: "panel", PanelRaised: "panel-raised",
};
const lightMap = {
  Background: "background", Surface: "surface", SurfaceMuted: "surfaceMuted", SurfaceSunken: "surfaceSunken",
  Border: "border", Ink: "ink", InkSoft: "inkSoft", InkMuted: "inkMuted",
  Emerald500: "emerald500", PrimaryForeground: "primaryForeground", Gold500: "gold500",
  AccentOnEmerald: "accentOnEmerald", AccentInk: "accentInk", Error: "error",
};
const lightColor = (name) => {
  if (name === "OnPanel") return hslToRgb(light.primaryForeground.hsl);
  if (name === "HeroStart") return hslToRgb(light.emerald800.hsl);
  if (name === "HeroEnd") return hslToRgb(light.emerald500.hsl);
  return hslToRgb(light[lightMap[name]].hsl);
};
const darkColor = (name) => {
  if (name === "OnPanel") return hslToRgb(dark.ink.hsl);
  if (name === "HeroStart") return hslToRgb(dark["panel-raised"].hsl);
  if (name === "HeroEnd") return hslToRgb(dark.panel.hsl);
  return hslToRgb(dark[darkMap[name]].hsl);
};

// الأزواج المستخدمة فعليًا في الشاشات (نفس اللي اتقاس بالإيد في #138).
const pairs = [
  ["Ink", "Background", 4.5, "نص أساسي على الخلفية"],
  ["Ink", "Surface", 4.5, "نص أساسي على البطاقة"],
  ["InkSoft", "Surface", 4.5, "نص ثانوي على البطاقة"],
  ["InkMuted", "Surface", 4.5, "نص خفيف على البطاقة"],
  ["InkMuted", "Background", 4.5, "نص خفيف على الخلفية"],
  ["Emerald500", "Surface", 4.5, "أخضر على البطاقة (روابط/أرقام)"],
  ["OnPanel", "HeroStart", 4.5, "نص كارت الصلاة (أول التدرّج)"],
  ["OnPanel", "HeroEnd", 4.5, "نص كارت الصلاة (آخر التدرّج)"],
  ["AccentOnEmerald", "HeroStart", 4.5, "ذهبي كارت الصلاة (أول التدرّج)"],
  ["AccentOnEmerald", "HeroEnd", 4.5, "ذهبي كارت الصلاة (آخر التدرّج)"],
];

let failed = 0;
for (const [theme, pick] of [["فاتح", lightColor], ["داكن", darkColor]]) {
  for (const [fg, bg, min, label] of pairs) {
    let r;
    try {
      r = ratio(pick(fg), pick(bg));
    } catch {
      console.error(`${theme} | ${label}: توكن ناقص (${fg} أو ${bg})`);
      failed += 1;
      continue;
    }
    const ok = r >= min;
    if (!ok) failed += 1;
    console.log(`${ok ? "✅" : "❌"} ${theme} | ${label}: ${fg} على ${bg} = ${r.toFixed(2)}:1 (الحد ${min})`);
  }
}

if (failed > 0) {
  console.error(`\n${failed} زوج تحت حد WCAG. عدّل design/tokens.json.`);
  process.exit(1);
}
console.log("\nكل أزواج التطبيق فوق حد WCAG.");
