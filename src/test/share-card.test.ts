import { describe, it, expect } from "vitest";
import { wrapText } from "../lib/share-card";

// The card is drawn on a canvas, so the wrap is the one piece worth testing
// without a browser: it decides whether a long verse overflows the card.
const measure = (candidate: string) => candidate.length * 10;

describe("share card text wrap", () => {
  it("breaks on word boundaries, never inside a word", () => {
    const lines = wrapText("بسم الله الرحمن الرحيم", 90, measure);
    expect(lines).toEqual(["بسم الله", "الرحمن", "الرحيم"]);
    for (const line of lines) expect(line.length * 10).toBeLessThanOrEqual(90);
  });

  it("keeps a single long word on its own line instead of dropping it", () => {
    expect(wrapText("الرحيم", 10, measure)).toEqual(["الرحيم"]);
  });

  it("collapses whitespace and returns nothing for empty input", () => {
    expect(wrapText("   ", 100, measure)).toEqual([]);
    expect(wrapText("نور   الإيمان", 1000, measure)).toEqual(["نور الإيمان"]);
  });
});

import { layoutShareCard } from "../lib/share-card";

describe("share card layout", () => {
  const measure = (candidate: string, fontSize: number) => candidate.length * fontSize * 0.5;

  it("gives a short ayah a much larger type than a long one", () => {
    const short = layoutShareCard({ text: "وَالْقُرْآنِ الْحَكِيمِ", measure });
    const long = layoutShareCard({
      text: "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ لَهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ",
      measure,
    });
    expect(short.fontSize).toBeGreaterThan(long.fontSize);
    expect(short.fontSize).toBeLessThanOrEqual(148);
  });

  it("keeps the block inside the frame at every length", () => {
    for (const text of ["وَالْقُرْآنِ الْحَكِيمِ", "فَاذْكُرُونِي أَذْكُرْكُمْ وَاشْكُرُوا لِي وَلَا تَكْفُرُونِ", "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ".repeat(6)]) {
      const layout = layoutShareCard({ text, measure });
      expect(layout.blockHeight).toBeLessThanOrEqual(1208 - 60 - 170 + 1);
      expect(layout.startY).toBeGreaterThanOrEqual(170);
    }
  });

  it("leaves the same gap above the text and below the reference", () => {
    for (const text of ["وَالْقُرْآنِ الْحَكِيمِ", "فَاذْكُرُونِي أَذْكُرْكُمْ وَاشْكُرُوا لِي وَلَا تَكْفُرُونِ ".repeat(3)]) {
      const layout = layoutShareCard({ text, measure });
      const above = layout.startY - 170;
      const below = 1208 - 60 - (layout.startY + layout.blockHeight);
      expect(Math.abs(above - below)).toBeLessThanOrEqual(1);
    }
  });

  it("centres the block instead of pinning it to a fixed middle", () => {
    const short = layoutShareCard({ text: "وَالْقُرْآنِ الْحَكِيمِ", measure });
    const long = layoutShareCard({ text: "فَاذْكُرُونِي أَذْكُرْكُمْ وَاشْكُرُوا لِي وَلَا تَكْفُرُونِ ".repeat(4), measure });
    expect(short.startY).toBeGreaterThan(long.startY);
  });
});
