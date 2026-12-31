import { getSurahSlug } from "@/lib/site";
import { NIGHT_MODE_STYLES } from "@/hooks/useReadingSettings";
import { toArabicNumerals } from "@/lib/quranAndQuizUtils";
import { cn } from "@/lib/utils";
import type { Surah } from "@/lib/quranTypes";

/**
 * كارت السورة في فهرس القرآن: الميدالية الثمانية ورقم السورة وعدد آياتها.
 *
 * مفصول من `pages/Quran.tsx` (C6). الضغط بييجي من الشاشة عن طريق `onOpen`.
 */
export interface SurahCardProps {
  surah: Surah;
  nightMode: boolean;
  activeTheme: { id: string; cardStyle: string };
  onOpen: () => void;
}

export function SurahCard({ surah, nightMode, activeTheme, onOpen }: SurahCardProps) {
  return (
              <a
                href={`/quran/${getSurahSlug(surah.number,surah.englishName)}`}
                onClick={event => {
                  if (event.metaKey || event.shiftKey || event.altKey || event.ctrlKey || event.button !== 0) return;
                  event.preventDefault();
                  onOpen();
                }}
                className={cn(
                  "group relative flex items-center gap-4 border-2 rounded-xl p-4 text-right transition-smooth overflow-hidden",
                  nightMode
                    ? "bg-[#15201C] border-[#283932] hover:border-[#E5C158]/60 text-[#EAE3D2]"
                    : activeTheme.id !== "default"
                      ? cn(activeTheme.cardStyle, "hover:border-[#B8892E]/60 shadow-soft")
                      : "bg-[#FBF6EA] border-[#C8A24A]/40 hover:border-[#B8892E] shadow-soft hover:shadow-medium text-[#1F1A14]"
                )}
              >
                {/* Ornate 8-Pointed Rub el Hizb Surah Number Medallion */}
                <div className="relative flex h-12 w-12 items-center justify-center shrink-0">
                  <svg
                    className={cn(
                      "absolute inset-0 w-full h-full transition-transform duration-300 group-hover:rotate-12",
                      nightMode ? "text-[#E5C158]" : "text-[#B68A2E]"
                    )}
                    viewBox="0 0 44 44"
                    fill="none"
                  >
                    <rect
                      x="8"
                      y="8"
                      width="28"
                      height="28"
                      rx="2"
                      fill="currentColor"
                      fillOpacity="0.14"
                      stroke="currentColor"
                      strokeWidth="1.4"
                    />
                    <rect
                      x="8"
                      y="8"
                      width="28"
                      height="28"
                      rx="2"
                      transform="rotate(45 22 22)"
                      fill="currentColor"
                      fillOpacity="0.14"
                      stroke="currentColor"
                      strokeWidth="1.4"
                    />
                  </svg>
                  <span
                    className={cn(
                      "relative font-display font-bold text-sm tabular-nums",
                      nightMode ? "text-[#F3D478]" : "text-[#5C3E09]"
                    )}
                  >
                    {toArabicNumerals(surah.number)}
                  </span>
                </div>
                <div className="flex-1 min-w-0">
                  <h3
                    className={cn(
                      "font-quran text-xl transition-smooth truncate",
                      nightMode
                        ? "text-[#EAE3D2] group-hover:text-[#F3D478]"
                        : "text-[#2B1E08] group-hover:text-primary"
                    )}
                  >
                    {surah.name}
                  </h3>
                  <p className={cn("text-xs", nightMode ? NIGHT_MODE_STYLES.mutedText : "text-[#6E531D]")}>
                    {toArabicNumerals(surah.numberOfAyahs)} آية • {surah.revelationType === "Meccan" ? "مكية" : "مدنية"}
                  </p>
                </div>
              </a>
  );
}
