/**
 * Share cards: a verse or a hadith rendered as an image, so it can be sent on
 * WhatsApp as something that looks like the site rather than a bare string.
 *
 * Everything is drawn on a canvas — no image assets, no extra library. The card
 * is 1080x1350 (4:5), which is what messaging apps and social feeds show
 * without cropping.
 */
import { DURATION } from "./motion";

export interface ShareCardInput {
  text: string;
  reference: string;
  kind: "ayah" | "hadith";
}

const CARD = { width: 1080, height: 1350 } as const;

/** Greedy word wrap against a measuring function, so it can be tested alone. */
export function wrapText(
  text: string,
  maxWidth: number,
  measure: (candidate: string) => number
): string[] {
  const words = text.replace(/\s+/g, " ").trim().split(" ");
  const lines: string[] = [];
  let current = "";

  for (const word of words) {
    const candidate = current ? `${current} ${word}` : word;
    if (measure(candidate) <= maxWidth || !current) {
      current = candidate;
    } else {
      lines.push(current);
      current = word;
    }
  }
  if (current) lines.push(current);
  return lines;
}

const loadFont = async (spec: string) => {
  try {
    await document.fonts.load(spec);
  } catch {
    // The canvas falls back to the family list below.
  }
};

/** Font sizes tried in order, largest first. Short verses get the big type. */
const BODY_SIZES = [148, 132, 120, 104, 88, 72, 60, 48, 40, 32];

const LAYOUT = {
  top: 170,
  /** Where the footer's name line starts, so the block is centred above it. */
  footerTop: 1208,
  gapBeforeFooter: 60,
  maxWidth: 860,
  gapBeforeReference: 64,
  ruleHeight: 46,
} as const;

export interface ShareCardLayout {
  fontSize: number;
  lines: string[];
  lineHeight: number;
  referenceSize: number;
  blockHeight: number;
  startY: number;
}

/**
 * Picks the largest type that fits, then centres the whole block (text plus
 * reference) in the area between the top margin and the footer, so a short ayah
 * fills the card instead of floating in the middle of it.
 */
export function layoutShareCard(params: {
  text: string;
  measure: (text: string, fontSize: number) => number;
  availableHeight?: number;
}): ShareCardLayout {
  const available =
    params.availableHeight ??
    LAYOUT.footerTop - LAYOUT.gapBeforeFooter - LAYOUT.top;

  let chosen: ShareCardLayout | null = null;

  for (const fontSize of BODY_SIZES) {
    const lines = wrapText(params.text, LAYOUT.maxWidth, (candidate) =>
      params.measure(candidate, fontSize)
    );
    const lineHeight = Math.round(fontSize * 1.7);
    const referenceSize = Math.min(46, Math.max(30, Math.round(fontSize * 0.5)));
    const blockHeight =
      lines.length * lineHeight + LAYOUT.gapBeforeReference + LAYOUT.ruleHeight + referenceSize * 1.4;

    if (blockHeight <= available || fontSize === BODY_SIZES[BODY_SIZES.length - 1]) {
      chosen = {
        fontSize,
        lines,
        lineHeight,
        referenceSize,
        blockHeight,
        // Centred in the space between the frame and the footer, so the gap
        // above the text and below the reference is the same at any length.
        startY: LAYOUT.top + Math.max(0, (available - blockHeight) / 2),
      };
      break;
    }
  }

  return chosen!;
}

