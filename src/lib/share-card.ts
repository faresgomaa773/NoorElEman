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

export async function renderShareCard({ text, reference, kind }: ShareCardInput): Promise<Blob> {
  await loadFont("400 58px Amiri");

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

  ctx.strokeStyle = "rgba(229, 193, 88, 0.55)";
  ctx.lineWidth = 3;
  ctx.strokeRect(46, 46, CARD.width - 92, CARD.height - 92);

  ctx.direction = "rtl";
  ctx.textAlign = "center";

  // Body text: Amiri, cream, wrapped to the inner width.
  const fontSize = text.length > 320 ? 44 : text.length > 160 ? 50 : 58;
  const bodyFont = `400 ${fontSize}px Amiri, "Noto Naskh Arabic", serif`;
  ctx.font = bodyFont;
  ctx.fillStyle = "#F6F1E4";
  const maxWidth = CARD.width - 200;
  const lines = wrapText(text, maxWidth, (candidate) => ctx.measureText(candidate).width);

  const lineHeight = Math.round(fontSize * 1.85);
  const blockHeight = lines.length * lineHeight;
  const startY = Math.max(220, (CARD.height - blockHeight) / 2 - 40);

  lines.forEach((line, index) => {
    ctx.fillText(line, CARD.width / 2, startY + index * lineHeight);
  });

  // Reference under the text.
  const refY = Math.min(startY + blockHeight + 70, CARD.height - 220);
  ctx.font = '600 34px Fustat, "Noto Naskh Arabic", sans-serif';
  ctx.fillStyle = "#E5C158";
  ctx.fillText(reference, CARD.width / 2, refY);

  // Footer: a gold rule, the site name, and the domain.
  ctx.strokeStyle = "rgba(229, 193, 88, 0.45)";
  ctx.lineWidth = 2;
  ctx.beginPath();
  ctx.moveTo(CARD.width / 2 - 60, CARD.height - 150);
  ctx.lineTo(CARD.width / 2 + 60, CARD.height - 150);
  ctx.stroke();

  ctx.font = '600 36px Fustat, "Noto Naskh Arabic", sans-serif';
  ctx.fillStyle = "#F6F1E4";
  ctx.fillText(kind === "ayah" ? "نور الإيمان" : "نور الإيمان — كتب الحديث", CARD.width / 2, CARD.height - 96);

  ctx.font = '400 28px Fustat, "Noto Naskh Arabic", sans-serif';
  ctx.fillStyle = "rgba(246, 241, 228, 0.72)";
  ctx.fillText("nooreleman.site", CARD.width / 2, CARD.height - 56);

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
