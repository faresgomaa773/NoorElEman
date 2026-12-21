# نتيجة جوب build

- الكوميت: 3cc633c31c447875f87494c22b41efc94631a7e6
- الفرع: design/dark-mode-and-hero
- وقت التشغيل: 2026-12-21 11:03 UTC

## أحجام الـAPK
- android-native/app/build/outputs/apk/debug/app-debug.apk: 17613910 بايت

## اختبارات الوحدة

## lint
```

0 errors, 43 warnings, 5 hints
```

### الأخطاء

### التحذيرات
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/notifications/PrayerAlarmScheduler.kt:52: Warning: Setting Exact alarms with setAlarmClock requires the SCHEDULE_EXACT_ALARM permission or power exemption from user; it is intended for applications where the user knowingly schedules actions to happen at a precise time such as alarms, clocks, calendars, etc. Check out the javadoc on this permission to make sure your use case is valid. [MissingPermission]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/AdhkarProgress.kt:20: Warning: Consider using apply() instead; commit writes its data to persistent storage immediately, whereas apply will handle it in the background [ApplySharedPref]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/AdhkarProgress.kt:25: Warning: Consider using apply() instead; commit writes its data to persistent storage immediately, whereas apply will handle it in the background [ApplySharedPref]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/AdhkarProgress.kt:31: Warning: Consider using apply() instead; commit writes its data to persistent storage immediately, whereas apply will handle it in the background [ApplySharedPref]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/PrefsSchema.kt:34: Warning: Consider using apply() instead; commit writes its data to persistent storage immediately, whereas apply will handle it in the background [ApplySharedPref]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/PrefsSchema.kt:48: Warning: Consider using apply() instead; commit writes its data to persistent storage immediately, whereas apply will handle it in the background [ApplySharedPref]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/TasbihCounter.kt:41: Warning: Consider using apply() instead; commit writes its data to persistent storage immediately, whereas apply will handle it in the background [ApplySharedPref]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/TasbihCounter.kt:46: Warning: Consider using apply() instead; commit writes its data to persistent storage immediately, whereas apply will handle it in the background [ApplySharedPref]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/ui/notifications/NotificationSettingsScreen.kt:154: Warning: Field requires API level 31 (current min is 26): android.provider.Settings#ACTION_REQUEST_SCHEDULE_EXACT_ALARM [InlinedApi]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/AndroidManifest.xml:39: Warning: Redundant label can be removed [RedundantLabel]
/home/runner/work/NoorElEman/NoorElEman/android-native/gradle/libs.versions.toml:7: Warning: A newer version of androidx.activity:activity-compose than 1.13.0 is available: 1.13.1 [GradleDependency]
/home/runner/work/NoorElEman/NoorElEman/android-native/gradle/libs.versions.toml:11: Warning: A newer version of androidx.test:core than 1.6.1 is available: 1.7.0 [GradleDependency]
/home/runner/work/NoorElEman/NoorElEman/android-native/gradle/libs.versions.toml:12: Warning: A newer version of androidx.test.ext:junit than 1.2.1 is available: 1.3.0 [GradleDependency]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/ui/notifications/NotificationSettingsCard.kt:75: Warning: Modifier parameter should be the first optional parameter [ModifierParameter from androidx.compose.ui]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/notifications/AlarmReceiver.kt:43: Warning: Unnecessary; SDK_INT is never < 26 [ObsoleteSdkInt]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/res/mipmap-anydpi-v26: Warning: This folder configuration (v26) is unnecessary; minSdkVersion is 26. Merge all the resources in this folder into mipmap-anydpi. [ObsoleteSdkInt]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/res/values/strings.xml:5: Warning: The resource R.string.playback_notification_title appears to be unused [UnusedResources]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/offline/AyahStore.kt:57: Warning: Consider also using StorageManager#getAllocatableBytes and allocateBytes which will consider clearable cached data [UsableSpace]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/AdhkarProgress.kt:20: Warning: Use the KTX extension function SharedPreferences.edit instead? [UseKtx]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/AdhkarProgress.kt:25: Warning: Use the KTX extension function SharedPreferences.edit instead? [UseKtx]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/AdhkarProgress.kt:29: Warning: Use the KTX extension function SharedPreferences.edit instead? [UseKtx]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/Bookmarks.kt:156: Warning: Use the KTX extension function SharedPreferences.edit instead? [UseKtx]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/notifications/NotificationSettings.kt:11: Warning: Use the KTX extension function SharedPreferences.edit instead? [UseKtx]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/notifications/NotificationSettings.kt:15: Warning: Use the KTX extension function SharedPreferences.edit instead? [UseKtx]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/notifications/NotificationSettings.kt:19: Warning: Use the KTX extension function SharedPreferences.edit instead? [UseKtx]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/notifications/NotificationSettings.kt:24: Warning: Use the KTX extension function SharedPreferences.edit instead? [UseKtx]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/ui/notifications/NotificationSettingsScreen.kt:154: Warning: Use the KTX extension function String.toUri instead? [UseKtx]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/ui/notifications/NotificationSettingsScreen.kt:171: Warning: Use the KTX extension function String.toUri instead? [UseKtx]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/ui/notifications/NotificationSettingsScreen.kt:189: Warning: Use the KTX extension function String.toUri instead? [UseKtx]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/PrayerPreferences.kt:26: Warning: Use the KTX extension function SharedPreferences.edit instead? [UseKtx]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/PrefsSchema.kt:34: Warning: Use the KTX extension function SharedPreferences.edit instead? [UseKtx]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/PrefsSchema.kt:38: Warning: Use the KTX extension function SharedPreferences.edit instead? [UseKtx]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/ReadingPreferences.kt:22: Warning: Use the KTX extension function SharedPreferences.edit instead? [UseKtx]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/ReadingPreferences.kt:32: Warning: Use the KTX extension function SharedPreferences.edit instead? [UseKtx]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/ReadingPreferences.kt:39: Warning: Use the KTX extension function SharedPreferences.edit instead? [UseKtx]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/SettingsPreferences.kt:19: Warning: Use the KTX extension function SharedPreferences.edit instead? [UseKtx]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/SettingsPreferences.kt:29: Warning: Use the KTX extension function SharedPreferences.edit instead? [UseKtx]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/TasbihCounter.kt:15: Warning: Use the KTX extension function SharedPreferences.edit instead? [UseKtx]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/TasbihCounter.kt:22: Warning: Use the KTX extension function SharedPreferences.edit instead? [UseKtx]
/home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/data/TasbihCounter.kt:29: Warning: Use the KTX extension function SharedPreferences.edit instead? [UseKtx]

