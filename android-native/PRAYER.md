# Prayer times: method, sources and gates

Step 12 ships the prayer-times screen and its calculation. Everything is computed on the
device; the screen never calls the network.

## Method

- Calculation method: Umm al-Qura (fixed in step 12; choosing a method belongs to step 13).
  - Fajr: sun 18.5° below the horizon.
  - Isha: 90 minutes after Maghrib, and 120 minutes during Ramadan. The rule applies to the
    day itself: the first day of Ramadan gets 120 minutes, the day before keeps 90.
  - Asr: standard shadow length (Shafi), shadow factor 1.
- High latitude: when the Fajr angle is not reached, Fajr is half the night before sunrise;
  when the Isha angle is not reached, Isha is half the night after sunset. Inside the polar
  circle, where the sun does not rise or set, the screen shows that times are unavailable
  instead of printing a number.
- Rounding: nearest minute, matching the library the site uses.
- Times are rendered in the selected city's own time zone, not the device's, so a traveller
  sees the city they picked. Time-zone rules come from the platform, so summer time follows
  each city.

## Algorithm source

The astronomical part (`app/src/main/java/site/nooreleman/app/prayer/PrayerAstronomy.kt`) is a
Kotlin port of the Adhan library (Batoul Apps, MIT). The site already uses the same library
through `src/lib/local-prayer-times.ts`, so the site and the app agree on the same city.

- Notice: `NOTICE`, section "حساب مواقيت الصلاة (Adhan)".
- Full license text shipped in the app: `app/src/main/assets/licenses/adhan-MIT.txt`.
- In-app attribution: Profile → مصادر وتراخيص → "Adhan".

## Reference and external verification

Two separate files, with different jobs:

- `app/src/test/resources/prayer-times-reference.tsv` is a **port-equivalence** reference, not
  external verification. It is generated from adhan-js itself:
  `TZ=UTC node scripts/build-prayer-fixtures.mjs` writes 3168 rows (8 cities ×
  2026-12-01 … 2027-12-31, 396 days each). The unit test compares the Kotlin engine against
  every row and needs an exact minute match. Regenerate it with the script; never hand-edit it.
- `app/src/test/resources/prayer-times-external.tsv` is the external check: 6 rows recorded
  from the AlAdhan API on 2026-12-15 with `method=4` (Umm al-Qura),
  `latitudeAdjustmentMethod=1` (middle of the night) and `school=0` (standard). Three cities
  on different latitudes — Dammam 26.4°, Cairo 30.0°, London 51.5° — on two dates each
  (2026-12-15 and 2027-06-15). The request URL for each row is stored in the row itself.
  Measured agreement: 33 of 36 cells identical, 3 cells (all Asr) one minute apart.

## Known difference from the web

`src/lib/local-prayer-times.ts` sets `ishaInterval = 120` when **tomorrow** is Ramadan, so the
site applies the Ramadan rule one day early and shows Isha 30 minutes late on the day before
Ramadan. The app applies the rule to the day itself. For 1448 that is 2027-02-07 (site: 120
minutes, app: 90) versus 2027-02-08 (both 120). The web file was not changed in this step.

## City choice

The 21 cities and their coordinates are the site's list, copied into
`app/src/main/java/site/nooreleman/app/prayer/PrayerCities.kt`. Without a saved choice the
default comes from the device time zone; a device in the Riyadh zone therefore starts on
Makkah until the user picks a city, and the picker is one tap away in the header. Times can
differ by up to about 20 minutes between cities in the same zone, which is why the city name
is always visible on the screen.

## Date line: one clock, and the Hijri date comes from the device calendar

The card prints three date fields: the weekday, the Hijri date and the Gregorian date, plus
the countdown to the next prayer. All four are built inside `PrayerUi.state(location, now)`
from the same `now` and the same city zone, so no field can come from a second clock. A test
pins an instant whose UTC date differs from the Makkah date (22:30 UTC on 15 Dec = 01:30 on
16 Dec) and requires all three fields to describe the same day.

