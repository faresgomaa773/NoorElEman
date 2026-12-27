import { Play, Pause, SkipBack, SkipForward, X, BookOpen } from "lucide-react";
import { Button } from "@/components/ui/button";
import { useQuranAudio } from "@/contexts/QuranAudioContext";

export function MiniPlayer() {
  const { current, playing, toggle, next, prev, stop } = useQuranAudio();

  if (!current) return null;
  return (
    <div role="region" aria-label="مشغل التلاوة" className="audio-player fixed bottom-4 inset-x-2 sm:inset-x-auto sm:right-4 sm:left-auto z-[55] sm:max-w-md">
      <div className="rounded-2xl bg-card/95 backdrop-blur-xl border border-border shadow-glow p-2 flex flex-wrap items-center gap-2">
        <div className="hidden sm:flex h-11 w-11 items-center justify-center rounded-xl bg-gradient-emerald shrink-0">
          <BookOpen className="h-5 w-5 text-panel-foreground" />
        </div>
        <div className="flex-1 min-w-[80px]">
          <p className="font-display font-bold text-sm text-foreground truncate">سورة {current.surahName}</p>
          <p className="text-xs text-muted-foreground truncate">
            {current.playlist.length > 1
              ? `${current.reciterName} • آية ${current.ayahIndex + 1}/${current.totalAyahs}`
              : `${current.reciterName} • تلاوة السورة كاملة`}
          </p>
        </div>
        <div className="flex items-center gap-1 shrink-0">
          <Button size="icon" variant="ghost" className="size-[44px]" onClick={prev} aria-label="السابق">
            <SkipForward className="h-4 w-4" />
          </Button>
          <Button size="icon" variant="emerald" className="size-[44px]" onClick={toggle} aria-label={playing ? "إيقاف" : "تشغيل"}>
            {playing ? <Pause className="h-4 w-4" /> : <Play className="h-4 w-4" />}
          </Button>
          <Button size="icon" variant="ghost" className="size-[44px]" onClick={next} aria-label="التالي">
            <SkipBack className="h-4 w-4" />
          </Button>
          <Button size="icon" variant="ghost" className="size-[44px]" onClick={stop} aria-label="إغلاق">
            <X className="h-4 w-4" />
          </Button>
        </div>
      </div>
    </div>
  );
}