## أخطاء الترجمة

## آخر 40 سطر من اللوج
```
	at org.gradle.workers.internal.NoIsolationWorkerFactory$1.lambda$execute$0(NoIsolationWorkerFactory.java:61)
	at org.gradle.workers.internal.AbstractWorker$1.call(AbstractWorker.java:44)
	at org.gradle.workers.internal.AbstractWorker$1.call(AbstractWorker.java:41)
	at org.gradle.internal.operations.DefaultBuildOperationRunner$CallableBuildOperationWorker.execute(DefaultBuildOperationRunner.java:210)
	at org.gradle.internal.operations.DefaultBuildOperationRunner$CallableBuildOperationWorker.execute(DefaultBuildOperationRunner.java:205)
	at org.gradle.internal.operations.DefaultBuildOperationRunner$2.execute(DefaultBuildOperationRunner.java:67)
	at org.gradle.internal.operations.DefaultBuildOperationRunner$2.execute(DefaultBuildOperationRunner.java:60)
	at org.gradle.internal.operations.DefaultBuildOperationRunner.execute(DefaultBuildOperationRunner.java:167)
	at org.gradle.internal.operations.DefaultBuildOperationRunner.execute(DefaultBuildOperationRunner.java:60)
	at org.gradle.internal.operations.DefaultBuildOperationRunner.call(DefaultBuildOperationRunner.java:54)
	at org.gradle.workers.internal.AbstractWorker.executeWrappedInBuildOperation(AbstractWorker.java:41)
	at org.gradle.workers.internal.NoIsolationWorkerFactory$1.execute(NoIsolationWorkerFactory.java:58)
	at org.gradle.workers.internal.DefaultWorkerExecutor.lambda$submitWork$1(DefaultWorkerExecutor.java:169)
	at org.gradle.internal.work.DefaultConditionalExecutionQueue$ExecutionRunner.runExecution(DefaultConditionalExecutionQueue.java:191)
	at org.gradle.internal.work.DefaultConditionalExecutionQueue$ExecutionRunner.access$600(DefaultConditionalExecutionQueue.java:112)
	at org.gradle.internal.work.DefaultConditionalExecutionQueue$ExecutionRunner$1.run(DefaultConditionalExecutionQueue.java:168)
	at org.gradle.internal.Factories$1.create(Factories.java:30)
	at org.gradle.internal.work.DefaultWorkerLeaseService.lambda$runAndReleaseLocks$0(DefaultWorkerLeaseService.java:291)
	at org.gradle.internal.work.ResourceLockStatistics$1.measure(ResourceLockStatistics.java:43)
	at org.gradle.internal.work.DefaultWorkerLeaseService.runAndReleaseLocks(DefaultWorkerLeaseService.java:289)
	at org.gradle.internal.work.DefaultWorkerLeaseService.withLocksAcquired(DefaultWorkerLeaseService.java:285)
	at org.gradle.internal.work.DefaultWorkerLeaseService.withLocks(DefaultWorkerLeaseService.java:277)
	at org.gradle.internal.work.DefaultWorkerLeaseService.runAsWorkerThread(DefaultWorkerLeaseService.java:128)
	at org.gradle.internal.work.DefaultWorkerLeaseService.runAsWorkerThread(DefaultWorkerLeaseService.java:134)
	at org.gradle.internal.work.DefaultConditionalExecutionQueue$ExecutionRunner.runBatch(DefaultConditionalExecutionQueue.java:163)
	at org.gradle.internal.work.DefaultConditionalExecutionQueue$ExecutionRunner.run(DefaultConditionalExecutionQueue.java:125)
	... 2 more
Caused by: java.lang.OutOfMemoryError: Java heap space
	at com.android.zipflinger.NoCopyByteArrayOutputStream.<init>(NoCopyByteArrayOutputStream.java:27)
	at com.android.zipflinger.Compressor.deflate(Compressor.java:35)
	at com.android.zipflinger.BytesSource.build(BytesSource.java:89)
	at com.android.zipflinger.BytesSource.<init>(BytesSource.java:50)
	at com.android.zipflinger.Sources.from(Sources.java:50)
	at com.android.zipflinger.Sources.from(Sources.java:33)
	at com.android.builder.internal.packaging.ApkFlinger$writeFile$1.call(ApkFlinger.kt:194)
	at com.android.builder.internal.packaging.ApkFlinger$writeFile$1.call(ApkFlinger.kt:191)


BUILD FAILED in 2m 2s
74 actionable tasks: 66 executed, 8 from cache
```
