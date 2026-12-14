import { createContext, useContext, useEffect, useMemo, useState } from "react";

/**
 * الوضع الليلي: الافتراضي إعداد النظام، ولو المستخدم اختار بنفسه بيتحفظ
 * الاختيار وبيغلب النظام. الاختيار في localStorage تحت "theme".
 */
export type ThemeChoice = "light" | "dark" | "system";

const STORAGE_KEY = "theme";

type ThemeContextValue = {
  choice: ThemeChoice;
  resolved: "light" | "dark";
  setChoice: (choice: ThemeChoice) => void;
  toggle: () => void;
};

const ThemeContext = createContext<ThemeContextValue | null>(null);

function systemPrefersDark(): boolean {
  if (typeof window === "undefined" || !window.matchMedia) return false;
  return window.matchMedia("(prefers-color-scheme: dark)").matches;
}

function readStored(): ThemeChoice {
  if (typeof window === "undefined") return "system";
  const stored = window.localStorage.getItem(STORAGE_KEY);
  return stored === "light" || stored === "dark" ? stored : "system";
}

function apply(resolved: "light" | "dark") {
  const root = document.documentElement;
  root.classList.toggle("dark", resolved === "dark");
  root.style.colorScheme = resolved;
}

export function ThemeProvider({ children }: { children: React.ReactNode }) {
  const [choice, setChoiceState] = useState<ThemeChoice>(() => readStored());
  const [systemDark, setSystemDark] = useState<boolean>(() => systemPrefersDark());

  const resolved: "light" | "dark" = choice === "system" ? (systemDark ? "dark" : "light") : choice;

  useEffect(() => {
    apply(resolved);
  }, [resolved]);

  useEffect(() => {
    if (!window.matchMedia) return;
    const query = window.matchMedia("(prefers-color-scheme: dark)");
    const listener = (event: MediaQueryListEvent) => setSystemDark(event.matches);
    query.addEventListener("change", listener);
    return () => query.removeEventListener("change", listener);
  }, []);

  const value = useMemo<ThemeContextValue>(
    () => ({
      choice,
      resolved,
      setChoice: (next) => {
        setChoiceState(next);
        if (next === "system") window.localStorage.removeItem(STORAGE_KEY);
        else window.localStorage.setItem(STORAGE_KEY, next);
      },
      toggle: () => {
        const next = resolved === "dark" ? "light" : "dark";
        setChoiceState(next);
        window.localStorage.setItem(STORAGE_KEY, next);
      },
    }),
    [choice, resolved],
  );

  return <ThemeContext.Provider value={value}>{children}</ThemeContext.Provider>;
}

/** نسخة ما بترميش لو مفيش Provider (بتستخدم في الاختبارات وهوكس مستقلة). */
export function useThemeOptional(): ThemeContextValue | null {
  return useContext(ThemeContext);
}

export function useTheme(): ThemeContextValue {
  const context = useContext(ThemeContext);
  if (context) return context;
  // احتياطي لو الكومبوننت اترسم بره الـProvider (اختبارات أو شجرة مستقلة):
  // بنقرأ كلاس dark من <html> وبنقلبه مباشرة.
  const dark = typeof document !== "undefined" && document.documentElement.classList.contains("dark");
  return {
    choice: dark ? "dark" : "light",
    resolved: dark ? "dark" : "light",
    setChoice: (next) => {
      const resolved = next === "system" ? (systemPrefersDark() ? "dark" : "light") : next;
      apply(resolved);
    },
    toggle: () => apply(dark ? "light" : "dark"),
  };
}
