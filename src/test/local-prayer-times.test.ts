import { describe, expect, it } from "vitest";
import { localPrayerDays, prayerClock, prayerDayKey, PRAYER_KEYS } from "@/lib/local-prayer-times";

const makkah = { name: "Mecca", zone: "Asia/Riyadh", lat: 21.4225, lon: 39.8262 };

describe("local prayer timetable", () => {
  it.each([
    [makkah, "2026-12-12T12:00:00Z", ["05:27", "06:49", "12:14", "15:19", "17:40", "19:10"]],
    [{ name: "Cairo", zone: "Africa/Cairo", lat: 30.0444, lon: 31.2357 }, "2026-12-12T12:00:00Z", ["05:14", "06:41", "11:49", "14:38", "16:56", "18:26"]],
    [{ name: "London", zone: "Europe/London", lat: 51.5074, lon: -0.1278 }, "2026-12-12T12:00:00Z", ["05:50", "07:57", "11:54", "13:35", "15:51", "17:21"]],
    [makkah, "2026-02-20T12:00:00Z", ["05:31", "06:48", "12:34", "15:53", "18:21", "20:21"]],
  ] as const)("agrees within one minute of AlAdhan method 4 for $name on %s", (city, iso, expected) => {
    const schedule = localPrayerDays(city, new Date(iso))[1];
    const minutes = (s: string) => { const [h, m] = s.split(":").map(Number); return h * 60 + m; };
    PRAYER_KEYS.forEach((key, index) => {
      expect(Math.abs(minutes(prayerClock(schedule[key], city.zone)) - minutes(expected[index]))).toBeLessThanOrEqual(1);
    });
  });

  it("rolls dates at the selected city's midnight, not the device's", () => {
    expect(prayerDayKey(new Date("2026-12-12T21:01:00Z"), makkah.zone)).toBe("2026-12-13");
    const days = localPrayerDays(makkah, new Date("2026-12-12T21:01:00Z"));
    expect(days.map((d) => prayerDayKey(d.Fajr, makkah.zone))).toEqual(["2026-12-12", "2026-12-13", "2026-12-14"]);
  });
});

describe("Ramadan Isha interval follows the day itself", () => {
  const ishaMinutesAfterMaghrib = (iso: string) => {
    const day = localPrayerDays(makkah, new Date(iso))[1];
    return (day.Isha.getTime() - day.Maghrib.getTime()) / 60000;
  };

  // الحدود محسوبة بتقويم أم القرى: ٨ فبراير ٢٠٢٧ و٢٨ يناير ٢٠٢٨ أول أيام رمضان.
  it.each([
    ["2027-02-07T12:00:00Z", 90],
    ["2027-02-08T12:00:00Z", 120],
    ["2028-01-27T12:00:00Z", 90],
    ["2028-01-28T12:00:00Z", 120],
    ["2027-03-08T12:00:00Z", 120],
    ["2027-03-09T12:00:00Z", 90],
  ])("on %s Isha is %i minutes after Maghrib", (iso, expected) => {
    expect(ishaMinutesAfterMaghrib(iso)).toBe(expected);
  });
});
