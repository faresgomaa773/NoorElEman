# نتيجة جوب build

- الكوميت: 5132bad8ba6d931bb3e1071de1450d562630a02b
- الفرع: app/step-13-settings
- وقت التشغيل: 2026-12-15 20:49 UTC

## أحجام الـAPK
- android-native/app/build/outputs/apk/debug/app-debug.apk: 21247731 بايت
- android-native/app/build/outputs/apk/release/app-release-unsigned.apk: 15664121 بايت

## اختبارات الوحدة
- site.nooreleman.app.ArabicTextTest: tests="8" skipped="0" failures="0" errors="0"
- site.nooreleman.app.AsrDeclinationBoundTest: tests="1" skipped="0" failures="0" errors="0"
- site.nooreleman.app.AyahAudioTest: tests="4" skipped="0" failures="0" errors="0"
- site.nooreleman.app.BookmarksTest: tests="7" skipped="0" failures="0" errors="0"
- site.nooreleman.app.CalculationMethodsTest: tests="3" skipped="0" failures="0" errors="0"
- site.nooreleman.app.DownloadManagerTest: tests="9" skipped="0" failures="0" errors="0"
- site.nooreleman.app.DownloadPlannerTest: tests="8" skipped="0" failures="0" errors="0"
- site.nooreleman.app.DownloadsRepositoryTest: tests="7" skipped="0" failures="0" errors="0"
- site.nooreleman.app.DownloadsScreenTest: tests="4" skipped="0" failures="0" errors="0"
- site.nooreleman.app.HijriReferenceTest: tests="5" skipped="0" failures="0" errors="0"
- site.nooreleman.app.LicensesScreenRenderTest: tests="1" skipped="0" failures="0" errors="0"
- site.nooreleman.app.LicensesScreenTest: tests="4" skipped="0" failures="0" errors="0"
- site.nooreleman.app.LoadStateTest: tests="3" skipped="0" failures="0" errors="0"
- site.nooreleman.app.MushafGeometryTest: tests="7" skipped="0" failures="0" errors="0"
- site.nooreleman.app.MushafLineWidthTest: tests="7" skipped="0" failures="0" errors="0"
- site.nooreleman.app.MushafLinesTest: tests="8" skipped="0" failures="0" errors="0"
- site.nooreleman.app.MushafPageRenderTest: tests="8" skipped="0" failures="0" errors="0"
- site.nooreleman.app.MushafPixelClippingTest: tests="4" skipped="0" failures="0" errors="0"
- site.nooreleman.app.MushafTextRenderTest: tests="1" skipped="0" failures="0" errors="0"
- site.nooreleman.app.MushafTruncationTest: tests="6" skipped="0" failures="0" errors="0"
- site.nooreleman.app.NoorAppNavigationTest: tests="4" skipped="0" failures="0" errors="0"
- site.nooreleman.app.NoorDestinationTest: tests="5" skipped="0" failures="0" errors="0"
- site.nooreleman.app.PlaybackQueueTest: tests="7" skipped="0" failures="0" errors="0"
- site.nooreleman.app.PlaybackSessionTest: tests="10" skipped="0" failures="0" errors="0"
- site.nooreleman.app.PlayerBarTest: tests="10" skipped="0" failures="0" errors="0"
- site.nooreleman.app.PrayerCalculatorTest: tests="7" skipped="0" failures="0" errors="0"
- site.nooreleman.app.PrayerFormatTest: tests="10" skipped="0" failures="0" errors="0"
- site.nooreleman.app.PrayerPreferencesTest: tests="3" skipped="0" failures="0" errors="0"
- site.nooreleman.app.PrayerScheduleTest: tests="5" skipped="0" failures="0" errors="0"
- site.nooreleman.app.PrayerScreenRenderTest: tests="1" skipped="0" failures="0" errors="0"
- site.nooreleman.app.PrayerScreenTest: tests="10" skipped="0" failures="0" errors="0"
- site.nooreleman.app.PrefsSchemaTest: tests="4" skipped="0" failures="0" errors="0"
- site.nooreleman.app.QuranDatabaseTest: tests="20" skipped="0" failures="0" errors="0"
- site.nooreleman.app.QuranFlowTest: tests="14" skipped="0" failures="0" errors="0"
- site.nooreleman.app.ReadingLifecycleTest: tests="4" skipped="0" failures="0" errors="0"
- site.nooreleman.app.ReadingPreferencesTest: tests="10" skipped="0" failures="0" errors="0"
- site.nooreleman.app.RecitationStartTest: tests="7" skipped="0" failures="0" errors="0"
- site.nooreleman.app.SacredTextTruncationTest: tests="1" skipped="0" failures="0" errors="0"
- site.nooreleman.app.SettingsScreenRenderTest: tests="1" skipped="0" failures="0" errors="0"
- site.nooreleman.app.ThemeTokensTest: tests="9" skipped="0" failures="0" errors="0"

