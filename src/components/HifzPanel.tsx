import { useEffect, useState } from "react";
import { AnimatePresence, motion } from "framer-motion";
import { Eye, ListPlus, RotateCcw, X } from "lucide-react";
import { Button } from "@/components/ui/button";
import { DURATION, EASE } from "@/lib/motion";
import { cn } from "@/lib/utils";
import { toArabicNumerals } from "@/lib/quranAndQuizUtils";
import {
  addHifzItem,
  HIDE_LEVELS,
  hideWords,
  loadHifzList,
  saveHifzList,
  splitWords,
  type HideLevel,
} from "@/lib/hifz";

interface Props {
  text: string;
  surahNumber: number;
  surahName: string;
  englishName: string;
  ayahNumberInSurah: number;
  onClose: () => void;
}

/**
 * وضع الحفظ لآية واحدة: تكرار، وإخفاء تدريجي للكلمات، و«اختبرني».
 * مش بيقيّم التلاوة بالصوت ومش بيدي درجات — أدوات حفظ فقط.
 */
export function HifzPanel({ text, surahNumber, surahName, englishName, ayahNumberInSurah, onClose }: Props) {
  const [level, setLevel] = useState<HideLevel>(0);
  const [repeats, setRepeats] = useState(0);
  const [added, setAdded] = useState(false);

  useEffect(() => {
    const onKey = (event: KeyboardEvent) => {
      if (event.key === "Escape") onClose();
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [onClose]);

  const words = hideWords(splitWords(text), level);

  const addToReview = () => {
    const next = addHifzItem(loadHifzList(), {
      surahNumber,
      surahName,
      englishName,
      ayahNumberInSurah,
      text: text.trim(),
    });
    saveHifzList(next);
    setAdded(true);
  };

  return (
    <AnimatePresence>
      <motion.div
        initial={{ opacity: 0 }}
        animate={{ opacity: 1 }}
        exit={{ opacity: 0 }}
        transition={{ duration: DURATION.base, ease: EASE.standard }}
        className="fixed inset-0 z-50 flex flex-col bg-background"
        role="dialog"
        aria-modal="true"
        aria-label={`وضع الحفظ: سورة ${surahName} الآية ${toArabicNumerals(ayahNumberInSurah)}`}
      >
        <header className="flex items-center justify-between border-b border-border px-4 py-3">
          <div>
            <p className="text-xs text-muted-foreground">
              سورة {surahName} • الآية {toArabicNumerals(ayahNumberInSurah)}
            </p>
            <h2 className="font-display text-lg font-bold text-foreground">وضع الحفظ</h2>
          </div>
          <Button variant="ghost" size="icon" onClick={onClose} aria-label="إغلاق وضع الحفظ">
            <X className="h-5 w-5" />
          </Button>
        </header>

        <div className="flex flex-1 items-center justify-center overflow-y-auto px-5 py-8">
          <p
            className="text-center font-quran text-3xl leading-[2.4] text-foreground"
            data-testid="hifz-text"
          >
            {words.map((word, index) =>
              word.hidden ? (
                <span
                  key={index}
                  className="mx-1 inline-block min-w-[2.5ch] rounded bg-muted align-middle text-transparent select-none"
                  aria-label="كلمة مخفية"
                >
                  ــــ
                </span>
              ) : (
                <span key={index}>{word.text} </span>
              )
            )}
          </p>
        </div>

        <div className="border-t border-border px-4 py-4">
          <div className="mb-3 flex items-center gap-2 overflow-x-auto">
            <span className="shrink-0 text-xs text-muted-foreground">الإخفاء:</span>
            {HIDE_LEVELS.map((value) => (
              <button
                key={value}
                type="button"
                onClick={() => setLevel(value)}
                aria-pressed={level === value}
                className={cn(
                  "inline-flex min-h-11 shrink-0 items-center rounded-full px-3 text-xs font-semibold transition-colors",
                  level === value
                    ? "bg-primary text-primary-foreground"
                    : "bg-muted text-muted-foreground hover:text-foreground"
                )}
              >
                {value === 0 ? "كامل" : value === 100 ? "اختبرني" : `${value}%`}
              </button>
            ))}
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <Button variant="outline" onClick={() => setRepeats((n) => n + 1)}>
              <RotateCcw className="h-4 w-4" />
              قرأتها مرة ({toArabicNumerals(repeats)})
            </Button>
            <Button variant="ghost" onClick={() => { setRepeats(0); setLevel(0); }}>
              <Eye className="h-4 w-4" />
              من الأول
            </Button>
            <Button variant={added ? "ghost" : "emerald"} onClick={addToReview} disabled={added}>
              <ListPlus className="h-4 w-4" />
              {added ? "في قائمة المراجعة" : "أضف للمراجعة"}
            </Button>
          </div>
          <p className="mt-3 text-xs text-muted-foreground">
            الإخفاء بيبدأ من آخر الآية. «اختبرني» بيخفي كل الكلمات، والعدّاد عدّادك إنت مش نتيجة.
          </p>
        </div>
      </motion.div>
    </AnimatePresence>
  );
}
