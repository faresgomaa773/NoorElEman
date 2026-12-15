# Adhan: step 12-b design and the part that is already built

Status: **design + the pure layer only**. No audio file is in the repository, and nothing
ships until Fares picks a recording and its licence is verified. The default is «تنبيه»
(a normal notification), so the app is useful and lawful with zero audio.

## What the user asked for, in priority order

1. «اختار أذانك» comes first: a screen that lists the sounds available to him and lets him
   pick one, with «تنبيه» as the default until a licence is settled.
2. Sheikh Mohamed Refaat specifically. No substitute is acceptable to him, and the Nabawi
   Mosque recording he was offered earlier is **not** a fallback (he rejected it).
3. Nothing is uploaded or committed before he chooses.

## Sound catalogue

Source of truth: `app/src/main/assets/adhan/muezzins.json`.

```json
{
  "sounds": [
    {
      "id": "rifat",
      "name": "أذان الشيخ محمد رفعت",
      "file": "adhan/rifat.m4a",
      "license": "CC BY 4.0",
      "attribution": "…"
    }
  ]
}
```

Rules enforced in `AdhanCatalog`:

- «تنبيه» is always the first entry and needs no file and no licence (`id = "notification"`).
- A sound with no `license` **or** no `attribution` is not listed at all. It is reported in
  `AdhanCatalogResult.dropped` with the reason, so a missing licence shows up in a test
  instead of silently vanishing from the screen.
- Duplicate ids keep the first entry and drop the rest.
- A missing or malformed file yields «تنبيه» only; no exception reaches the screen.
- The shipped file is empty today, and `AdhanCatalogTest.theShippedAssetParses` fails if an
  entry ever appears without a licence, an attribution or a file.

The screen always ends with «اختار من جهازك» (pick a file from the device), which is the
licence-free path: the file stays on his phone, the app only stores the URI.

## Selection and fallback

`AdhanPreferences` stores `adhan_sound` (catalogue id) and `adhan_custom_file` (SAF URI).
`AdhanPlaybackPlan` turns that into exactly one outcome per prayer time:

| Situation | Outcome |
| --- | --- |
| No selection, or «تنبيه» selected | `NotifyOnly(SelectedNotification)` |
| Catalogue sound whose file exists | `Bundled(sound, file)` |
| Custom file that still exists | `Custom(uri)` |
| Catalogue or custom file is gone | `NotifyOnly(FileMissing)` |

`FileMissing` is surfaced in the settings screen as a line plus a «اختار تاني» button; the
prayer never passes silently. A selection whose id is no longer in the catalogue is reported
by `AdhanPreferences.isStale` so the screen can say the sound was withdrawn.

## Permissions path

`AdhanPermissions.assess(state)` is pure and returns what blocks, what is only recommended,
and whether the alarm can be exact.

| Android | Permission | Blocking? | Behaviour |
| --- | --- | --- | --- |
| 13+ (SDK 33) | `POST_NOTIFICATIONS` | yes | Without it the notification is invisible; the adhan must not be the only channel |
| 12+ (SDK 31) | `SCHEDULE_EXACT_ALARM` | yes | Revoked by the user in Settings; without it we fall back to `AlarmMode.Inexact` and say so |
| 6+ | `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | no, recommended | Reduces Doze delay; the app never demands it |
| any | `RECEIVE_BOOT_COMPLETED` | not a runtime permission | Reschedules after reboot |
| 14+ | `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | declared, already in the manifest | The playback service |

`AlarmMode.Exact` means `setExactAndAllowWhileIdle`; `Inexact` means `setAndAllowWhileIdle`
with a visible warning on the settings screen, because a prayer alarm that may be minutes
late is a promise we should not make silently.

## Alarms

`AdhanSchedule` turns prayer times into triggers: Sunrise is excluded (`Prayer.isPrayer`),
the list is sorted by instant, and `next()` / `upcoming(limit)` give the scheduler what it
needs. After a trigger fires the receiver schedules the following one, so a missed wake-up
does not leave the app with no alarm at all. Triggers are computed on the device, so Doze,
timezone changes and DST follow the city zone rather than the phone's offset.