export async function renderShareCard({ text, reference, kind }: ShareCardInput): Promise<Blob> {
  await loadFont("400 58px Amiri");
  await loadFont('600 36px Fustat');

  const canvas = document.createElement("canvas");
  canvas.width = CARD.width;
  canvas.height = CARD.height;
  const ctx = canvas.getContext("2d");
  if (!ctx) throw new Error("canvas unavailable");

  // Background: the emerald gradient, with a gold hairline frame.
  const bg = ctx.createLinearGradient(0, 0, CARD.width, CARD.height);
  bg.addColorStop(0, "#1E4B38");
  bg.addColorStop(1, "#2D6A4F");
  ctx.fillStyle = bg;
  ctx.fillRect(0, 0, CARD.width, CARD.height);

  ctx.strokeStyle = "rgba(229, 193, 88, 0.5)";
  ctx.lineWidth = 3;
  ctx.strokeRect(44, 44, CARD.width - 88, CARD.height - 88);

  ctx.direction = "rtl";
  ctx.textAlign = "center";

  const layout = layoutShareCard({
    text,
    measure: (candidate, fontSize) => {
      ctx.font = `400 ${fontSize}px Amiri, "Noto Naskh Arabic", serif`;
      return ctx.measureText(candidate).width;
    },
  });

  // Body: the verse between ornamental brackets, in the largest size that fits.
  ctx.font = `400 ${layout.fontSize}px Amiri, "Noto Naskh Arabic", serif`;
  ctx.fillStyle = "#F6F1E4";
  ctx.textBaseline = "alphabetic";

  const baselineOffset = Math.round(layout.fontSize * 1.05);
  layout.lines.forEach((line, index) => {
    const isFirst = index === 0;
    const isLast = index === layout.lines.length - 1;
    const decorated = `${isFirst ? "﴿ " : ""}${line}${isLast ? " ﴾" : ""}`;
    ctx.fillText(decorated, CARD.width / 2, layout.startY + baselineOffset + index * layout.lineHeight);
  });

  // Reference: a short gold rule, then the surah and ayah in gold.
  const ruleY = layout.startY + layout.lines.length * layout.lineHeight + LAYOUT.gapBeforeReference;
  ctx.strokeStyle = "rgba(229, 193, 88, 0.6)";
  ctx.lineWidth = 3;
  ctx.beginPath();
  ctx.moveTo(CARD.width / 2 - 48, ruleY);
  ctx.lineTo(CARD.width / 2 + 48, ruleY);
  ctx.stroke();

  ctx.font = `600 ${layout.referenceSize}px Fustat, "Noto Naskh Arabic", sans-serif`;
  ctx.fillStyle = "#E5C158";
  ctx.fillText(reference, CARD.width / 2, ruleY + 20 + layout.referenceSize);

  // Footer: site name over the domain, clearly quieter than the verse.
  ctx.font = '600 34px Fustat, "Noto Naskh Arabic", sans-serif';
  ctx.fillStyle = "#F6F1E4";
  ctx.fillText(kind === "ayah" ? "نور الإيمان" : "نور الإيمان — كتب الحديث", CARD.width / 2, LAYOUT.footerTop + 34);

  ctx.font = '400 25px Fustat, "Noto Naskh Arabic", sans-serif';
  ctx.fillStyle = "rgba(246, 241, 228, 0.66)";
  ctx.fillText("nooreleman.site", CARD.width / 2, CARD.height - 66);

  return new Promise<Blob>((resolve, reject) => {
    canvas.toBlob((blob) => (blob ? resolve(blob) : reject(new Error("could not render the card"))), "image/png");
  });
}

/** Share the card through the OS sheet, or download it when sharing is unavailable. */
export async function shareOrDownload(blob: Blob, filename: string): Promise<"shared" | "downloaded"> {
  const file = new File([blob], filename, { type: "image/png" });
  const nav = navigator as Navigator & { canShare?: (data: ShareData) => boolean };

  if (nav.canShare?.({ files: [file] }) && nav.share) {
    try {
      await nav.share({ files: [file], title: "نور الإيمان" });
      return "shared";
    } catch (error) {
      if ((error as DOMException)?.name === "AbortError") return "shared";
    }
  }

  const url = URL.createObjectURL(blob);
  const link = document.createElement("a");
  link.href = url;
  link.download = filename;
  link.click();
  window.setTimeout(() => URL.revokeObjectURL(url), DURATION.move * 1000);
  return "downloaded";
}
