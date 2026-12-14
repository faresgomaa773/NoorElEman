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
      <section className={`relative overflow-hidden bg-gradient-to-br ${gradient} text-panel-foreground py-16`}>
        <div className="absolute inset-0 pattern-arabesque opacity-20" />
        <div className="container relative text-center">
          <PageBreadcrumb items={[{ label: title }]} className="mb-5 text-panel-foreground" />
          <Icon className="h-12 w-12 mx-auto mb-4 text-accent" />
          <h1 className="font-display text-4xl md:text-5xl font-bold mb-3">{title}</h1>
          <p className="text-panel-foreground max-w-xl mx-auto mb-5">{subtitle}</p>
          <div className="flex flex-wrap items-center justify-center gap-2 text-xs">
            {category === "morning" ? (
              <SmartLink
                to="/evening"
                className="inline-flex min-h-11 items-center gap-1.5 rounded-full bg-surface text-foreground ring-1 ring-inset ring-black/10 hover:bg-surface/90 dark:bg-panel dark:text-panel-foreground dark:ring-white/20 dark:hover:bg-panel/90 px-3.5 py-1.5 font-medium transition-smooth"
              >
                انتقل إلى أذكار المساء الكاملة
              </SmartLink>
            ) : (
              <SmartLink
                to="/morning"
                className="inline-flex min-h-11 items-center gap-1.5 rounded-full bg-surface text-foreground ring-1 ring-inset ring-black/10 hover:bg-surface/90 dark:bg-panel dark:text-panel-foreground dark:ring-white/20 dark:hover:bg-panel/90 px-3.5 py-1.5 font-medium transition-smooth"
              >
                انتقل إلى أذكار الصباح الكاملة
              </SmartLink>
            )}
            <SmartLink
              to="/duas"
              className="inline-flex min-h-11 items-center gap-1.5 rounded-full bg-surface text-foreground ring-1 ring-inset ring-black/10 hover:bg-surface/90 dark:bg-panel dark:text-panel-foreground dark:ring-white/20 dark:hover:bg-panel/90 px-3.5 py-1.5 font-medium transition-smooth"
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
                  "pr-9 pl-9 h-10 rounded-xl",
                  nightMode && "bg-card border-border text-foreground placeholder:text-muted-foreground"
                )}
              />
              {searchQuery && (
                <button
                  type="button"
                  onClick={() => setSearchQuery("")}
                  aria-label="مسح البحث"
                  className="absolute left-3 top-1/2 -translate-y-1/2 text-muted-foreground hover:text-foreground"
                >
                  <X className="h-4 w-4" />
                </button>
              )}
            </div>

            <div
              className={cn(
                "flex items-center justify-between sm:justify-end gap-3 rounded-xl border px-3.5 py-2 text-xs sm:text-sm shrink-0",
                nightMode
                  ? "bg-card border-border text-foreground"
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
            <div className="text-center text-muted-foreground py-12">جاري التحميل...</div>
          ) : isError ? (
            <div className="text-center py-12" role="alert">
              <p className="text-destructive mb-4">تعذّر تحميل الأذكار، حاول مرة أخرى.</p>
              <Button variant="outline" onClick={() => refetch()}>إعادة المحاولة</Button>
            </div>
          ) : filteredAzkar.length === 0 ? (
            <div className="text-center text-muted-foreground py-12">
              {searchQuery ? "لا توجد أذكار مطابقة لبحثك." : "لا توجد أذكار حالياً."}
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
                          ? "bg-card border-emerald-600/50 text-foreground"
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
                        nightMode ? "bg-surface-muted" : "bg-muted"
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
                            ? "bg-surface-muted text-gold-ink"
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
                              ? "text-foreground hover:bg-surface-muted active:bg-border focus-visible:outline-none"
                              : "text-inherit hover:bg-accent/15 active:bg-accent/25 focus-visible:bg-accent/15 focus-visible:outline-none"
                        )}
                      >
                        <span
                          className={cn(
                            "sm:hidden inline-flex items-center justify-center h-6 w-6 me-2 rounded-full text-[11px] font-bold align-middle tabular-nums",
                            nightMode
                              ? "bg-surface-muted text-gold-ink"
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
                              : "bg-gradient-emerald text-panel-foreground hover:scale-105 hover:shadow-glow active:scale-95"
                          )}
                        >
                          {done ? <Check className="h-5 w-5 sm:h-6 sm:w-6 mx-auto" /> : remaining}
                        </button>
                        <span
                          className={cn(
                            "text-[10px] sm:text-[11px] font-medium leading-none tabular-nums",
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
                              "h-11 w-10",
                              fav
                                ? "text-rose-500 hover:text-rose-600"
                                : nightMode
                                  ? "text-muted-foreground hover:text-foreground hover:bg-surface-muted"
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
                              "h-11 w-10",
                              nightMode
                                ? "text-muted-foreground hover:text-foreground hover:bg-surface-muted"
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
                          "text-[11px] sm:text-xs mt-1.5",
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
