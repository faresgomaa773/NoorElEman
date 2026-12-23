import { Moon, Sun } from "lucide-react";
import { useTheme } from "@/hooks/use-theme";

/**
 * تبديل الوضع الليلي. الافتراضي بيتبع إعداد النظام، ولما المستخدم يختار
 * بنفسه الاختيار بيتحفظ وبيغلب النظام. الهدف ٤٤×٤٤ على اللمس.
 */
export function ThemeToggle({ className }: { className?: string }) {
  const { resolved, toggle } = useTheme();
  const dark = resolved === "dark";
  return (
    <button
      type="button"
      onClick={toggle}
      aria-label={dark ? "التبديل إلى الوضع النهاري" : "التبديل إلى الوضع الليلي"}
      aria-pressed={dark}
      title={dark ? "الوضع النهاري" : "الوضع الليلي"}
      className={
        className ??
        "inline-flex h-11 w-11 shrink-0 items-center justify-center rounded-lg text-foreground transition-smooth hover:bg-muted focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2"
      }
    >
      {dark ? <Sun className="h-5 w-5" aria-hidden="true" /> : <Moon className="h-5 w-5" aria-hidden="true" />}
    </button>
  );
}