## lint
```

0 errors, 26 warnings, 2 hints
```

### الأخطاء

### التحذيرات
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/PrefsSchema.kt:24: Warning: Consider using apply() instead; commit writes its data to persistent storage immediately, whereas apply will handle it in the background [ApplySharedPref]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/PrefsSchema.kt:34: Warning: Consider using apply() instead; commit writes its data to persistent storage immediately, whereas apply will handle it in the background [ApplySharedPref]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/TasbihCounter.kt:27: Warning: Consider using apply() instead; commit writes its data to persistent storage immediately, whereas apply will handle it in the background [ApplySharedPref]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/TasbihCounter.kt:32: Warning: Consider using apply() instead; commit writes its data to persistent storage immediately, whereas apply will handle it in the background [ApplySharedPref]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/ui/home/HomeScreen.kt:309: Warning: To get local formatting use getDateInstance(), getDateTimeInstance(), or getTimeInstance(), or use new SimpleDateFormat(String template, Locale locale) with for example Locale.US for ASCII dates. [SimpleDateFormat]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/AndroidManifest.xml:23: Warning: Redundant label can be removed [RedundantLabel]
/home/runner/work/NoorElEman/NoorElEman/android-native/gradle/libs.versions.toml:11: Warning: A newer version of androidx.test:core than 1.6.1 is available: 1.7.0 [GradleDependency]
/home/runner/work/NoorElEman/NoorElEman/android-native/gradle/libs.versions.toml:12: Warning: A newer version of androidx.test.ext:junit than 1.2.1 is available: 1.3.0 [GradleDependency]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/res/mipmap-anydpi-v26: Warning: This folder configuration (v26) is unnecessary; minSdkVersion is 26. Merge all the resources in this folder into mipmap-anydpi. [ObsoleteSdkInt]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/res/values/strings.xml:5: Warning: The resource R.string.playback_notification_title appears to be unused [UnusedResources]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/offline/AyahStore.kt:57: Warning: Consider also using StorageManager#getAllocatableBytes and allocateBytes which will consider clearable cached data [UsableSpace]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/Bookmarks.kt:29: Warning: Use the KTX extension function SharedPreferences.edit instead? [UseKtx]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/Bookmarks.kt:36: Warning: Use the KTX extension function SharedPreferences.edit instead? [UseKtx]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/Bookmarks.kt:41: Warning: Use the KTX extension function SharedPreferences.edit instead? [UseKtx]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/PrayerPreferences.kt:26: Warning: Use the KTX extension function SharedPreferences.edit instead? [UseKtx]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/PrefsSchema.kt:24: Warning: Use the KTX extension function SharedPreferences.edit instead? [UseKtx]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/PrefsSchema.kt:28: Warning: Use the KTX extension function SharedPreferences.edit instead? [UseKtx]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/ReadingPreferences.kt:22: Warning: Use the KTX extension function SharedPreferences.edit instead? [UseKtx]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/ReadingPreferences.kt:32: Warning: Use the KTX extension function SharedPreferences.edit instead? [UseKtx]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/ReadingPreferences.kt:39: Warning: Use the KTX extension function SharedPreferences.edit instead? [UseKtx]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/SettingsPreferences.kt:19: Warning: Use the KTX extension function SharedPreferences.edit instead? [UseKtx]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/SettingsPreferences.kt:29: Warning: Use the KTX extension function SharedPreferences.edit instead? [UseKtx]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/TasbihCounter.kt:15: Warning: Use the KTX extension function SharedPreferences.edit instead? [UseKtx]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/TasbihCounter.kt:22: Warning: Use the KTX extension function SharedPreferences.edit instead? [UseKtx]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/TasbihCounter.kt:27: Warning: Use the KTX extension function SharedPreferences.edit instead? [UseKtx]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/TasbihCounter.kt:32: Warning: Use the KTX extension function SharedPreferences.edit instead? [UseKtx]

## أخطاء الترجمة

