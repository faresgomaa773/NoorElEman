import { Link, useLocation } from "react-router-dom";
import { BookOpen, Home, Sun, User } from "lucide-react";
import { cn } from "@/lib/utils";

/**
 * شريط التنقل السفلي على الموبايل: أربع وجهات بس، اللي بيتنقّل بينها
 * القارئ كل يوم. بيظهر في الرئيسية في الخطوة دي، لأن مشغّل الصوت في
 * صفحة القرآن ليه شريط سفلي خاص بيه ولسه محتاج تنسيق بينهم قبل ما
 * الشريط ينتقل للـLayout كله.
 */
const tabs = [
  { to: "/", label: "الرئيسية", icon: Home },
  { to: "/quran", label: "القرآن", icon: BookOpen },
  { to: "/morning", label: "الأذكار", icon: Sun },
  { to: "/profile", label: "حسابي", icon: User },
];

export function MobileTabBar() {
  const { pathname } = useLocation();

  return (
    <nav
      aria-label="التنقل السريع"
      className="fixed inset-x-0 bottom-0 z-40 border-t border-border bg-background/95 pb-[env(safe-area-inset-bottom)] backdrop-blur-lg lg:hidden"
    >
      <ul className="grid grid-cols-4">
        {tabs.map((tab) => {
          const Icon = tab.icon;
          const active = pathname === tab.to;
          return (
            <li key={tab.to}>
              <Link
                to={tab.to}
                aria-current={active ? "page" : undefined}
                className={cn(
                  "flex min-h-[56px] flex-col items-center justify-center gap-1 px-1 py-2 text-[11px] font-semibold transition-smooth",
                  active ? "text-primary" : "text-muted-foreground hover:text-foreground"
                )}
              >
                <span
                  className={cn(
                    "flex h-8 w-8 items-center justify-center rounded-full transition-smooth",
                    active ? "bg-primary/10" : "bg-transparent"
                  )}
                >
                  <Icon className="h-5 w-5" />
                </span>
                {tab.label}
              </Link>
            </li>
          );
        })}
      </ul>
    </nav>
  );
}
