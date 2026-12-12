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
