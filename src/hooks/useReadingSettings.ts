import { useCallback, useEffect, useState } from "react";
import { useThemeOptional } from "@/hooks/use-theme";

export type ReadingFontSize = "sm" | "md" | "lg" | "xl";
export type ReadingBgTheme = "default" | "parchment" | "sepia" | "sage";

export interface ReadingSettings {
  readingMode: boolean;
  fontSize: ReadingFontSize;
  bgTheme: ReadingBgTheme;
  nightMode: boolean;
}

const STORAGE_KEY = "al_noor_reading_settings_v1";
const SYNC_EVENT = "al-noor-reading-settings-change";

export const DEFAULT_READING_SETTINGS: ReadingSettings = {
  readingMode: false,
  fontSize: "md",
  bgTheme: "default",
  nightMode: false,
};

export const FONT_SIZE_ORDER: ReadingFontSize[] = ["sm", "md", "lg", "xl"];

export const FONT_SIZE_LABELS: Record<ReadingFontSize, string> = {
  sm: "صغير",
  md: "متوسط",
  lg: "كبير",
  xl: "كبير جداً",
};

export const FONT_SIZE_CLASSES: Record<
  ReadingFontSize,
  { azkar: string; quran: string }
> = {
  sm: {
    azkar: "text-base sm:text-lg md:text-xl leading-[2.1] sm:leading-[2.1] md:leading-[2.15]",
    quran: "text-xl md:text-2xl leading-[2.4] md:leading-[2.5]",
  },
  md: {
    azkar: "text-lg sm:text-xl md:text-2xl leading-[2.25] sm:leading-[2.25] md:leading-[2.3]",
    quran: "text-2xl md:text-3xl leading-[2.65] md:leading-[2.75]",
  },
  lg: {
    azkar: "text-xl sm:text-2xl md:text-3xl leading-[2.35] sm:leading-[2.4] md:leading-[2.45]",
    quran: "text-3xl md:text-4xl leading-[2.8] md:leading-[2.9]",
  },
  xl: {
    azkar: "text-2xl sm:text-3xl md:text-4xl leading-[2.5] sm:leading-[2.55] md:leading-[2.6]",
    quran: "text-4xl md:text-5xl leading-[2.95] md:leading-[3.05]",
  },
};

export const BG_THEME_OPTIONS: {
  id: ReadingBgTheme;
  label: string;
  swatchClass: string;
  cardStyle: string;
  sectionStyle: string;
  darkCardStyle?: string;
  darkSectionStyle?: string;
  darkSwatchClass?: string;
}[] = [
  {
    id: "default",
    label: "افتراضي",
    swatchClass: "bg-white border-stone-300",
    cardStyle: "bg-gradient-card border-border text-foreground",
    sectionStyle: "",
  },
  {
    id: "parchment",
    label: "كريمي (مصحف)",
    swatchClass: "bg-[#FBF6E9] border-[#E2D6B5]",
    cardStyle: "bg-[#FBF6E9] border-[#E2D6B5] text-[#262118]",
    sectionStyle: "bg-[#F6EFE0]/70",
    // النسخة الليلية: نفس الصبغة الكريمية بس غامقة وآمنة للعين
    darkCardStyle: "bg-[#1E1A12] border-[#3A3222] text-[#EAE2D2]",
    darkSectionStyle: "bg-[#181510]/70",
    darkSwatchClass: "bg-[#1E1A12] border-[#3A3222]",
  },
  {
    id: "sepia",
    label: "ورق دافئ",
    swatchClass: "bg-[#F3E7CE] border-[#D8C59E]",
    cardStyle: "bg-[#F3E7CE] border-[#D8C59E] text-[#2C2216]",
    sectionStyle: "bg-[#EDE0C4]/65",
    darkCardStyle: "bg-[#1F1A13] border-[#3B3225] text-[#EAE2D4]",
    darkSectionStyle: "bg-[#191510]/70",
    darkSwatchClass: "bg-[#1F1A13] border-[#3B3225]",
  },
  {
    id: "sage",
    label: "أخضر هادئ",
    swatchClass: "bg-[#ECF4EE] border-[#C4DEC9]",
    cardStyle: "bg-[#ECF4EE] border-[#C4DEC9] text-[#172A20]",
    sectionStyle: "bg-[#E3EFE7]/65",
    darkCardStyle: "bg-[#111C16] border-[#26382E] text-[#E7EFE8]",
    darkSectionStyle: "bg-[#0E1712]/70",
    darkSwatchClass: "bg-[#111C16] border-[#26382E]",
  },
];

// الوضع الليلي للقراءة بقى هو نفس وضع الموقع: نفس التوكنز، مفيش لوحة ألوان تانية.
export const NIGHT_MODE_STYLES = {
  sectionStyle: "bg-card text-foreground rounded-3xl transition-colors duration-300",
  cardStyle: "bg-card border-border text-foreground shadow-none",
  mutedText: "text-muted-foreground",
  virtueBox: "bg-surface-muted border-border text-foreground",
  virtueLabel: "text-gold-ink",
};

