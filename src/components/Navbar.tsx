import { Link, useLocation } from "react-router-dom";
import { Search, Moon, Sun, BookOpen, Sparkles, Trophy, BookMarked, ScrollText, LogIn, LogOut, Shield, Menu, X, User, CircleDot, Heart } from "lucide-react";
import { Button } from "@/components/ui/button";
import { useAuth } from "@/hooks/useAuth";
import { lazy, Suspense, useCallback, useRef, useState } from "react";
import { cn } from "@/lib/utils";
import { SmartLink } from "@/components/SmartLink";
import { ThemeToggle } from "@/components/ThemeToggle";

const MobileNavDrawer = lazy(() => import("./MobileNavDrawer").then(m => ({ default: m.MobileNavDrawer })));

const navItems = [
  { to: "/", label: "الرئيسية", icon: Sparkles },
  { to: "/morning", label: "أذكار الصباح", icon: Sun },
  { to: "/evening", label: "أذكار المساء", icon: Moon },
  { to: "/duas", label: "الأدعية", icon: BookMarked },
  { to: "/hadith", label: "الأحاديث", icon: ScrollText },
  { to: "/favorites", label: "مفضلتك", icon: Heart },
  { to: "/tasbih", label: "السبحة", icon: CircleDot },
  { to: "/quran", label: "القرآن", icon: BookOpen },
  { to: "/quiz", label: "الاختبار", icon: Trophy },
];

export function Navbar() {
  const location = useLocation();
  const { user, isAdmin, signOut } = useAuth();
  const [open, setOpen] = useState(false);
  // Load the drag/animation code only on first use. Keep it mounted for the exit animation.
  const [menuReady, setMenuReady] = useState(false);
  const close = useCallback(() => setOpen(false), []);
  const menuButtonRef = useRef<HTMLButtonElement>(null);

  return (
    <header className="sticky top-0 z-50 w-full border-b border-border/40 bg-background/85 backdrop-blur-lg">
      <div className="container flex min-h-16 flex-wrap items-center justify-between gap-y-1">
        <Link
          to="/"
          className="flex min-h-11 items-center gap-2 rounded-lg font-display text-lg sm:text-xl font-bold text-primary"
        >
          <div className="hidden h-9 w-9 min-[360px]:flex items-center justify-center rounded-xl bg-gradient-emerald shadow-glow">
            <Sparkles className="h-5 w-5 text-panel-foreground" />
          </div>
          <span>نور الإيمان</span>
        </Link>

        <nav className="hidden flex-wrap items-center gap-1 xl:flex">
          {navItems.map((item) => {
            const Icon = item.icon;
            const active = location.pathname === item.to;
            return (
              <SmartLink
                key={item.to}
                prefetchOnVisible={false}
                to={item.to}
                aria-current={active ? "page" : undefined}
                className={cn(
                  "flex min-h-11 items-center gap-1 rounded-lg px-2 py-2 text-sm font-medium transition-smooth",
                  active
                    ? "bg-primary/10 text-primary"
                    : "text-muted-foreground hover:bg-muted hover:text-foreground"
                )}
              >
                <Icon className="h-4 w-4" />
                {item.label}
              </SmartLink>
            );
          })}
        </nav>

        <div className="hidden items-center gap-2 xl:flex">
          {isAdmin && (
            <Button asChild variant="outline" size="sm">
              <Link to="/admin">
                <Shield className="h-4 w-4" />
                لوحة التحكم
              </Link>
            </Button>
          )}
          {user ? (
            <>
              <Button asChild variant="outline" size="sm">
                <Link to="/profile">
                  <User className="h-4 w-4" />
                  حسابي
                </Link>
              </Button>
              <Button variant="ghost" size="sm" onClick={signOut}>
                <LogOut className="h-4 w-4" />
                خروج
              </Button>
            </>
          ) : (
            <Button asChild variant="emerald" size="sm">
              <Link to="/auth">
                <LogIn className="h-4 w-4" />
                دخول
              </Link>
            </Button>
          )}
        </div>

        <div className="flex items-center gap-1">
          <SmartLink to="/search" aria-label="البحث في الموقع" className="grid size-[44px] place-items-center rounded-xl hover:bg-muted">
            <Search className="size-5" aria-hidden="true" />
          </SmartLink>
          <ThemeToggle />
        </div>

        <div className="flex items-center gap-1 xl:hidden">
          <button
            ref={menuButtonRef}
            className="inline-flex h-11 w-11 items-center justify-center rounded-lg hover:bg-muted"
            onClick={() => { setMenuReady(true); setOpen(v => !v); }}
            aria-label="القائمة"
            aria-expanded={open}
            aria-controls="mobile-nav-drawer"
          >
            {open ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
          </button>
        </div>
      </div>

      {menuReady && <Suspense fallback={null}>
        <MobileNavDrawer
          open={open}
          onClose={close}
          triggerRef={menuButtonRef}
          title="نور الإيمان"
        >
          <nav className="flex flex-col gap-1">
            {navItems.map((item) => {
              const Icon = item.icon;
              const active = location.pathname === item.to;
              return (
                <SmartLink
                  key={item.to}
                  prefetchOnVisible={false}
                  to={item.to}
                  onClick={() => setOpen(false)}
                  aria-current={active ? "page" : undefined}
                  className={cn(
                    "flex min-h-11 items-center gap-3 rounded-lg px-3 py-3 text-sm font-medium transition-smooth",
                    active ? "bg-primary/10 text-primary" : "text-foreground hover:bg-muted"
                  )}
                >
                  <Icon className="h-4 w-4" />
                  {item.label}
                </SmartLink>
              );
            })}
            <div className="flex gap-2 pt-2 border-t border-border mt-2">
              {isAdmin && (
                <Button asChild variant="outline" size="sm" className="h-11 flex-1">
                  <Link to="/admin" onClick={() => setOpen(false)}>
                    <Shield className="h-4 w-4" /> الإدارة
                  </Link>
                </Button>
              )}
              {user ? (
                <>
                  <Button asChild variant="outline" size="sm" className="h-11 flex-1">
                    <Link to="/profile" onClick={() => setOpen(false)}>
                      <User className="h-4 w-4" /> حسابي
                    </Link>
                  </Button>
                  <Button variant="ghost" size="sm" onClick={signOut} className="h-11 flex-1">
                    <LogOut className="h-4 w-4" /> خروج
                  </Button>
                </>
              ) : (
                <Button asChild variant="emerald" size="sm" className="h-11 flex-1">
                  <Link to="/auth" onClick={() => setOpen(false)}>
                    <LogIn className="h-4 w-4" /> دخول
                  </Link>
                </Button>
              )}
            </div>
          </nav>
        </MobileNavDrawer>
      </Suspense>}
    </header>
  );
}
