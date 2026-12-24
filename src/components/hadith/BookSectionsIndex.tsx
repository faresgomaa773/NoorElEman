import { ChevronDown, ChevronUp, ListFilter, Search, X } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { toArabicNumerals } from "@/lib/quranAndQuizUtils";
import { cn } from "@/lib/utils";
import type { HadithBookSection } from "@/data/hadithData";

/**
 * فهرس أبواب الكتاب في قارئ الحديث: بحث الأبواب وشرايح الاختيار.
 *
 * مفصول من `pages/Hadith.tsx` (C6). مفيش حالة جواه: الاختيار والبحث
 * والطي بيتحكموا من الشاشة عن طريق props.
 */
export interface BookSectionsIndexProps {
  bookTitle: string;
  nightMode: boolean;
  sectionsCount: number;
  hadithsCount: number;
  displayedSections: HadithBookSection[];
  filteredSectionsCount: number;
  chapterSearchQuery: string;
  onChapterSearchChange: (value: string) => void;
  activeSectionNumber: number | "all";
  onSelectSection: (section: number | "all") => void;
  showAllChapters: boolean;
  onToggleShowAll: () => void;
}

export function BookSectionsIndex({
  bookTitle,
  nightMode,
  sectionsCount,
  hadithsCount,
  displayedSections,
  filteredSectionsCount,
  chapterSearchQuery,
  onChapterSearchChange,
  activeSectionNumber,
  onSelectSection,
  showAllChapters,
  onToggleShowAll,
}: BookSectionsIndexProps) {
  return (
              <div
                data-testid="book-sections-index"
                className={cn(
                  "rounded-2xl border p-4 sm:p-5",
                  nightMode
                    ? "bg-[#14251F] border-[#2C473D]"
                    : "bg-card border-border shadow-soft"
                )}
              >
                <div className="flex flex-wrap items-center justify-between gap-3 mb-3">
                  <div className="flex items-center gap-2">
                    <ListFilter className="h-4 w-4 text-primary" />
                    <h3 className="font-display text-base sm:text-lg font-bold">
                      فهرس كتب وأبواب {bookTitle} (
                      {toArabicNumerals(sectionsCount)} كتاباً)
                    </h3>
                  </div>

                  <div className="relative w-full sm:w-64">
                    <Search className="absolute right-3 top-1/2 -translate-y-1/2 h-3.5 w-3.5 text-muted-foreground pointer-events-none" />
                    <Input
                      value={chapterSearchQuery}
                      onChange={(e) => onChapterSearchChange(e.target.value)}
                      placeholder="ابحث في الأبواب..."
                      aria-label="ابحث في أبواب الكتاب"
                      className={cn(
                        "h-11 rounded-xl pr-10 pl-9 text-label",
                        nightMode &&
                          "bg-[#15241F] border-[#263B33] text-[#EAE3D2] placeholder:text-[#8FA39A]"
                      )}
                    />
                    {chapterSearchQuery && (
                      <button
                        type="button"
                        onClick={() => onChapterSearchChange("")}
                        aria-label="مسح بحث الأبواب"
                        className="absolute left-2.5 top-1/2 -translate-y-1/2 text-muted-foreground hover:text-foreground"
                      >
                        <X className="h-3.5 w-3.5" />
                      </button>
                    )}
                  </div>
                </div>

                <div className="flex flex-wrap gap-2">
                  <button
                    type="button"
                    onClick={() => {
                      onSelectSection("all");
                    }}
                    className={cn(
                      "inline-flex min-h-11 items-center gap-1.5 px-3.5 py-2 rounded-xl text-xs font-medium transition-smooth",
                      activeSectionNumber === "all"
                        ? "bg-primary text-primary-foreground shadow-soft"
                        : nightMode
                          ? "bg-[#15241F] text-[#EAE3D2] border border-[#263B33] hover:bg-[#1E332C]"
                          : "bg-muted text-foreground hover:bg-muted/70"
                    )}
                  >
                    <span>جميع أحاديث الكتاب كاملاً</span>
                    <span
                      aria-hidden="true"
                      className={cn(
                        "rounded-full px-1.5 py-0.5 text-caption font-bold tabular-nums",
                        activeSectionNumber === "all"
                          ? "bg-panel text-panel-foreground"
                          : "bg-background/80 text-muted-foreground"
                      )}
                    >
                      {toArabicNumerals(hadithsCount)}
                    </span>
                  </button>

                  {displayedSections.map((sec) => {
                    const isActive = activeSectionNumber === sec.number;
                    return (
                      <button
                        key={sec.id}
                        type="button"
                        onClick={() => {
                          onSelectSection(sec.number);
                        }}
                        className={cn(
                          "inline-flex min-h-11 items-center gap-1.5 px-3 py-2 rounded-xl text-xs font-medium transition-smooth text-right",
                          isActive
                            ? "bg-primary text-primary-foreground shadow-soft"
                            : nightMode
                              ? "bg-[#15241F] text-[#EAE3D2] border border-[#263B33] hover:bg-[#1E332C]"
                              : "bg-muted text-foreground hover:bg-muted/70"
                        )}
                      >
                        <span className="opacity-75 tabular-nums">
                          {toArabicNumerals(sec.number)}.
                        </span>
                        <span>{sec.title}</span>
                        {sec.count > 0 && (
                          <span
                            aria-hidden="true"
                            className={cn(
                              "rounded-full px-1.5 py-0.5 text-caption font-bold tabular-nums",
                              isActive
                                ? "bg-panel text-panel-foreground"
                                : "bg-background/80 text-muted-foreground"
                            )}
                          >
                            {toArabicNumerals(sec.count)}
                          </span>
                        )}
                      </button>
                    );
                  })}
                </div>

                {filteredSectionsCount > 16 && !chapterSearchQuery.trim() && (
                  <div className="mt-3 text-center">
                    <Button
                      type="button"
                      variant="ghost"
                      size="sm"
                      onClick={() => onToggleShowAll()}
                      className="text-xs gap-1.5"
                    >
                      {showAllChapters ? (
                        <>
                          <ChevronUp className="h-3.5 w-3.5" />
                          <span>طيّ قائمة الأبواب</span>
                        </>
                      ) : (
                        <>
                          <ChevronDown className="h-3.5 w-3.5" />
                          <span>
                            عرض جميع الأبواب ({toArabicNumerals(filteredSectionsCount)} كتاباً)
                          </span>
                        </>
                      )}
                    </Button>
                  </div>
                )}
              </div>
  );
}
