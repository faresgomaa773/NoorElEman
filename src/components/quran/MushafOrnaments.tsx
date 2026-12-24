import { toArabicNumerals } from "@/lib/quranAndQuizUtils";
import { cn } from "@/lib/utils";

/**
 * زخارف صفحة المصحف: زاوية الصفحة وميدالية رقم الآية.
 *
 * مفصولة من `pages/Quran.tsx` (C6) — نفس الكود منقول زي ما هو، ومفيش حالة
 * ولا بيانات جواها.
 */

export function MushafCornerOrnament({ className }: { className?: string }) {
  return (
    <svg
      viewBox="0 0 48 48"
      fill="none"
      aria-hidden="true"
      className={cn("w-8 h-8 sm:w-10 sm:h-10 pointer-events-none select-none", className)}
    >
      <path
        d="M2 2 H34 L28 8 H10 V26 L4 32 V2 Z"
        fill="currentColor"
        fillOpacity="0.22"
      />
      <path
        d="M2 2 H36 M2 2 V36 M7 7 H26 M7 7 V26"
        stroke="currentColor"
        strokeWidth="1.6"
        strokeLinecap="round"
      />
      <circle cx="13" cy="13" r="3" fill="currentColor" fillOpacity="0.45" />
      <path d="M2 2 L16 16" stroke="currentColor" strokeWidth="1.1" strokeOpacity="0.6" />
    </svg>
  );
}

export function MushafAyahMedallion({
  number,
  nightMode,
}: {
  number: number;
  nightMode: boolean;
}) {
  return (
    <span
      data-testid={`ayah-marker-${number}`}
      className="relative inline-flex items-center justify-center w-9 h-9 sm:w-10 sm:h-10 mx-1.5 align-middle select-none"
    >
      <svg
        viewBox="0 0 44 44"
        fill="none"
        aria-hidden="true"
        className={cn(
          "absolute inset-0 w-full h-full",
          nightMode ? "text-[#C8A24A]" : "text-[#B68A2E]"
        )}
      >
        {/* Outer 8-pointed Rub el Hizb star */}
        <rect
          x="8"
          y="8"
          width="28"
          height="28"
          rx="2"
          fill="currentColor"
          fillOpacity="0.12"
          stroke="currentColor"
          strokeWidth="1.5"
        />
        <rect
          x="8"
          y="8"
          width="28"
          height="28"
          rx="2"
          transform="rotate(45 22 22)"
          fill="currentColor"
          fillOpacity="0.12"
          stroke="currentColor"
          strokeWidth="1.5"
        />
        {/* Inner medallion ring */}
        <circle
          cx="22"
          cy="22"
          r="11.5"
          fill={nightMode ? "#15201C" : "#FFFDF7"}
          stroke="currentColor"
          strokeWidth="1.4"
        />
      </svg>
      <span
        className={cn(
          "relative z-10 font-display text-xs sm:text-sm font-bold leading-none pt-0.5",
          nightMode ? "text-[#E5C158]" : "text-[#6E4B0C]"
        )}
      >
        {toArabicNumerals(number)}
      </span>
    </span>
  );
}
