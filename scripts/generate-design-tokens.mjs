#!/usr/bin/env node
/**
 * بيولّد توكنز التطبيق (كومبوز) من design/tokens.json.
 * المصدر الوحيد هو الـJSON. شغّله بـ --check في الـCI عشان أي فرق يبان.
 */
import { readFileSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const root = join(dirname(fileURLToPath(import.meta.url)), "..");
const tokens = JSON.parse(readFileSync(join(root, "design/tokens.json"), "utf8"));
const themeDir = join(root, "android-native/app/src/main/java/site/nooreleman/app/ui/theme");

const pascal = (key) => key.charAt(0).toUpperCase() + key.slice(1);
const hslToHex = (hsl) => {
  const [h, s, l] = hsl.split(/\s+/).map((part) => Number(part.replace("%", "")));
  const sat = s / 100;
  const light = l / 100;
  const c = (1 - Math.abs(2 * light - 1)) * sat;
  const x = c * (1 - Math.abs(((h / 60) % 2) - 1));
  const m = light - c / 2;
  const [r, g, b] =
    h < 60 ? [c, x, 0] : h < 120 ? [x, c, 0] : h < 180 ? [0, c, x] : h < 240 ? [0, x, c] : h < 300 ? [x, 0, c] : [c, 0, x];
  return "#" + [r, g, b].map((value) => Math.round((value + m) * 255).toString(16).padStart(2, "0")).join("").toUpperCase();
};

const argb = (hsl) => "0xFF" + hslToHex(hsl).replace("#", "");
// بعض الألوان (بالِت المصحف) بتتكتب hex حرفي: التحويل من hex لـHSL وback
// بيرجع تقريب، ومش مسموح نغيّر لون بكسلات موجودة.
const colorValue = (value) => {
  if (typeof value === "string") return argb(value);
  if (value && value.hex) return "0xFF" + value.hex.replace("#", "").toUpperCase();
  return argb(value.hsl);
};

const colorLines = Object.entries(tokens.colors)
  .map(([key, value]) => {
    const note = value.role ? ` // ${value.role}` : "";
    return `    override val ${pascal(key)} = Color(${argb(value.hsl)})${note}`;
  })
  .join("\n");

// ---------------------------------------------------------------------------
// الظلال: المصدر هو نفس CSS الموقع (src/index.css). بنقرا قيم --shadow-*
// ونحوّلها لارتفاع (elevation) بكومبوز بمعادلة واحدة مكتوبة هنا:
//   elevation = ceil( أقصى قيمة لـ (إزاحة Y + نصف التمويه + الانتشار) على طبقات الظل )
// مفيش رقم مكتوب بإيد: أي تغيير في CSS بيتغيّر معاه التطبيق.
const cssPath = join(root, "src/index.css");
const css = readFileSync(cssPath, "utf8");
const shadowRe = /--shadow-([a-z0-9-]+):\s*([^;]+);/g;
const parseLayer = (layer) => {
  // الأصفار في CSS بتتكتب من غير وحدة: `0 1px 2px`، فالوحدة اختيارية.
  const m = layer
    .trim()
    .match(/^(-?\d+(?:\.\d+)?)(?:px)?\s+(-?\d+(?:\.\d+)?)(?:px)?\s+(-?\d+(?:\.\d+)?)(?:px)?(?:\s+(-?\d+(?:\.\d+)?)(?:px)?)?/);
  if (!m) return null;
  return { y: Number(m[2]), blur: Number(m[3]), spread: m[4] === undefined ? 0 : Number(m[4]) };
};
const cssShadows = {};
for (const match of css.matchAll(shadowRe)) {
  const [, name, value] = match;
  if (value.includes("var(")) continue; // alias، مش قيمة
  const layers = value.split(/,(?![^(]*\))/).map(parseLayer).filter(Boolean);
  if (layers.length === 0) continue;
  const reach = Math.max(...layers.map((l) => l.y + l.blur / 2 + l.spread));
  cssShadows[name] = Math.max(1, Math.ceil(reach));
}

/** أسماء الظلال اللي التطبيق بيستخدمها، مربوطة بأسماء CSS. */
const shadowMap = [
  ["soft", "1"],
  ["medium", "2"],
  ["strong", "3"],
  ["glow", "emerald"],
  ["gold", "gold"],
];
const missingShadows = shadowMap.filter(([, cssName]) => cssShadows[cssName] === undefined);
if (missingShadows.length > 0) {
  console.error(`مفيش ظل في src/index.css بالأسماء: ${missingShadows.map(([, n]) => "--shadow-" + n).join(", ")}`);
  process.exit(1);
}
const elevationLines = shadowMap
  .map(([name, cssName]) => `    val ${name} = ${cssShadows[cssName]}.dp // --shadow-${cssName}`)
  .join("\n");

// ---------------------------------------------------------------------------
// الوضع الداكن: من tokens.json.darkMode.colors، بأسماء التطبيق.
// كل اسم هنا له مقابل في ملف التوكنز؛ اللي مالوش مقابل ما بيتولّدش،
// واستخدامه في الشاشات لازم يتحوّل لدور Material بدل لون مكتوب.
const darkMap = [
  // أسماء الوضع الفاتح زي ما هي، والقيمة من أقرب توكن في darkMode.colors
  // بنفس الدور (مش لون مخترع): الخلفية/السطح/النص/الحد بنفس الاسم،
  // ودرجات الأخضر والذهبي بتروح لأدوارها الداكنة.
  ["Background", "background"],
  ["Surface", "surface"],
  ["SurfaceMuted", "surface-muted"],
  ["SurfaceSunken", "surface-sunken"],
  ["Border", "border"],
  ["Ink", "ink"],
  ["InkSoft", "ink-soft"],
  ["InkMuted", "muted-foreground"],
  ["Emerald50", "muted"],
  ["Emerald100", "surface-sunken"],
  ["Emerald300", "border-strong"],
  ["Emerald400", "primary-glow"],
  ["Emerald500", "primary"],
  ["Emerald600", "primary"],
  ["Emerald700", "ink"],
  ["Emerald800", "background"],
  ["Gold50", "muted"],
  ["Gold100", "muted"],
  ["Gold200", "accent-soft"],
  ["Gold300", "accent-soft"],
  ["Gold400", "accent"],
  ["Gold500", "accent"],
  ["Gold700", "accent-ink"],
  ["AccentOnEmerald", "accent-on-emerald"],
  ["AccentInk", "accent-ink"],
  ["PrimaryForeground", "primary-foreground"],
  ["Error", "destructive"],
];
const darkColors = tokens.darkMode?.colors ?? {};
const missingDark = darkMap.filter(([, token]) => !darkColors[token]?.hsl);
if (missingDark.length > 0) {
  console.error(`tokens.json.darkMode.colors ناقص: ${missingDark.map(([, t]) => t).join(", ")}`);
  process.exit(1);
}
const darkColorLines = darkMap
  .map(([name, token]) => `    override val ${name} = Color(${argb(darkColors[token].hsl)}) // ${token}`)
  .join("\n");

const darkColorKt = `package site.nooreleman.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * ملف مولّد من design/tokens.json. متعدّلوش بإيد.
 * أعِد التوليد بـ: node scripts/generate-design-tokens.mjs
 *
 * ألوان الوضع الداكن: نفس أسماء الوضع الفاتح، والقيم من قسم
 * \`darkMode.colors\` اللي الموقع بيستخدمه في \`:root.dark\`.
 */
object NoorDarkColors : NoorPalette {
${darkColorLines}
    // لوحة الهيرو في الوضع الداكن: توكنز panel/panel-raised من نفس الملف،
    // عشان الكارت ما يبقاش أخضر ساطع في وسط واجهة غامقة.
    override val Panel = Color(${argb(darkColors["panel"] ? darkColors["panel"].hsl : "")}) // panel
    override val PanelRaised = Color(${argb(darkColors["panel-raised"] ? darkColors["panel-raised"].hsl : "")}) // panel-raised
    override val HeroStart = PanelRaised
    override val HeroEnd = Panel
    override val OnPanel = Ink
}
`;

// الحركة: المدة من نفس CSS الموقع (transition: ... 0.25s ease-out).
const motionMatch = css.match(/transition:[^;]*?([0-9.]+)s\s+ease-out/);
if (!motionMatch) {
  console.error("مفيش transition بمدة ease-out في src/index.css");
  process.exit(1);
}
const motionMillis = Math.round(Number(motionMatch[1]) * 1000);

const motionKt = `package site.nooreleman.app.ui.theme

/**
 * ملف مولّد من src/index.css. متعدّلوش بإيد.
 *
 * الموقع بيحرّك بـ\`transition: ... ${motionMatch[1]}s ease-out\` (شوف hover-lift).
 * نفس المدة هنا، والمنحنى في \`NoorMotion.easing\` (ease-out).
 */
object NoorMotion {
    /** مدة الحركة بالملي ثانية، من CSS الموقع. */
    const val durationMillis = ${motionMillis}
}
`;

const elevationKt = `package site.nooreleman.app.ui.theme

import androidx.compose.ui.unit.dp

/**
 * ملف مولّد من design/tokens.json + src/index.css. متعدّلوش بإيد.
 *
 * كومبوز مش فيه box-shadow، فبنقرا قيم \`--shadow-*\` من نفس CSS الموقع
 * ونحوّلها لارتفاع (elevation):
 *   elevation = ceil( أقصى (إزاحة Y + نصف التمويه + الانتشار) )
 */
object NoorElevation {
${elevationLines}
}
`;

// واجهة مشتركة: نفس الأسماء في الوضعين، فالواجهة تكتب الاسم مرة واحدة.
const paletteInterface = Object.keys(tokens.colors)
  .filter((key) => !key.startsWith("$"))
  .map((key) => `    val ${pascal(key)}: Color`)
  .concat([
    "    /** لوحة الهيرو (كارت الصلاة القادمة): سطح أخضر غامق في الوضعين. */",
    "    val Panel: Color",
    "    val PanelRaised: Color",
    "    val HeroStart: Color",
    "    val HeroEnd: Color",
    "    /** لون النص فوق لوحة الهيرو. */",
    "    val OnPanel: Color",
  ])
  .join("\n");

const colorKt = `package site.nooreleman.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * ملف مولّد من design/tokens.json. متعدّلوش بإيد.
 * أعِد التوليد بـ: node scripts/generate-design-tokens.mjs
 */
interface NoorPalette {
${paletteInterface}
}

object NoorColors : NoorPalette {
${colorLines}
    // لوحة الهيرو في الوضع الفاتح: نفس درجات الأخضر الغامق المستخدمة في التصميم.
    override val Panel = Emerald800
    override val PanelRaised = Emerald700
    override val HeroStart = Emerald800
    override val HeroEnd = Emerald500
    override val OnPanel = PrimaryForeground
}
`;

const spacingLines = Object.entries(tokens.spacing)
  .map(([key, dp]) => `    val ${key} = ${dp}.dp`)
  .join("\n");
const radiusLines = Object.entries(tokens.radius)
  .map(([key, dp]) => `    val ${key} = ${dp}.dp`)
  .join("\n");
const iconLines = Object.entries(tokens.iconSize)
  .filter(([key]) => !key.startsWith("$"))
  .map(([key, dp]) => `    val ${key} = ${dp}.dp`)
  .join("\n");

const dimensKt = `package site.nooreleman.app.ui.theme

import androidx.compose.ui.unit.dp

/** ملف مولّد من design/tokens.json. متعدّلوش بإيد. */
object NoorSpacing {
${spacingLines}
}

object NoorRadius {
${radiusLines}
}

/** مقاسات الأيقونات المتكررة. */
object NoorIconSize {
${iconLines}
}

/**
 * أقل مساحة لمس في التطبيق. الانحراف عن الويب مقصود وموثّق:
 * الويب بيستخدم touchTargetDp = 44px (إرشاد الويب)، وأندرويد بيطلب 48dp
 * كحد أدنى لإمكانية الوصول، فالتطبيق بياخد touchTargetDpAndroid.
 */
val MinTouchTarget = ${Number(tokens.touchTargetDpAndroid)}.dp
`;


const typeKt = `package site.nooreleman.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import site.nooreleman.app.R

/** Fustat لواجهة التطبيق، Amiri لنص القرآن. نفس خطوط الويب. */
// فسطاط أساسي وأميري fallback: علامات زي U+06D6 وU+06E1 وU+06ED وU+0610
// وU+FDFA مش في فسطاط، وبدون fallback بتطلع مربع.
val Fustat = FontFamily(
    Font(R.font.fustat_variable, FontWeight.Normal),
    Font(R.font.amiri_regular, FontWeight.Normal),
)
val Amiri = FontFamily(Font(R.font.amiri_regular, FontWeight.Normal))

/**
 * خط المصحف: KFGQPC HAFS Uthmanic Script (الإصدار 2.2) من مجمع الملك فهد
 * لطباعة المصحف الشريف. ده الخط اللي بيستخدمه القارئ وصفحة المصحف.
 *
 * الرخصة (اتفاقية المجمع، مقروءة من جدول الأسماء جوه ملف الخط):
 * الاستخدام والنسخ والتوزيع مجانًا، وممنوع بيع الخط نفسه أو تعديله أو فكّه.
 * النص الكامل: \`assets/licenses/kfgqpc-hafs-EULA.txt\`، ومذكور في \`NOTICE\`
 * وفي شاشة «مصادر وتراخيص». الملف مشحون زي ما هو بدون subsetting.
 */
val KfgqpcHafs = FontFamily(Font(R.font.kfgqpc_hafs, FontWeight.Normal))

/** نسخة أميري قرآن — باقية للرجوع وللمقارنة، ومش مستخدمة في الرسم دلوقتي. */
val AmiriQuran = FontFamily(Font(R.font.amiri_quran, FontWeight.Normal))

/** نص الآيات في القارئ: خط المصحف، مش الخط العادي. */
val MushafTextStyle = TextStyle(
    fontFamily = KfgqpcHafs,
    fontWeight = FontWeight.Normal,
    fontSize = 21.sp,
    lineHeight = 44.sp,
)

/**
 * ملف مولّد من design/tokens.json. متعدّلوش بإيد.
 * ارتفاعات السطر مظبوطة للعربي: 1.8 للنص، 2.1 لنص القرآن.
 */
val NoorTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = Fustat,
        fontWeight = FontWeight.Bold,
        fontSize = ${tokens.type.display.sizeSp}.sp,
        lineHeight = ${tokens.type.display.lineHeightSp}.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = Fustat,
        fontWeight = FontWeight.Bold,
        fontSize = ${tokens.type.title.sizeSp}.sp,
        lineHeight = ${tokens.type.title.lineHeightSp}.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = Fustat,
        fontWeight = FontWeight.Bold,
        fontSize = ${tokens.type.rowTitle.sizeSp}.sp,
        lineHeight = ${tokens.type.rowTitle.lineHeightSp}.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = Fustat,
        fontWeight = FontWeight.Normal,
        fontSize = ${tokens.type.body.sizeSp}.sp,
        lineHeight = ${tokens.type.body.lineHeightSp}.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = Fustat,
        fontWeight = FontWeight.Normal,
        fontSize = ${tokens.type.caption.sizeSp}.sp,
        lineHeight = ${tokens.type.caption.lineHeightSp}.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = Fustat,
        fontWeight = FontWeight.Bold,
        fontSize = ${tokens.type.eyebrow.sizeSp}.sp,
        lineHeight = ${tokens.type.eyebrow.lineHeightSp}.sp,
    ),
)

/** نص قرآني: أميري، سطر أوسع من العادي. */
val QuranTextStyle = TextStyle(
    fontFamily = Amiri,
    fontWeight = FontWeight.Normal,
    fontSize = ${tokens.type.quran.sizeSp}.sp,
    lineHeight = ${tokens.type.quran.lineHeightSp}.sp,
)
`;

const mushafTokens = tokens.mushafColors;
const paletteLines = (entries, indent) =>
  Object.entries(entries)
    .map(([key, value]) => `${indent}${key} = Color(${colorValue(value)}),`)
    .join("\n");

const mushafKt = `package site.nooreleman.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * ملف مولّد من design/tokens.json. متعدّلوش بإيد.
 * بالِت ورق وحبر صفحة المصحف: نفس قيم التصميم المقاسة، مكان واحد مسمّى.
 */
data class MushafPalette(
    val canvas: Color,
    val page: Color,
    val ink: Color,
    val inkSoft: Color,
    val gold: Color,
    val frame: Color,
    val band: Color,
    val rosetteFill: Color,
    val highlight: Color,
) {
    companion object {
        val Light = MushafPalette(
            canvas = NoorColors.Background,
            page = NoorColors.Surface,
            ink = NoorColors.Ink,
            inkSoft = NoorColors.InkSoft,
${paletteLines(mushafTokens.light, "            ")}
        )

        /** غامق مخضر مش أسود، ونص كريمي مش أبيض، وذهب مطفي عشان ما يلمعش. */
        val Dark = MushafPalette(
${paletteLines(mushafTokens.dark, "            ")}
        )
    }
}
`;

const quranTextSizeKt = `package site.nooreleman.app.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp

/**
 * ملف مولّد من design/tokens.json. متعدّلوش بإيد.
 * سلّم مقاسات نص القرآن في شاشات المحتوى. نفس القيم اللي كانت في كل شاشة،
 * بس في مكان واحد بدل أرقام مكتوبة بإيد.
 */
object QuranTextSize {
${Object.entries(tokens.quranTextSize)
  .filter(([key]) => !key.startsWith("$"))
  .map(([key, value]) => `    val ${key.toUpperCase()} = QuranTextStyle.copy(\n        fontSize = ${value.fontSizeSp}.sp,\n        lineHeight = ${value.lineHeightSp}.sp,\n    )`)
  .join("\n")}
}
`;

const targets = [
  [join(themeDir, "Color.kt"), colorKt],
  [join(themeDir, "DarkColor.kt"), darkColorKt],
  [join(themeDir, "Elevation.kt"), elevationKt],
  [join(themeDir, "Motion.kt"), motionKt],
  [join(themeDir, "Dimens.kt"), dimensKt],
  [join(themeDir, "Type.kt"), typeKt],
  [join(themeDir, "Mushaf.kt"), mushafKt],
  [join(themeDir, "QuranTextSize.kt"), quranTextSizeKt],
];

const check = process.argv.includes("--check");
let stale = 0;

for (const [path, content] of targets) {
  let current = "";
  try {
    current = readFileSync(path, "utf8");
  } catch {
    current = "";
  }
  if (current === content) continue;
  stale += 1;
  if (check) {
    console.error(`stale: ${path}`);
  } else {
    writeFileSync(path, content);
    console.log(`wrote: ${path}`);
  }
}

if (check) {
  if (stale > 0) {
    console.error(`\n${stale} file(s) out of date. Run: node scripts/generate-design-tokens.mjs`);
    process.exit(1);
  }
  console.log("design tokens are in sync");
}
