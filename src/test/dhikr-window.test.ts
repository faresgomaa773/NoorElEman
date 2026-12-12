import { describe, expect, it } from "vitest";
import { dhikrWindow } from "../lib/dhikr-window";

const timings = {
  Fajr: "05:10",
  Sunrise: "06:35",
  Dhuhr: "11:50",
  Asr: "15:05",
  Maghrib: "17:40",
  Isha: "19:10",
};

const at = (h: number, m: number) => new Date(2026, 11, 12, h, m, 0);

describe("dhikr window", () => {
  it("points to the morning adhkar between fajr and sunrise", () => {
    const window = dhikrWindow(timings, at(5, 30));
    expect(window?.key).toBe("morning");
    expect(window?.href).toBe("/morning");
    expect(window?.minutesLeft).toBe(65);
  });

  it("stops at sunrise", () => {
    expect(dhikrWindow(timings, at(6, 35))).toBeNull();
    expect(dhikrWindow(timings, at(6, 34))?.key).toBe("morning");
  });

  it("points to the evening adhkar between asr and maghrib", () => {
    const window = dhikrWindow(timings, at(16, 0));
    expect(window?.key).toBe("evening");
    expect(window?.minutesLeft).toBe(100);
  });

  it("is quiet in between", () => {
    expect(dhikrWindow(timings, at(9, 0))).toBeNull();
    expect(dhikrWindow(timings, at(21, 0))).toBeNull();
  });

  it("falls back to a window when sunrise or maghrib is missing", () => {
    expect(dhikrWindow({ Fajr: "05:10" }, at(6, 0))?.key).toBe("morning");
    expect(dhikrWindow({ Asr: "15:05" }, at(16, 0))?.key).toBe("evening");
  });

  it("returns nothing when the times are unusable", () => {
    expect(dhikrWindow({}, at(6, 0))).toBeNull();
    expect(dhikrWindow({ Fajr: "nonsense", Asr: "25:99" }, at(6, 0))).toBeNull();
  });
});