## Playback service (not built yet)

Design: `AlarmManager` fires a receiver, the receiver starts a foreground service that plays
with `MediaPlayer` using `AudioAttributes(USAGE_ALARM)`, and posts a notification whose stop
action stops both the audio and the service. A full-screen intent is not used; the
notification is enough and avoids a permission we do not need.

## What is built and green now

| Piece | File | Tests |
| --- | --- | --- |
| Catalogue and licence rule | `adhan/AdhanCatalog.kt` | `AdhanCatalogTest` (5) |
| Selection storage | `data/AdhanPreferences.kt` | `AdhanPreferencesTest` (4) |
| Permissions and alarm mode | `adhan/AdhanPermissions.kt` | `AdhanPermissionsTest` (6) |
| Prayer triggers | `adhan/AdhanSchedule.kt` | `AdhanScheduleTest` (5) |
| Fallback plan | `adhan/AdhanPlaybackPlan.kt` | `AdhanPlaybackPlanTest` (5) |
| Alarms, exact vs inexact | `adhan/AdhanAlarms.kt` | `AdhanAlarmsTest` (7) |
| Scheduling from the chosen city | `adhan/AdhanScheduler.kt` | `AdhanAlarmsTest` (7) |
| Alarm receiver + boot receiver | `adhan/AdhanAlarmReceiver.kt`, `adhan/AdhanBootReceiver.kt` | `AdhanAlarmsTest` (7) |
| Foreground playback service | `adhan/AdhanPlaybackService.kt`, `adhan/AdhanAudioPlayer.kt` | `AdhanAlarmsTest` (7) |
| «اختار أذانك» screen | `ui/adhan/AdhanSettingsScreen.kt`, `AdhanSettingsUi.kt` | `AdhanSettingsScreenTest` (9) + `AdhanSettingsRenderTest` |
| Permissions walkthrough | `ui/adhan/AdhanPermissionsScreen.kt`, `AdhanPermissionsUi.kt` | `AdhanWiringTest` (5) |
| Navigation + app-open scheduling | `ui/navigation/NoorApp.kt`, `NoorApplication.kt`, `AdhanSettingsRoute.kt` | `AdhanWiringTest` (5) |

Every gate above was shown red on a planted defect and green again after removing it (see
the commit message for the failing test names).

## Not built yet, in order

1. Licence and attribution rows in the licences screen for each bundled sound.
2. Playing a real file end to end: needs the audio file that does not exist yet.

## End-to-end coverage without a device

`AdhanWiringTest` runs the whole chain on Robolectric: opening the app schedules the next
prayer alarm, the default choice is «تنبيه» so nothing plays, firing the alarm posts a
notification titled with the Arabic prayer name («حان وقت صلاة العصر»), the permission rows
list only what is missing, and each permission button targets its own system screen for this
package. What it cannot cover is real audio playback and the real system notification shade;
both need a device or the emulator, which is documented as an environmental gap on PR #81.

## Notes for whoever picks this up

- The alarm receiver passes the prayer as the enum name; the service maps it back through
  `PrayerFormat` so the notification says «حان وقت صلاة العصر» and never «Asr». A test caught
  this the first time the notification was built.
- Bundled audio must be stored uncompressed (`noCompress`) so `AssetManager.openFd` works.
- With no audio file the service still posts the notification, detaches it from the foreground
  service and stops itself, so nothing is left running for nothing.

## Decided defaults

- The adhan plays for **all five prayers, at the prayer time itself, with no offset**. Fajr and
  Isha are not exceptions. An offset (adhan vs iqama) becomes a step 13 setting, not part of
  this step.
- The Refaat recording is **not** added by us. If Fares adds it himself, `muezzins.json` gets a
  row with a written licence; without one the catalogue drops it, which is the behaviour
  `AdhanCatalogTest` already enforces.

## Open decision for Fares

- Which recording of Sheikh Mohamed Refaat, and under which licence. Until that is written
  down with a source, the file cannot be added, and «تنبيه» stays the default.
