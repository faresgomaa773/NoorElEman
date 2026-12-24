import { Check, Copy, Heart } from "lucide-react";
import { ShareCardButton } from "@/components/ShareCardButton";
import { Button } from "@/components/ui/button";
import { NIGHT_MODE_STYLES } from "@/hooks/useReadingSettings";
import { toArabicNumerals } from "@/lib/quranAndQuizUtils";
import { cn } from "@/lib/utils";
import type { HadithBookEntry } from "@/data/hadithData";

/**
 * كارت الحديث في قارئ الكتاب.
 *
 * مفصول من `pages/Hadith.tsx` (C6). مفيش حالة جواه: كل اللي بيتغيّر
 * (نسخ/مفضلة/وضع ليلي/ثيم/مقاس خط) بييجي props من الشاشة.
 */
export interface HadithCardProps {
  entry: HadithBookEntry;
  bookTitle: string;
  nightMode: boolean;
  cardStyle: string;
  fontClass: string;
  copied: boolean;
  bookmarked: boolean;
  onCopy: () => void;
  onToggleFavorite: () => void;
}

export function HadithCard({
  entry,
  bookTitle,
  nightMode,
  cardStyle,
  fontClass,
  copied,
  bookmarked,
  onCopy,
  onToggleFavorite,
}: HadithCardProps) {
  const fav = bookmarked;

  return (
<article
  className={cn(
    "min-w-0 rounded-2xl border p-5 sm:p-6 transition-smooth",
    nightMode
      ? NIGHT_MODE_STYLES.cardStyle
      : cn(
          cardStyle,
          "shadow-soft hover:shadow-medium hover:border-primary/30"
        )
  )}
>
  <div className="flex flex-wrap items-start justify-between gap-3 mb-4">
    <div className="min-w-0 flex-1 basis-40">
      <div className="flex flex-wrap items-center gap-2 mb-1">
        <span
          className={cn(
            "inline-flex h-8 min-w-8 px-2 items-center justify-center rounded-full text-xs font-bold shrink-0 tabular-nums",
            nightMode
              ? "bg-[#24362F] text-[#E5C158]"
              : "bg-primary/10 text-primary"
          )}
        >
          {toArabicNumerals(entry.hadithnumber)}
        </span>
        <h3
          className={cn(
            "font-display text-base sm:text-lg font-bold",
            nightMode ? "text-[#E5C158]" : "text-primary"
          )}
        >
          {entry.sectionTitle}
        </h3>
      </div>
      <div
        className={cn(
          "flex flex-wrap items-center gap-2 text-xs",
          nightMode ? "text-[#A7B8B0]" : "text-muted-foreground"
        )}
      >
        <span>{bookTitle}</span>
        <span aria-hidden="true">·</span>
        <span>حديث رقم {toArabicNumerals(entry.hadithnumber)}</span>
      </div>
    </div>

    <div className="flex flex-wrap items-center gap-1.5">
      <Button
        type="button"
        variant="ghost"
        size="sm"
        onClick={() => onCopy}
        aria-label="نسخ الحديث"
        className={cn(
          "h-11 gap-1 px-3 text-label whitespace-nowrap shrink-0",
          nightMode &&
            "text-[#A7B8B0] hover:text-[#EAE3D2] hover:bg-[#24362F]"
        )}
      >
        {copied ? (
          <Check className="h-3.5 w-3.5 text-emerald-500" />
        ) : (
          <Copy className="h-3.5 w-3.5" />
        )}
        <span>{copied ? "تم النسخ" : "نسخ"}</span>
      </Button>

      <ShareCardButton
        text={entry.text}
        reference={`${bookTitle} • حديث ${toArabicNumerals(entry.hadithnumber)}`}
        kind="hadith"
        className={nightMode ? "bg-[#15241F] border-[#263B33] text-[#EAE3D2] hover:bg-[#24362F]" : undefined}
      />

      <Button
        type="button"
        variant="outline"
        size="sm"
        onClick={() => onToggleFavorite}
        aria-pressed={fav}
        aria-label={fav ? "إزالة من المفضلة" : "إضافة إلى المفضلة"}
        className={cn(
          "h-11 gap-1.5 whitespace-nowrap shrink-0 text-label",
          fav
            ? "border-rose-300 bg-rose-50 text-rose-600 hover:bg-rose-100"
            : nightMode &&
                "bg-[#15241F] border-[#263B33] text-[#EAE3D2] hover:bg-[#24362F]"
        )}
      >
        <Heart className={cn("h-3.5 w-3.5", fav && "fill-current")} />
        <span>{fav ? "في مفضلتك" : "حفظ في المفضلة"}</span>
      </Button>
    </div>
  </div>

  <p
    className={cn(
      "font-quran leading-loose mb-4",
      fontClass,
      nightMode ? "text-[#EAE3D2]" : "text-foreground"
    )}
  >
    {entry.text}
  </p>

  <div
    className={cn(
      "flex flex-wrap items-center justify-between gap-2 text-xs border-t pt-3",
      nightMode
        ? "border-[#263B33] text-[#8FA39A]"
        : "border-border text-muted-foreground"
    )}
  >
    <span>
      المصدر: {bookTitle} • {entry.sectionTitle}
    </span>
    <span
      className={cn(
        "font-semibold",
        nightMode
          ? "text-emerald-400"
          : "text-emerald-700 dark:text-emerald-400"
      )}
    >
      الدرجة: {entry.grade}
    </span>
  </div>
</article>
  );
}