- Weekday names come from `HijriDates.WEEKDAYS`, indexed by `LocalDate.dayOfWeek.value`, so the
  table starts at Monday. `HijriReferenceTest` checks the name against the weekday AlAdhan
  returns for each reference row, and `PrayerFormatTest` checks 400 consecutive days against
  `java.time.DayOfWeek` without doing any index arithmetic of its own.
- The Hijri date is `java.time.chrono.HijrahDate` (the Umm al-Qura variant that ships with the
  JDK/Android), so it is computed on the device with no network. `test/resources/hijri-reference.tsv`
  holds `date.hijri` from AlAdhan for nine dates (including 1 Rajab 1448 = 10 Dec 2026,
  6 Rajab 1448 = 15 Dec 2026 and the 30 Sha'ban / 1 Ramadan 1448 boundary), each with the request
  URL, and `HijriReferenceTest` compares day, month and year against them.
- The Hijri line goes through `PrayerFormat.hijri`, so it uses Arabic-Indic digits like the rest
  of the screen. Without that call the line renders `6 رجب 1448` in Latin digits next to a
  Gregorian date in Arabic-Indic digits.
- Sunrise is not a prayer: its row has no prayer dot, a smaller label and a dimmer colour, and
  it stays out of the countdown (`Prayer.isPrayer`).

## Gates

Every gate below must be shown to fail on a planted defect before it counts, then pass again
after the defect is removed. The proof is a CI run whose log names the failing city, date and
prayer.

| Gate | Test | Planted defect that must turn it red |
| --- | --- | --- |
| Port matches the library on 3168 rows | `PrayerCalculatorTest.everyReferenceRowMatchesTheLibrary` | change the Fajr angle from 18.5 to 18.0 |
| External AlAdhan agreement ≤ 1 minute | `PrayerCalculatorTest.externalAlAdhanRowsAgreeWithinAMinute` | same angle change, or drop the high-latitude fallback |
| Times increase through the day | `PrayerCalculatorTest.timesAreStrictlyIncreasingEveryDay` | swap the Maghrib and Isha instants |
| Ramadan Isha is 120 minutes on the day itself | `PrayerCalculatorTest.ramadanRuleIsOneHundredAndTwentyMinutesOnTheDayItself` | always use 90 |
| Summer time follows the city zone | `PrayerCalculatorTest.summerTimeSwitchFollowsTheCityZoneNotAFixedOffset` | format with a fixed UTC+3 offset |
| Polar day/night has no times | `PrayerCalculatorTest.polarNightAndMidnightSunHaveNoTimes` | return the raw NaN instants instead of null |
| High latitude stays ordered | `PrayerCalculatorTest.highLatitudeFallsBackToHalfTheNightAndStaysOrdered` | drop the half-night fallback |
| Next prayer and countdown | `PrayerScheduleTest` | count Sunrise as a prayer, or read the day after tomorrow |
| Screen content and city switching | `PrayerScreenTest` | render the previous prayer as the next one |
| Weekday name follows the calendar | `PrayerFormatTest.everyWeekdayNameMatchesItsDate`, `PrayerFormatTest.weekdayNameAgreesWithTheJdkCalendarEveryDay`, `HijriReferenceTest.weekdayNameMatchesTheExternalReference` | shift the weekday table by one (`WEEKDAYS[date.dayOfWeek.value % 7]`) |
| Hijri date matches the external reference | `HijriReferenceTest.hijriDateMatchesTheExternalReference`, `HijriReferenceTest.hijriLabelMatchesTheExternalReference` | add a day to the Hijrah date before printing it |
| The date line uses Arabic-Indic digits | `PrayerScreenTest.theDateLineShowsTheHijriDateInArabicDigits` | bypass `PrayerFormat.hijri` and print `HijriDates.label` directly |
| All date fields come from one clock | `PrayerFormatTest.theThreeDateFieldsStayOnOneDayWhenUtcAndLocalDatesDiffer`, `PrayerScreenRenderTest` | build the Gregorian date from `today.plusDays(1)` |
| Sunrise has no prayer dot | `PrayerScreenTest.sunriseHasNoPrayerDotAndIsNotStyledLikeAPrayer` | give every row a dot |
