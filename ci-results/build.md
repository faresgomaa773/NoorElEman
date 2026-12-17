# نتيجة جوب build

- الكوميت: 73bf60269497d9885c9a4cd1be30785a07fdc46a
- الفرع: chatgpt/noor-eman-redesign
- وقت التشغيل: 2026-12-17 18:50 UTC

## أحجام الـAPK

## اختبارات الوحدة

## lint
لا يوجد تقرير lint

## أخطاء الترجمة
e: file:///home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/ui/downloads/DownloadsScreen.kt:132:40 Unresolved reference 'NoorRadius'.
e: file:///home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/ui/duas/DuasScreen.kt:102:21 'fun item(key: Any? = ..., contentType: Any? = ..., content: ComposableFunction1<LazyItemScope, Unit>): Unit' cannot be called in this context with an implicit receiver. Use an explicit receiver if necessary.
e: file:///home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/ui/duas/DuasScreen.kt:110:21 'fun <T> LazyListScope.items(items: List<T>, noinline key: ((T) -> Any)? = ..., noinline contentType: (T) -> Any? = ..., crossinline itemContent: ComposableFunction2<LazyItemScope, T, Unit>): Unit' cannot be called in this context with an implicit receiver. Use an explicit receiver if necessary.
e: file:///home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/ui/hadith/HadithScreen.kt:103:21 'fun item(key: Any? = ..., contentType: Any? = ..., content: ComposableFunction1<LazyItemScope, Unit>): Unit' cannot be called in this context with an implicit receiver. Use an explicit receiver if necessary.
e: file:///home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/ui/hadith/HadithScreen.kt:111:21 'fun <T> LazyListScope.items(items: List<T>, noinline key: ((T) -> Any)? = ..., noinline contentType: (T) -> Any? = ..., crossinline itemContent: ComposableFunction2<LazyItemScope, T, Unit>): Unit' cannot be called in this context with an implicit receiver. Use an explicit receiver if necessary.
e: file:///home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/ui/downloads/DownloadsScreen.kt:132:40 Unresolved reference 'NoorRadius'.
e: file:///home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/ui/duas/DuasScreen.kt:102:21 'fun item(key: Any? = ..., contentType: Any? = ..., content: ComposableFunction1<LazyItemScope, Unit>): Unit' cannot be called in this context with an implicit receiver. Use an explicit receiver if necessary.
e: file:///home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/ui/duas/DuasScreen.kt:110:21 'fun <T> LazyListScope.items(items: List<T>, noinline key: ((T) -> Any)? = ..., noinline contentType: (T) -> Any? = ..., crossinline itemContent: ComposableFunction2<LazyItemScope, T, Unit>): Unit' cannot be called in this context with an implicit receiver. Use an explicit receiver if necessary.
e: file:///home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/ui/hadith/HadithScreen.kt:103:21 'fun item(key: Any? = ..., contentType: Any? = ..., content: ComposableFunction1<LazyItemScope, Unit>): Unit' cannot be called in this context with an implicit receiver. Use an explicit receiver if necessary.
e: file:///home/runner/work/NoorElEman/NoorElEman/android-native/app/src/main/java/site/nooreleman/app/ui/hadith/HadithScreen.kt:111:21 'fun <T> LazyListScope.items(items: List<T>, noinline key: ((T) -> Any)? = ..., noinline contentType: (T) -> Any? = ..., crossinline itemContent: ComposableFunction2<LazyItemScope, T, Unit>): Unit' cannot be called in this context with an implicit receiver. Use an explicit receiver if necessary.
         Unresolved reference 'NoorRadius'.
Caused by: org.jetbrains.kotlin.gradle.tasks.CompilationErrorException: Unresolved reference 'NoorRadius'.
         Unresolved reference 'NoorRadius'.
Caused by: org.jetbrains.kotlin.gradle.tasks.CompilationErrorException: Unresolved reference 'NoorRadius'.

## آخر 40 سطر من اللوج
```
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
	at org.gradle.internal.concurrent.ExecutorPolicy$CatchAndRecordFailures.onExecute(ExecutorPolicy.java:65)
	at org.gradle.internal.concurrent.AbstractManagedExecutor$1.run(AbstractManagedExecutor.java:47)

==============================================================================

BUILD FAILED in 1m 33s
54 actionable tasks: 29 executed, 25 from cache
```
