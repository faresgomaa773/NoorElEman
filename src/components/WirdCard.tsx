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

/** شريط الأجزاء الثلاثين: عرض بصري للخطة، مش بيانات جديدة. */
function JuzStrip({ done, total }: { done: number; total: number }) {
  return (
    <div className="flex gap-[3px]" aria-hidden="true">
      {Array.from({ length: total }, (_, i) => (
        <span
          key={i}
          className={cn(
            "h-1.5 flex-1 rounded-full",
            i < done ? "bg-primary" : "bg-surface-sunken"
          )}
        />
      ))}
    </div>
  );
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
      <article
        className={cn(
          "relative flex h-full flex-col overflow-hidden rounded-[1.5rem] border border-border bg-surface p-4 shadow-e1 md:p-5",
          className
        )}
      >
        <span
          aria-hidden="true"
          className="absolute inset-x-0 top-0 h-px bg-gradient-to-l from-transparent via-gold-500/70 to-transparent"
        />
        <div className="mb-2 flex items-center gap-2">
          <span className="flex h-9 w-9 items-center justify-center rounded-xl bg-brand-50 text-primary ring-1 ring-inset ring-primary/15">
            <BookOpen className="h-4 w-4" aria-hidden="true" />
          </span>
          <span className="eyebrow">وردك</span>
        </div>

        <h2 className="mb-1.5 font-display text-xl font-bold text-ink">ابدأ ختمة</h2>
        <p className="mb-4 text-[13px] leading-relaxed text-muted-foreground">
          حدّد خطة، وعلّم موقفك كل ما تقرا، والموقع يقولك إنت واقف فين وفاضل كام والنهارده عليك قد إيه. كل
          حاجة بتتحفظ على جهازك، من غير حساب ولا بيانات.
        </p>

        <div className="mb-4 rounded-xl bg-surface-muted p-3 ring-1 ring-inset ring-white/70">
          <div className="mb-2 flex items-center justify-between text-caption text-muted-foreground">
            <span>ختمة في ٣٠ يوم</span>
            <span className="tabular-numbers">جزء كل يوم</span>
          </div>
          <JuzStrip done={0} total={30} />
        </div>

        <div className="mt-auto flex flex-wrap gap-2">
          <Button onClick={() => start(30)} variant="emerald" className="min-h-11 flex-1">
            ختمة في ٣٠ يوم
          </Button>
          <Button onClick={() => start(60)} variant="outline" className="min-h-11 flex-1">
            ختمة في ٦٠ يوم
          </Button>
        </div>
      </article>
    );
  }

  const progress = wirdProgress(state);
  const position = state.position;
  const continueHref = position ? `/quran/${getSurahSlug(position.surahNumber, position.englishName)}#quran-ayah-${position.ayahNumberInSurah}` : "/quran";
  const juzDone = Math.max(0, 30 - progress.remainingJuz);

  return (
    <article
      className={cn(
        "relative flex h-full flex-col overflow-hidden rounded-[1.5rem] border border-border bg-surface p-4 shadow-e1 md:p-5",
        className
      )}
      aria-labelledby="wird-heading"
    >
      <span
        aria-hidden="true"
        className="absolute inset-x-0 top-0 h-px bg-gradient-to-l from-transparent via-gold-500/70 to-transparent"
      />

      <div className="mb-3 flex flex-wrap items-center justify-between gap-2">
        <div className="flex items-center gap-2">
          <span className="flex h-9 w-9 items-center justify-center rounded-xl bg-brand-50 text-primary ring-1 ring-inset ring-primary/15">
            <BookOpen className="h-4 w-4" aria-hidden="true" />
          </span>
          <span className="eyebrow">وردك</span>
        </div>
        <div className="flex items-center gap-1.5">
          <span className="rounded-full bg-brand-50 px-2.5 py-1 text-caption font-semibold text-primary ring-1 ring-inset ring-primary/15">
            ختمة في {state.days === 30 ? "٣٠" : "٦٠"} يوم
          </span>
          <span className="rounded-full bg-surface-muted px-2.5 py-1 text-caption text-ink-soft">
            وردك اليومي {progress.dailyJuz === 1 ? "جزء" : "نصف جزء"}
          </span>
        </div>
      </div>

      <h2 id="wird-heading" className="mb-2 font-display text-xl font-bold text-ink">
        وردك
      </h2>

      <div className="mb-3 flex items-end justify-between gap-3">
        <p className="mb-0 flex items-baseline gap-1.5">
          <span className="font-display text-4xl font-bold leading-none text-primary tabular-numbers">
            {toArabicNumerals(progress.percent)}
          </span>
          <span className="text-xs font-semibold text-muted-foreground">% من الختمة</span>
        </p>
        <p className="mb-0 text-caption text-muted-foreground">
          فاضل <span className="font-semibold text-ink-soft tabular-numbers">{toArabicNumerals(progress.remainingJuz)}</span> جزء
        </p>
      </div>

      <div
        className="relative mb-3 h-2.5 w-full overflow-hidden rounded-full bg-surface-sunken"
        role="progressbar"
        aria-valuemin={0}
        aria-valuemax={100}
        aria-valuenow={progress.percent}
        aria-label="نسبة ما قرأته من الختمة"
      >
        <div
          className="h-full rounded-full bg-gradient-emerald transition-[width] duration-500 ease-standard"
          style={{ width: `${Math.max(progress.percent, 1)}%` }}
        />
      </div>

      <JuzStrip done={juzDone} total={30} />

      <p className="mb-4 mt-3 text-[13px] leading-relaxed text-muted-foreground">
        {position && progress.juz
          ? `أنت في الجزء ${toArabicNumerals(progress.juz)} من ٣٠ • سورة ${position.surahName} • الآية ${toArabicNumerals(position.ayahNumberInSurah)}`
          : "لسه ما علّمتش موقفك — افتح سورة واضغط على آية، وهتلاقي «علّم موقفي هنا»."}
      </p>

      <div className="mt-auto flex flex-wrap items-center gap-2">
        <Button asChild variant="emerald" className="min-h-11">
          <Link to={continueHref}>
            كمّل من حيث وقفت
            <ArrowLeft className="h-4 w-4" aria-hidden="true" />
          </Link>
        </Button>
        {position && (
          <Button variant="ghost" onClick={() => writeState(null)} className="min-h-11 text-muted-foreground">
            <RotateCcw className="h-4 w-4" aria-hidden="true" />
            ابدأ ختمة جديدة
          </Button>
        )}
      </div>

      <p className="mb-0 mt-3 flex items-start gap-1.5 text-caption leading-relaxed text-muted-foreground">
        <Check className="mt-0.5 h-3 w-3 shrink-0 text-primary" aria-hidden="true" />
        محفوظ على جهازك فقط، من غير حساب. لو مسحت بيانات المتصفح بيروح معاها.
      </p>
    </article>
  );
}