function loadSettings(): ReadingSettings {
  if (typeof window === "undefined") return DEFAULT_READING_SETTINGS;
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return DEFAULT_READING_SETTINGS;
    const parsed = JSON.parse(raw) as Partial<ReadingSettings>;
    return {
      readingMode: typeof parsed.readingMode === "boolean" ? parsed.readingMode : false,
      fontSize:
        parsed.fontSize && FONT_SIZE_ORDER.includes(parsed.fontSize)
          ? parsed.fontSize
          : "md",
      bgTheme:
        parsed.bgTheme && BG_THEME_OPTIONS.some((o) => o.id === parsed.bgTheme)
          ? parsed.bgTheme
          : "default",
      nightMode: typeof parsed.nightMode === "boolean" ? parsed.nightMode : false,
    };
  } catch {
    return DEFAULT_READING_SETTINGS;
  }
}

export function useReadingSettings() {
  const [settings, setSettingsState] = useState<ReadingSettings>(loadSettings);
  const theme = useThemeOptional();
  // لو مفيش ThemeProvider (اختبارات أو شجرة مستقلة) بنستخدم القيمة المخزنة،
  // وبنطبّق كلاس dark على <html> بنفسه.
  const nightMode = theme ? theme.resolved === "dark" : settings.nightMode;
  const setChoice = theme ? theme.setChoice : () => {};

  useEffect(() => {
    if (theme || typeof document === "undefined") return;
    document.documentElement.classList.toggle("dark", settings.nightMode);
  }, [theme, settings.nightMode]);

  useEffect(() => {
    const onSync = () => {
      setSettingsState(loadSettings());
    };
    window.addEventListener(SYNC_EVENT, onSync);
    window.addEventListener("storage", onSync);
    return () => {
      window.removeEventListener(SYNC_EVENT, onSync);
      window.removeEventListener("storage", onSync);
    };
  }, []);

  const updateSettings = useCallback(
    (updater: Partial<ReadingSettings> | ((prev: ReadingSettings) => ReadingSettings)) => {
      setSettingsState((prev) => {
        const next = typeof updater === "function" ? updater(prev) : { ...prev, ...updater };
        try {
          localStorage.setItem(STORAGE_KEY, JSON.stringify(next));
          window.dispatchEvent(new Event(SYNC_EVENT));
        } catch {
          // Ignore storage errors
        }
        return next;
      });
    },
    []
  );

  const toggleReadingMode = useCallback(() => {
    updateSettings((prev) => ({ ...prev, readingMode: !prev.readingMode }));
  }, [updateSettings]);

  const toggleNightMode = useCallback(() => {
    if (theme) {
      setChoice(nightMode ? "light" : "dark");
      updateSettings((prev) => ({ ...prev, readingMode: true }));
      return;
    }
    updateSettings((prev) => ({ ...prev, readingMode: true, nightMode: !prev.nightMode }));
  }, [theme, setChoice, nightMode, updateSettings]);

  const setFontSize = useCallback(
    (fontSize: ReadingFontSize) => {
      updateSettings((prev) => ({ ...prev, readingMode: true, fontSize }));
    },
    [updateSettings]
  );

  const stepFontSize = useCallback(
    (delta: number) => {
      updateSettings((prev) => {
        const idx = FONT_SIZE_ORDER.indexOf(prev.fontSize);
        const nextIdx = Math.max(0, Math.min(FONT_SIZE_ORDER.length - 1, idx + delta));
        return {
          ...prev,
          readingMode: true,
          fontSize: FONT_SIZE_ORDER[nextIdx],
        };
      });
    },
    [updateSettings]
  );

  const setBgTheme = useCallback(
    (bgTheme: ReadingBgTheme) => {
      setChoice("light");
      updateSettings((prev) => ({ ...prev, readingMode: true, bgTheme }));
    },
    [updateSettings]
  );

  const resetSettings = useCallback(() => {
    updateSettings(DEFAULT_READING_SETTINGS);
  }, [updateSettings]);

  const baseTheme =
    BG_THEME_OPTIONS.find((t) => t.id === settings.bgTheme) ?? BG_THEME_OPTIONS[0];
  // في الوضع الليلي بنستخدم النسخة الليلية من نفس الثيم، فالاختيار بيفضل محسوس
  const activeTheme = nightMode
    ? {
        ...baseTheme,
        cardStyle: baseTheme.darkCardStyle ?? baseTheme.cardStyle,
        sectionStyle: baseTheme.darkSectionStyle ?? baseTheme.sectionStyle,
        swatchClass: baseTheme.darkSwatchClass ?? baseTheme.swatchClass,
      }
    : baseTheme;

  return {
    settings: { ...settings, nightMode },
    activeTheme,
    toggleReadingMode,
    toggleNightMode,
    setFontSize,
    stepFontSize,
    setBgTheme,
    resetSettings,
  };
}
