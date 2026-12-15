# نتيجة جوب build

- الكوميت: e79d14fc213f8413a8bf70710e98ab7696dbdb88
- الفرع: web/ux-polish
- وقت التشغيل: 2026-12-15 21:12 UTC

## أحجام الـAPK
- android-native/app/build/outputs/apk/debug/app-debug.apk: 21231288 بايت

## اختبارات الوحدة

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
e: file:///home/runner/work/NoorElEman/NoorElEman/android-native/app/src/test/java/site/nooreleman/app/UxAuditTest.kt:78:13 No parameter with name 'today' found.
e: file:///home/runner/work/NoorElEman/NoorElEman/android-native/app/src/test/java/site/nooreleman/app/UxAuditTest.kt:79:13 No parameter with name 'now' found.
e: file:///home/runner/work/NoorElEman/NoorElEman/android-native/app/src/test/java/site/nooreleman/app/UxAuditTest.kt:80:13 No parameter with name 'city' found.

## آخر 40 سطر من اللوج
```
	... 25 more
Caused by: org.jetbrains.kotlin.gradle.tasks.CompilationErrorException: No parameter with name 'today' found.
	at org.jetbrains.kotlin.gradle.plugin.diagnostics.DefaultCompilerDiagnosticsProblemsReporter.reportCompilerMessage(CompilerDiagnosticsProblemsReporter.kt:63)
	at org.jetbrains.kotlin.compilerRunner.btapi.ProblemsApiCompilerMessageRenderer.replayTo(ProblemsApiCompilerMessageRenderer.kt:88)
	at org.jetbrains.kotlin.compilerRunner.btapi.BuildToolsApiCompilationWork.execute(BuildToolsApiCompilationWork.kt:251)
	at org.gradle.workers.internal.DefaultWorkerServer.execute(DefaultWorkerServer.java:68)
	at org.gradle.workers.internal.NoIsolationWorkerFactory$1$1.create(NoIsolationWorkerFactory.java:64)
	at org.gradle.workers.internal.NoIsolationWorkerFactory$1$1.create(NoIsolationWorkerFactory.java:61)
	at org.gradle.internal.classloader.ClassLoaderUtils.executeInClassloader(ClassLoaderUtils.java:103)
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


BUILD FAILED in 3m 5s
84 actionable tasks: 51 executed, 31 from cache, 2 up-to-date
```
