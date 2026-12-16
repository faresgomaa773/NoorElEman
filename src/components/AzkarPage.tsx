import { useContentAnchor } from "@/hooks/useContentAnchor";
import { useAutoAnimate } from "@formkit/auto-animate/react";
import { useMemo, useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { motion } from "framer-motion";
import { Sun, RotateCcw, Check, Heart, Search, X } from "lucide-react";
import { supabase } from "@/integrations/supabase/client";
import { DEFAULT_AZKAR } from "@/data/islamicData";
import { Layout } from "@/components/Layout";
import { SmartLink } from "@/components/SmartLink";
import { PageBreadcrumb } from "@/components/PageBreadcrumb";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { useToast } from "@/hooks/use-toast";
import {
  FONT_SIZE_CLASSES,
  NIGHT_MODE_STYLES,
  useReadingSettings,
} from "@/hooks/useReadingSettings";
import { useFavorites } from "@/hooks/useFavorites";
import { ReadingModeToolbar } from "@/components/ReadingModeToolbar";
import { filterAzkar, mergeUniqueAzkar } from "@/lib/quranAndQuizUtils";
import { cn } from "@/lib/utils";

interface Zikr {
  id: string;
  text: string;
  repeat_count: number;
  virtue: string | null;
  source: string | null;
}

interface Props {
  category: "morning" | "evening";
  title: string;
  subtitle: string;
  Icon: typeof Sun;
  gradient: string;
}

export function AzkarPage({ category, title, subtitle, Icon, gradient }: Props) {
  const [listRef] = useAutoAnimate();
  const [counts, setCounts] = useState<Record<string, number>>({});
  const [searchQuery, setSearchQuery] = useState("");
  const { toast } = useToast();
  const { isFavorite, toggleFavorite } = useFavorites();
  const {
    settings,
    activeTheme,
    toggleReadingMode,
    toggleNightMode,
    setFontSize,
    stepFontSize,
    setBgTheme,
    resetSettings,
  } = useReadingSettings();

  const defaultCategoryAzkar = useMemo(
    () => DEFAULT_AZKAR.filter((z) => z.category === category),
    [category]
  );

  const { data: azkar = defaultCategoryAzkar, isPending: loading, isError, refetch } = useQuery<Zikr[]>({
    queryKey: ["azkar", category],
    staleTime: 5 * 60 * 1000,
    placeholderData: () => defaultCategoryAzkar,
    queryFn: async ({ signal }) => {
      try {
        const { data, error } = await supabase
          .from("azkar")
          .select("id, text, repeat_count, virtue, source")
          .eq("category", category)
          .order("display_order")
          .abortSignal(signal);
        if (!error && data && data.length > 0) {
          return mergeUniqueAzkar(defaultCategoryAzkar, data as Zikr[]);
        }
      } catch {
        // Fallback to local authentic Azkar
      }
      return defaultCategoryAzkar;
    },
  });

  const filteredAzkar = useMemo(
    () => filterAzkar(azkar, searchQuery),
    [azkar, searchQuery]
  );
  useContentAnchor(filteredAzkar);

  const completedCount = useMemo(
    () => azkar.filter((z) => (counts[z.id] ?? 0) >= z.repeat_count).length,
    [azkar, counts]
  );

  const hasAnyProgress = useMemo(
    () => Object.values(counts).some((c) => c > 0),
    [counts]
  );

  const increment = (id: string, max: number) => {
    setCounts((prev) => {
      const current = prev[id] ?? 0;
      const next = Math.min(current + 1, max);
      if (next === max && current < max) {
        toast({ title: "أتممت الذكر", description: "تقبّل الله منك" });
      }
      return { ...prev, [id]: next };
    });
  };

  const reset = (id: string) => setCounts((p) => ({ ...p, [id]: 0 }));
  const resetAll = () => {
    setCounts({});
    toast({ title: "تم تصفير العدّادات", description: "يمكنك البدء من جديد" });
  };

  const handleToggleFavorite = (z: Zikr) => {
    const added = toggleFavorite({
      sourceId: z.id,
      type: "azkar",
      title,
      text: z.text,
      category,
      repeat_count: z.repeat_count,
      virtue: z.virtue,
      source: z.source,
    });
    toast({
      title: added ? "تمت الإضافة إلى مفضلتك" : "تمت الإزالة من المفضلة",
      description: added ? "يمكنك الرجوع إليها في صفحة مفضلتك" : undefined,
    });
  };

  const { nightMode, fontSize } = settings;
  const fontClass = FONT_SIZE_CLASSES[fontSize].azkar;

  return (
    <Layout>
      <section className={`relative overflow-hidden bg-gradient-to-br ${gradient} text-primary-foreground py-10 sm:py-14`}>
        <div className="absolute inset-0 pattern-arabesque opacity-20" />
        <div className="container relative text-center">
          <PageBreadcrumb items={[{ label: title }]} className="mb-5" />
          <Icon className="mx-auto mb-3 h-10 w-10 text-accent-on-emerald" />
          <h1 className="mb-3 font-display text-3xl font-bold sm:text-4xl md:text-5xl">{title}</h1>
          <p className="mx-auto mb-5 max-w-xl text-[0.95rem] leading-relaxed text-white/90 sm:text-base">{subtitle}</p>
          <div className="flex flex-wrap items-center justify-center gap-2 text-label">
            {category === "morning" ? (
              <SmartLink
                to="/evening"
                className="hero-ghost inline-flex min-h-11 items-center gap-1.5 rounded-full px-3.5 py-1.5 font-semibold transition-smooth"
              >
                انتقل إلى أذكار المساء الكاملة
              </SmartLink>
            ) : (
              <SmartLink
                to="/morning"
                className="hero-ghost inline-flex min-h-11 items-center gap-1.5 rounded-full px-3.5 py-1.5 font-semibold transition-smooth"
              >
                انتقل إلى أذكار الصباح الكاملة
              </SmartLink>
            )}
            <SmartLink
              to="/duas"
              className="hero-ghost inline-flex min-h-11 items-center gap-1.5 rounded-full px-3.5 py-1.5 font-semibold transition-smooth"
            >
              تصفّح الأدعية المأثورة من القرآن والسنة
            </SmartLink>
          </div>
        </div>
      </section>

      <section className="container py-10">
        <div
          className={cn(
            "max-w-3xl mx-auto rounded-3xl transition-colors duration-300",
            nightMode
              ? cn(NIGHT_MODE_STYLES.sectionStyle, "p-4 sm:p-6")
              : activeTheme.id !== "default"
                ? cn(activeTheme.sectionStyle, "p-4 sm:p-6")
                : ""
          )}
        >
          <ReadingModeToolbar
            settings={settings}
            onToggleReadingMode={toggleReadingMode}
            onToggleNightMode={toggleNightMode}
            onSetFontSize={setFontSize}
            onStepFontSize={stepFontSize}
            onSetBgTheme={setBgTheme}
            onReset={resetSettings}
          />

          {/* Search and session progress bar */}
          <div className="flex flex-col sm:flex-row items-stretch sm:items-center justify-between gap-3 mb-6">
            <div className="relative flex-1">
              <Search className="absolute right-3 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground pointer-events-none" />
              <Input
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="ابحث في الأذكار أو الفضل أو المصدر..."
                aria-label="ابحث في الأذكار"
                className={cn(
                  "h-11 rounded-xl pr-10 pl-10",
                  nightMode && "bg-[#15241F] border-[#263B33] text-[#EAE3D2] placeholder:text-[#8FA39A]"
                )}
              />
              {searchQuery && (
                <button
                  type="button"
                  onClick={() => setSearchQuery("")}
                  aria-label="مسح البحث"
                  className="absolute left-3 top-1/2 flex h-8 w-8 -translate-y-1/2 items-center justify-center rounded-lg text-muted-foreground hover:text-foreground"
                >
                  <X className="h-4 w-4" />
                </button>
              )}
            </div>

            <div
              className={cn(
                "flex items-center justify-between sm:justify-end gap-3 rounded-xl border px-3.5 py-2 text-xs sm:text-sm shrink-0",
                nightMode
                  ? "bg-[#15241F] border-[#263B33] text-[#EAE3D2]"
                  : "bg-muted/60 border-border text-foreground"
              )}
              data-testid="azkar-progress-summary"
            >
              <span className="font-medium tabular-nums">
                أتممت <strong className="text-primary font-bold">{completedCount}</strong> من{" "}
                <strong className="font-bold">{azkar.length}</strong> ذكر
              </span>
              {hasAnyProgress && (
                <Button
                  type="button"
                  variant="ghost"
                  size="sm"
                  onClick={resetAll}
                  className="h-7 px-2 text-xs gap-1 text-muted-foreground hover:text-foreground"
                >
                  <RotateCcw className="h-3 w-3" />
                  تصفير الكل
                </Button>
              )}
            </div>
          </div>

          {loading ? (
            <div className="grid gap-4 sm:gap-5" aria-hidden="true">
              {[0, 1, 2].map((i) => (
                <div key={i} className="rounded-2xl border border-border bg-card p-4 shadow-soft">
                  <div className="skeleton h-4 w-24" />
                  <div className="skeleton mt-4 h-5 w-full" />
                  <div className="skeleton mt-2 h-5 w-11/12" />
                  <div className="skeleton mt-2 h-5 w-2/3" />
                  <div className="mt-4 flex gap-2">
                    <div className="skeleton h-11 w-24 rounded-xl" />
                    <div className="skeleton h-11 w-24 rounded-xl" />
                  </div>
                </div>
              ))}
            </div>
          ) : isError ? (
            <div className="rounded-2xl border border-destructive/25 bg-destructive/5 px-5 py-10 text-center" role="alert">
              <p className="mb-4 font-semibold text-destructive">تعذّر تحميل الأذكار، حاول مرة أخرى.</p>
              <Button variant="outline" className="h-11" onClick={() => refetch()}>إعادة المحاولة</Button>
            </div>
          ) : filteredAzkar.length === 0 ? (
            <div className="rounded-2xl border border-dashed border-border bg-card px-5 py-12 text-center">
              <Search className="mx-auto mb-3 h-6 w-6 text-muted-foreground" aria-hidden="true" />
              <p className="mb-1 font-semibold text-foreground">
                {searchQuery ? "لا توجد أذكار مطابقة لبحثك" : "لا توجد أذكار حالياً"}
              </p>
              <p className="mb-0 text-label text-muted-foreground">
                {searchQuery ? "جرّب كلمة أقصر أو امسح البحث." : "جرّب تحديث الصفحة بعد شوية."}
              </p>
              {searchQuery && (
                <Button variant="outline" className="mt-4 h-11" onClick={() => setSearchQuery("")}>
                  امسح البحث
                </Button>
              )}
            </div>
          ) : (
            <div ref={listRef} className="grid gap-4 sm:gap-5">
              {filteredAzkar.map((z, idx) => {
                const count = counts[z.id] ?? 0;
                const done = count >= z.repeat_count;
                const progress = (count / z.repeat_count) * 100;
                const remaining = Math.max(0, z.repeat_count - count);
                const fav = isFavorite("azkar", z.id);
                return (
                  <motion.div
                    key={z.id}
                    id={`content-${z.id}`}
                    tabIndex={-1}
                    initial={{ opacity: 0, y: 20 }}
                    whileInView={{ opacity: 1, y: 0 }}
                    viewport={{ once: true }}
                    transition={{ delay: Math.min(idx, 4) * 0.05 }}
                    className={cn(
                      "group relative rounded-2xl border p-3 sm:p-4 md:p-5 transition-smooth",
                      nightMode
                        ? done
                          ? "bg-[#152920] border-emerald-600/50 text-[#EAE3D2]"
                          : NIGHT_MODE_STYLES.cardStyle
                        : done
                          ? "border-success/40 bg-success/5"
                          : cn(activeTheme.cardStyle, "shadow-soft hover:shadow-medium hover:border-primary/40")
                    )}
                  >
                    {/* progress bar on top */}
                    <div
                      className={cn(
                        "absolute top-0 inset-x-0 h-1 rounded-t-2xl overflow-hidden",
                        nightMode ? "bg-[#24332D]" : "bg-muted"
                      )}
                    >
                      <div
                        className="h-full bg-gradient-gold transition-smooth"
                        style={{ width: `${progress}%` }}
                      />
                    </div>

                    <div className="flex items-start gap-2 sm:gap-3 mb-3">
                      {/* index badge */}
                      <div
                        className={cn(
                          "hidden sm:flex h-8 w-8 items-center justify-center rounded-full text-xs font-bold shrink-0 mt-1 tabular-nums",
                          nightMode
                            ? "bg-[#24362F] text-[#E5C158]"
                            : "bg-primary/10 text-primary"
                        )}
                      >
                        {idx + 1}
                      </div>

                      {/* dhikr text */}
                      <button
                        onClick={() => increment(z.id, z.repeat_count)}
                        disabled={done}
                        className={cn(
                          "flex-1 min-w-0 text-right font-quran tracking-wide rounded-xl px-2 sm:px-3 py-2 transition-smooth cursor-pointer break-words",
                          fontClass,
                          done
                            ? nightMode
                              ? "text-emerald-300 bg-emerald-950/40"
                              : "text-success/90 bg-success/10"
                            : nightMode
                              ? "text-[#EAE3D2] hover:bg-[#1F2F29] active:bg-[#263932] focus-visible:outline-none"
                              : "text-inherit hover:bg-accent/15 active:bg-accent/25 focus-visible:bg-accent/15 focus-visible:outline-none"
                        )}
                      >
                        <span
                          className={cn(
                            "sm:hidden inline-flex items-center justify-center h-6 w-6 me-2 rounded-full text-caption font-bold align-middle tabular-nums",
                            nightMode
                              ? "bg-[#24362F] text-[#E5C158]"
                              : "bg-primary/10 text-primary"
                          )}
                        >
                          {idx + 1}
                        </span>
                        {z.text}
                      </button>

                      {/* side counter + favorite + reset */}
                      <div className="flex flex-col items-center gap-1 shrink-0">
                        <button
                          onClick={() => increment(z.id, z.repeat_count)}
                          disabled={done}
                          aria-label="عدّ الذكر"
                          className={cn(
                            "relative h-12 w-12 sm:h-14 sm:w-14 md:h-16 md:w-16 rounded-2xl font-display font-extrabold text-lg sm:text-xl md:text-2xl transition-spring shadow-soft tabular-nums",
                            done
                              ? "bg-success text-success-foreground"
                              : "bg-gradient-emerald text-primary-foreground hover:scale-105 hover:shadow-glow active:scale-95"
                          )}
                        >
                          {done ? <Check className="h-5 w-5 sm:h-6 sm:w-6 mx-auto" /> : remaining}
                        </button>
                        <span
                          className={cn(
                            "text-caption font-medium leading-none tabular-nums",
                            nightMode ? NIGHT_MODE_STYLES.mutedText : "text-muted-foreground"
                          )}
                        >
                          {count}/{z.repeat_count}
                        </span>
                        <div className="flex items-center gap-0.5 mt-0.5">
                          <Button
                            type="button"
                            variant="ghost"
                            size="icon"
                            onClick={() => handleToggleFavorite(z)}
                            aria-pressed={fav}
                            aria-label={fav ? "إزالة من المفضلة" : "إضافة إلى المفضلة"}
                            className={cn(
                              "h-11 w-11",
                              fav
                                ? "text-rose-500 hover:text-rose-600"
                                : nightMode
                                  ? "text-[#A7B8B0] hover:text-[#EAE3D2] hover:bg-[#24362F]"
                                  : "text-muted-foreground hover:text-foreground"
                            )}
                          >
                            <Heart className={cn("h-3.5 w-3.5", fav && "fill-current")} />
                          </Button>
                          <Button
                            type="button"
                            variant="ghost"
                            size="icon"
                            onClick={() => reset(z.id)}
                            className={cn(
                              "h-11 w-11",
                              nightMode
                                ? "text-[#A7B8B0] hover:text-[#EAE3D2] hover:bg-[#24362F]"
                                : "text-muted-foreground hover:text-foreground"
                            )}
                            aria-label="إعادة"
                          >
                            <RotateCcw className="h-3.5 w-3.5" />
                          </Button>
                        </div>
                      </div>
                    </div>

                    {z.virtue && (
                      <div
                        className={cn(
                          "rounded-xl border p-2.5 sm:p-3 mb-2 text-xs sm:text-sm leading-relaxed",
                          nightMode
                            ? NIGHT_MODE_STYLES.virtueBox
                            : "bg-accent-soft border-accent/20 text-foreground/85"
                        )}
                      >
                        <span
                          className={cn(
                            "font-semibold",
                            nightMode ? NIGHT_MODE_STYLES.virtueLabel : "text-accent-foreground"
                          )}
                        >
                          الفضل:{" "}
                        </span>
                        {z.virtue}
                      </div>
                    )}
                    {z.source && (
                      <p
                        className={cn(
                          "text-caption sm:text-xs mt-1.5",
                          nightMode ? NIGHT_MODE_STYLES.mutedText : "text-muted-foreground"
                        )}
                      >
                        {z.source}
                      </p>
                    )}
                  </motion.div>
                );
              })}
            </div>
          )}
        </div>
      </section>
    </Layout>
  );
}
