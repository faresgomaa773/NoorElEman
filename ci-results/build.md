# نتيجة جوب build

- الكوميت: c8a6b894cdf509316cf73d1b9a7c0b80d30f423c
- الفرع: web/ux-polish
- وقت التشغيل: 2026-12-15 21:05 UTC

## أحجام الـAPK
- android-native/app/build/outputs/apk/debug/app-debug.apk: 21231288 بايت
- android-native/app/build/outputs/apk/release/app-release-unsigned.apk: 15664121 بايت

## اختبارات الوحدة
- site.nooreleman.app.ArabicTextTest: tests="8" skipped="0" failures="0" errors="0"
- site.nooreleman.app.AsrDeclinationBoundTest: tests="1" skipped="0" failures="0" errors="0"
- site.nooreleman.app.AyahAudioTest: tests="4" skipped="0" failures="0" errors="0"
- site.nooreleman.app.BookmarksTest: tests="7" skipped="0" failures="0" errors="0"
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
- site.nooreleman.app.ThemeTokensTest: tests="9" skipped="0" failures="0" errors="0"

## lint
```

0 errors, 24 warnings, 2 hints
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
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/TasbihCounter.kt:15: Warning: Use the KTX extension function SharedPreferences.edit instead? [UseKtx]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/TasbihCounter.kt:22: Warning: Use the KTX extension function SharedPreferences.edit instead? [UseKtx]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/TasbihCounter.kt:27: Warning: Use the KTX extension function SharedPreferences.edit instead? [UseKtx]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/TasbihCounter.kt:32: Warning: Use the KTX extension function SharedPreferences.edit instead? [UseKtx]

## أخطاء الترجمة

## آخر 40 سطر من اللوج
```
> Task :app:processReleaseResources
> Task :app:generateReleaseLintVitalReportModel
> Task :app:compressReleaseAssets
> Task :app:dexBuilderRelease
> Task :app:mergeReleaseGlobalSynthetics
> Task :app:compressReleaseJavaRes FROM-CACHE
> Task :app:mergeReleaseJavaResource
> Task :app:collectReleaseDependencies
> Task :app:sdkReleaseDependencyData
> Task :app:writeReleaseAppMetadata
> Task :app:writeReleaseSigningConfigVersions
> Task :app:bundleDebugClassesToRuntimeJar
> Task :app:optimizeReleaseResources
> Task :app:bundleDebugClassesToCompileJar UP-TO-DATE
> Task :app:preDebugUnitTestBuild UP-TO-DATE
> Task :app:compileDebugUnitTestKotlin FROM-CACHE
> Task :app:javaPreCompileDebugUnitTest FROM-CACHE
> Task :app:compileDebugUnitTestJavaWithJavac NO-SOURCE
> Task :app:compressDebugUnitTestJavaRes FROM-CACHE
> Task :app:extractDebugUnitTestJavaRes
> Task :app:packageDebugUnitTestForUnitTest
> Task :app:mergeDebugUnitTestManifest
> Task :app:processDebugUnitTestManifest
> Task :app:generateDebugUnitTestConfig
> Task :app:testDebugUnitTest FROM-CACHE
> Task :app:mergeDexRelease
> Task :app:compileReleaseArtProfile
> Task :app:lintVitalAnalyzeRelease
> Task :app:lintVitalReportRelease
> Task :app:lintVitalRelease
> Task :app:packageRelease
> Task :app:createReleaseApkListingFileRedirect
> Task :app:assembleRelease
gradle/actions: Writing build results to /home/runner/work/_temp/.gradle-actions/build-results/__run_3-1797368585826.json

[Incubating] Problems report is available at: file:///home/runner/work/NoorElEman/NoorElEman/android-native/build/reports/problems/problems-report.html

BUILD SUCCESSFUL in 2m 3s
94 actionable tasks: 58 executed, 34 from cache, 2 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```
