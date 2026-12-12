import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { ArrowLeft, BookOpen, Check, RotateCcw } from "lucide-react";
import { Button } from "@/components/ui/button";
import { cn } from "@/lib/utils";
import { getSurahSlug } from "@/lib/site";
import { toArabicNumerals } from "@/lib/quranAndQuizUtils";
import {
  clearWird,
  loadWird,
  saveWird,
  startWird,
  wirdProgress,
  type WirdState,
} from "@/lib/wird";

const SYNC_EVENT = "noor-wird-change";

function readState(): WirdState | null {
  return loadWird();
}

function writeState(next: WirdState | null) {
  if (next) saveWird(next);
  else clearWird();
  if (typeof window !== "undefined") window.dispatchEvent(new Event(SYNC_EVENT));
}

/**
 * بطاقة الورد في الرئيسية: الخطة، والموضع، والباقي، واللي النهارده عليك.
 * مش مسابقة ومش نقاط: مجرد ورقة متابعة شخصية على جهاز القارئ.
 */
export function WirdCard({ className }: { className?: string }) {
  const [state, setState] = useState<WirdState | null>(readState);

  useEffect(() => {
    const sync = () => setState(readState());
    window.addEventListener(SYNC_EVENT, sync);
    window.addEventListener("storage", sync);
    return () => {
      window.removeEventListener(SYNC_EVENT, sync);
      window.removeEventListener("storage", sync);
    };
  }, []);

  const start = (days: 30 | 60) => {
    const next = startWird(days);
    writeState(next);
    setState(next);
  };

  if (!state) {
    return (
      <div
        className={cn(
          "rounded-3xl border border-border bg-card p-6 shadow-soft sm:p-8",
          className
        )}
      >
        <div className="mb-3 inline-flex items-center gap-2 rounded-full bg-primary/10 px-3 py-1 text-xs font-semibold text-primary">
          <BookOpen className="h-3.5 w-3.5" />
          وردك
        </div>
        <h2 className="mb-2 font-display text-2xl font-bold text-foreground">ابدأ ختمة</h2>
        <p className="mb-5 max-w-xl text-sm leading-relaxed text-muted-foreground">
          حدّد خطة، وعلّم موقفك كل ما تقرا، والموقع يقولك إنت واقف فين وفاضل كام والنهارده عليك قد إيه. كل
          حاجة بتتحفظ على جهازك، من غير حساب ولا بيانات.
        </p>
        <div className="flex flex-wrap gap-2">
          <Button onClick={() => start(30)} variant="emerald">
            ختمة في ٣٠ يوم
          </Button>
          <Button onClick={() => start(60)} variant="outline">
            ختمة في ٦٠ يوم
          </Button>
        </div>
      </div>
    );
  }

  const progress = wirdProgress(state);
  const position = state.position;
  const continueHref = position ? `/quran/${getSurahSlug(position.surahNumber, position.englishName)}#quran-ayah-${position.ayahNumberInSurah}` : "/quran";

  return (
    <div
      className={cn("rounded-3xl border border-border bg-card p-6 shadow-soft sm:p-8", className)}
      aria-labelledby="wird-heading"
    >
      <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
        <div className="inline-flex items-center gap-2 rounded-full bg-primary/10 px-3 py-1 text-xs font-semibold text-primary">
          <BookOpen className="h-3.5 w-3.5" />
          ختمة في {state.days === 30 ? "٣٠" : "٦٠"} يوم
        </div>
        <div className="text-xs text-muted-foreground">
          وردك اليومي {progress.dailyJuz === 1 ? "جزء" : "نصف جزء"}
        </div>
      </div>

      <h2 id="wird-heading" className="mb-1 font-display text-2xl font-bold text-foreground">
        وردك
      </h2>
      <p className="mb-4 text-sm text-muted-foreground">
        {position && progress.juz
          ? `أنت في الجزء ${toArabicNumerals(progress.juz)} من ٣٠ • سورة ${position.surahName} • الآية ${toArabicNumerals(position.ayahNumberInSurah)}`
          : "لسه ما علّمتش موقفك — افتح سورة واضغط على آية، وهتلاقي «علّم موقفي هنا»."}
      </p>

      <div
        className="mb-2 h-2.5 w-full overflow-hidden rounded-full bg-muted"
        role="progressbar"
        aria-valuemin={0}
        aria-valuemax={100}
        aria-valuenow={progress.percent}
        aria-label="نسبة ما قرأته من الختمة"
      >
        <div
          className="h-full rounded-full bg-gradient-emerald transition-[width] duration-500"
          style={{ width: `${Math.max(progress.percent, 1)}%` }}
        />
      </div>
      <p className="mb-5 text-xs text-muted-foreground">
        أتممت {toArabicNumerals(progress.percent)}% من الختمة • فاضل {toArabicNumerals(progress.remainingJuz)} جزء
      </p>

      <div className="flex flex-wrap items-center gap-2">
        <Button asChild variant="emerald">
          <Link to={continueHref}>
            كمّل من حيث وقفت
            <ArrowLeft className="h-4 w-4" />
          </Link>
        </Button>
        {position && (
          <Button variant="ghost" onClick={() => writeState(null)}>
            <RotateCcw className="h-4 w-4" />
            ابدأ ختمة جديدة
          </Button>
        )}
      </div>

      <p className="mt-4 flex items-start gap-1.5 text-xs text-muted-foreground">
        <Check className="mt-0.5 h-3.5 w-3.5 shrink-0 text-primary" />
        محفوظ على جهازك فقط، من غير حساب. لو مسحت بيانات المتصفح بيروح معاها.
      </p>
    </div>
  );
}