## آخر 40 سطر من اللوج
```
w: file:///home/runner/work/NoorElEman/NoorElEman/android-native/app/src/test/java/site/nooreleman/app/DownloadsScreenTest.kt:35:16 'fun <reified A : ComponentActivity> createAndroidComposeRule(effectContext: CoroutineContext = ...): AndroidComposeTestRule<ActivityScenarioRule<A>, A>' is deprecated. Use `androidx.compose.ui.test.junit4.v2.createAndroidComposeRule` instead. The v2 APIs use StandardTestDispatcher instead of UnconfinedTestDispatcher, which aligns with standard coroutine behavior by queuing tasks rather than executing them immediately. Tests relying on immediate execution may require explicit synchronization. Please refer to the migration guide for more details.
w: file:///home/runner/work/NoorElEman/NoorElEman/android-native/app/src/test/java/site/nooreleman/app/LicensesScreenRenderTest.kt:32:16 'fun <reified A : ComponentActivity> createAndroidComposeRule(effectContext: CoroutineContext = ...): AndroidComposeTestRule<ActivityScenarioRule<A>, A>' is deprecated. Use `androidx.compose.ui.test.junit4.v2.createAndroidComposeRule` instead. The v2 APIs use StandardTestDispatcher instead of UnconfinedTestDispatcher, which aligns with standard coroutine behavior by queuing tasks rather than executing them immediately. Tests relying on immediate execution may require explicit synchronization. Please refer to the migration guide for more details.
w: file:///home/runner/work/NoorElEman/NoorElEman/android-native/app/src/test/java/site/nooreleman/app/LicensesScreenTest.kt:30:16 'fun <reified A : ComponentActivity> createAndroidComposeRule(effectContext: CoroutineContext = ...): AndroidComposeTestRule<ActivityScenarioRule<A>, A>' is deprecated. Use `androidx.compose.ui.test.junit4.v2.createAndroidComposeRule` instead. The v2 APIs use StandardTestDispatcher instead of UnconfinedTestDispatcher, which aligns with standard coroutine behavior by queuing tasks rather than executing them immediately. Tests relying on immediate execution may require explicit synchronization. Please refer to the migration guide for more details.
w: file:///home/runner/work/NoorElEman/NoorElEman/android-native/app/src/test/java/site/nooreleman/app/LoadStateTest.kt:33:16 'fun <reified A : ComponentActivity> createAndroidComposeRule(effectContext: CoroutineContext = ...): AndroidComposeTestRule<ActivityScenarioRule<A>, A>' is deprecated. Use `androidx.compose.ui.test.junit4.v2.createAndroidComposeRule` instead. The v2 APIs use StandardTestDispatcher instead of UnconfinedTestDispatcher, which aligns with standard coroutine behavior by queuing tasks rather than executing them immediately. Tests relying on immediate execution may require explicit synchronization. Please refer to the migration guide for more details.
w: file:///home/runner/work/NoorElEman/NoorElEman/android-native/app/src/test/java/site/nooreleman/app/MushafLineWidthTest.kt:42:9 'constructor(defaultFontFamilyResolver: FontFamily.Resolver, defaultDensity: Density, defaultLayoutDirection: LayoutDirection, cacheSize: Int = ...): TextMeasurer' is deprecated. Replace with overload that takes a default locale list.
w: file:///home/runner/work/NoorElEman/NoorElEman/android-native/app/src/test/java/site/nooreleman/app/MushafPageRenderTest.kt:38:16 'fun createComposeRule(effectContext: CoroutineContext = ...): ComposeContentTestRule' is deprecated. Use `androidx.compose.ui.test.junit4.v2.createComposeRule` instead. The v2 APIs use StandardTestDispatcher instead of UnconfinedTestDispatcher, which aligns with standard coroutine behavior by queuing tasks rather than executing them immediately. Tests relying on immediate execution may require explicit synchronization. Please refer to the migration guide for more details.
w: file:///home/runner/work/NoorElEman/NoorElEman/android-native/app/src/test/java/site/nooreleman/app/MushafTextRenderTest.kt:30:26 'fun createComposeRule(effectContext: CoroutineContext = ...): ComposeContentTestRule' is deprecated. Use `androidx.compose.ui.test.junit4.v2.createComposeRule` instead. The v2 APIs use StandardTestDispatcher instead of UnconfinedTestDispatcher, which aligns with standard coroutine behavior by queuing tasks rather than executing them immediately. Tests relying on immediate execution may require explicit synchronization. Please refer to the migration guide for more details.
w: file:///home/runner/work/NoorElEman/NoorElEman/android-native/app/src/test/java/site/nooreleman/app/MushafTruncationTest.kt:58:16 'fun createComposeRule(effectContext: CoroutineContext = ...): ComposeContentTestRule' is deprecated. Use `androidx.compose.ui.test.junit4.v2.createComposeRule` instead. The v2 APIs use StandardTestDispatcher instead of UnconfinedTestDispatcher, which aligns with standard coroutine behavior by queuing tasks rather than executing them immediately. Tests relying on immediate execution may require explicit synchronization. Please refer to the migration guide for more details.
w: file:///home/runner/work/NoorElEman/NoorElEman/android-native/app/src/test/java/site/nooreleman/app/MushafTruncationTest.kt:167:71 Unused return value of 'invoke'.
w: file:///home/runner/work/NoorElEman/NoorElEman/android-native/app/src/test/java/site/nooreleman/app/MushafTruncationTest.kt:203:71 Unused return value of 'invoke'.
w: file:///home/runner/work/NoorElEman/NoorElEman/android-native/app/src/test/java/site/nooreleman/app/NoorAppNavigationTest.kt:27:16 'fun <reified A : ComponentActivity> createAndroidComposeRule(effectContext: CoroutineContext = ...): AndroidComposeTestRule<ActivityScenarioRule<A>, A>' is deprecated. Use `androidx.compose.ui.test.junit4.v2.createAndroidComposeRule` instead. The v2 APIs use StandardTestDispatcher instead of UnconfinedTestDispatcher, which aligns with standard coroutine behavior by queuing tasks rather than executing them immediately. Tests relying on immediate execution may require explicit synchronization. Please refer to the migration guide for more details.
w: file:///home/runner/work/NoorElEman/NoorElEman/android-native/app/src/test/java/site/nooreleman/app/PrayerScreenRenderTest.kt:48:16 'fun <reified A : ComponentActivity> createAndroidComposeRule(effectContext: CoroutineContext = ...): AndroidComposeTestRule<ActivityScenarioRule<A>, A>' is deprecated. Use `androidx.compose.ui.test.junit4.v2.createAndroidComposeRule` instead. The v2 APIs use StandardTestDispatcher instead of UnconfinedTestDispatcher, which aligns with standard coroutine behavior by queuing tasks rather than executing them immediately. Tests relying on immediate execution may require explicit synchronization. Please refer to the migration guide for more details.
w: file:///home/runner/work/NoorElEman/NoorElEman/android-native/app/src/test/java/site/nooreleman/app/PrayerScreenTest.kt:44:16 'fun <reified A : ComponentActivity> createAndroidComposeRule(effectContext: CoroutineContext = ...): AndroidComposeTestRule<ActivityScenarioRule<A>, A>' is deprecated. Use `androidx.compose.ui.test.junit4.v2.createAndroidComposeRule` instead. The v2 APIs use StandardTestDispatcher instead of UnconfinedTestDispatcher, which aligns with standard coroutine behavior by queuing tasks rather than executing them immediately. Tests relying on immediate execution may require explicit synchronization. Please refer to the migration guide for more details.
w: file:///home/runner/work/NoorElEman/NoorElEman/android-native/app/src/test/java/site/nooreleman/app/PrayerScreenTest.kt:155:56 Unnecessary non-null assertion (!!) on a non-null receiver of type 'PrayerDay'.
w: file:///home/runner/work/NoorElEman/NoorElEman/android-native/app/src/test/java/site/nooreleman/app/ReadingLifecycleTest.kt:35:16 'fun <reified A : ComponentActivity> createAndroidComposeRule(effectContext: CoroutineContext = ...): AndroidComposeTestRule<ActivityScenarioRule<A>, A>' is deprecated. Use `androidx.compose.ui.test.junit4.v2.createAndroidComposeRule` instead. The v2 APIs use StandardTestDispatcher instead of UnconfinedTestDispatcher, which aligns with standard coroutine behavior by queuing tasks rather than executing them immediately. Tests relying on immediate execution may require explicit synchronization. Please refer to the migration guide for more details.
w: file:///home/runner/work/NoorElEman/NoorElEman/android-native/app/src/test/java/site/nooreleman/app/SettingsScreenRenderTest.kt:41:16 'fun <reified A : ComponentActivity> createAndroidComposeRule(effectContext: CoroutineContext = ...): AndroidComposeTestRule<ActivityScenarioRule<A>, A>' is deprecated. Use `androidx.compose.ui.test.junit4.v2.createAndroidComposeRule` instead. The v2 APIs use StandardTestDispatcher instead of UnconfinedTestDispatcher, which aligns with standard coroutine behavior by queuing tasks rather than executing them immediately. Tests relying on immediate execution may require explicit synchronization. Please refer to the migration guide for more details.

> Task :app:mergeDexRelease
> Task :app:compileDebugUnitTestJavaWithJavac NO-SOURCE
> Task :app:compressDebugUnitTestJavaRes
> Task :app:extractDebugUnitTestJavaRes
> Task :app:generateDebugUnitTestConfig
> Task :app:compileReleaseArtProfile
> Task :app:lintVitalAnalyzeRelease
> Task :app:testDebugUnitTest

12-15 20:48:32.905  2603  2698 I HWUI    : Using FreeType backend (prop=Auto)

> Task :app:lintVitalReportRelease
> Task :app:lintVitalRelease
> Task :app:packageRelease
> Task :app:createReleaseApkListingFileRedirect
> Task :app:assembleRelease
gradle/actions: Writing build results to /home/runner/work/_temp/.gradle-actions/build-results/__run_3-1797367578117.json

[Incubating] Problems report is available at: file:///home/runner/work/NoorElEman/NoorElEman/android-native/build/reports/problems/problems-report.html

BUILD SUCCESSFUL in 2m 40s
94 actionable tasks: 67 executed, 27 from cache
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```
