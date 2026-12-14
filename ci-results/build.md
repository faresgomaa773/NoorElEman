# نتيجة جوب build

- الكوميت: 371f8f8d7477481c35aa17fd1e8012df42bd4bf1
- الفرع: hardening/pass-1
- وقت التشغيل: 2026-12-14 23:24 UTC

## أحجام الـAPK
- android-native/app/build/outputs/apk/debug/app-debug.apk: 18698906 بايت

## اختبارات الوحدة
- site.nooreleman.app.ArabicTextTest: tests="8" skipped="0" failures="0" errors="0"
- site.nooreleman.app.AyahAudioTest: tests="4" skipped="0" failures="0" errors="0"
- site.nooreleman.app.BookmarksTest: tests="7" skipped="0" failures="0" errors="0"
- site.nooreleman.app.DownloadManagerTest: tests="9" skipped="0" failures="0" errors="0"
- site.nooreleman.app.DownloadPlannerTest: tests="8" skipped="0" failures="0" errors="0"
- site.nooreleman.app.DownloadsRepositoryTest: tests="7" skipped="0" failures="0" errors="0"
- site.nooreleman.app.DownloadsScreenTest: tests="4" skipped="0" failures="0" errors="0"
- site.nooreleman.app.LoadStateTest: tests="3" skipped="0" failures="0" errors="0"
- site.nooreleman.app.NoorAppNavigationTest: tests="4" skipped="0" failures="0" errors="0"
- site.nooreleman.app.NoorDestinationTest: tests="5" skipped="0" failures="0" errors="0"
- site.nooreleman.app.PlaybackQueueTest: tests="7" skipped="0" failures="0" errors="0"
- site.nooreleman.app.PlaybackSessionTest: tests="10" skipped="0" failures="0" errors="0"
- site.nooreleman.app.PlayerBarTest: tests="10" skipped="0" failures="0" errors="0"
- site.nooreleman.app.PrefsSchemaTest: tests="4" skipped="0" failures="0" errors="0"
- site.nooreleman.app.QuranDatabaseTest: tests="20" skipped="0" failures="0" errors="0"
- site.nooreleman.app.QuranFlowTest: tests="12" skipped="0" failures="1" errors="0"
- site.nooreleman.app.ReadingLifecycleTest: tests="4" skipped="0" failures="0" errors="0"
- site.nooreleman.app.ReadingPreferencesTest: tests="10" skipped="0" failures="0" errors="0"
- site.nooreleman.app.RecitationStartTest: tests="7" skipped="0" failures="0" errors="0"
- site.nooreleman.app.SacredTextTruncationTest: tests="1" skipped="0" failures="0" errors="0"
- site.nooreleman.app.ThemeTokensTest: tests="9" skipped="0" failures="0" errors="0"

## lint
لا يوجد تقرير lint

## آخر 40 سطر من اللوج
```
	at org.gradle.internal.execution.steps.MutableStep.execute(MutableStep.java:26)
	at org.gradle.internal.execution.steps.ValidateStep$Mutable.executeDelegate(ValidateStep.java:78)
	at org.gradle.internal.execution.steps.ValidateStep$Mutable.executeDelegate(ValidateStep.java:64)
	at org.gradle.internal.execution.steps.ValidateStep.execute(ValidateStep.java:104)
	at org.gradle.internal.execution.steps.ValidateStep$Mutable.execute(ValidateStep.java:64)
	at org.gradle.internal.execution.steps.CaptureMutableStateBeforeExecutionStep.executeMutable(CaptureMutableStateBeforeExecutionStep.java:86)
	at org.gradle.internal.execution.steps.CaptureMutableStateBeforeExecutionStep.execute(CaptureMutableStateBeforeExecutionStep.java:65)
	at org.gradle.internal.execution.steps.CaptureMutableStateBeforeExecutionStep.execute(CaptureMutableStateBeforeExecutionStep.java:45)
	at org.gradle.internal.execution.steps.SkipEmptyMutableWorkStep.executeWithNonEmptySources(SkipEmptyMutableWorkStep.java:210)
	at org.gradle.internal.execution.steps.SkipEmptyMutableWorkStep.executeMutable(SkipEmptyMutableWorkStep.java:90)
	at org.gradle.internal.execution.steps.SkipEmptyMutableWorkStep.executeMutable(SkipEmptyMutableWorkStep.java:53)
	at org.gradle.internal.execution.steps.MutableStep.execute(MutableStep.java:26)
	at org.gradle.internal.execution.steps.legacy.MarkSnapshottingInputsStartedStep.execute(MarkSnapshottingInputsStartedStep.java:38)
	at org.gradle.internal.execution.steps.LoadPreviousExecutionStateStep.executeMutable(LoadPreviousExecutionStateStep.java:36)
	at org.gradle.internal.execution.steps.LoadPreviousExecutionStateStep.executeMutable(LoadPreviousExecutionStateStep.java:23)
	at org.gradle.internal.execution.steps.MutableStep.execute(MutableStep.java:26)
	at org.gradle.internal.execution.steps.HandleStaleOutputsStep.executeMutable(HandleStaleOutputsStep.java:77)
	at org.gradle.internal.execution.steps.HandleStaleOutputsStep.executeMutable(HandleStaleOutputsStep.java:43)
	at org.gradle.internal.execution.steps.MutableStep.execute(MutableStep.java:26)
	at org.gradle.internal.execution.steps.AssignMutableWorkspaceStep.lambda$executeMutable$0(AssignMutableWorkspaceStep.java:34)
	at org.gradle.api.internal.tasks.execution.TaskExecution$4.withWorkspace(TaskExecution.java:320)
	at org.gradle.internal.execution.steps.AssignMutableWorkspaceStep.executeMutable(AssignMutableWorkspaceStep.java:30)
	at org.gradle.internal.execution.steps.AssignMutableWorkspaceStep.executeMutable(AssignMutableWorkspaceStep.java:21)
	at org.gradle.internal.execution.steps.MutableStep.execute(MutableStep.java:26)
	at org.gradle.internal.execution.steps.ChoosePipelineStep.execute(ChoosePipelineStep.java:40)
	at org.gradle.internal.execution.steps.ChoosePipelineStep.execute(ChoosePipelineStep.java:23)
	at org.gradle.internal.execution.steps.ExecuteWorkBuildOperationFiringStep.lambda$execute$2(ExecuteWorkBuildOperationFiringStep.java:67)
	at org.gradle.internal.execution.steps.ExecuteWorkBuildOperationFiringStep.execute(ExecuteWorkBuildOperationFiringStep.java:67)
	at org.gradle.internal.execution.steps.ExecuteWorkBuildOperationFiringStep.execute(ExecuteWorkBuildOperationFiringStep.java:39)
	at org.gradle.internal.execution.steps.IdentityCacheStep.execute(IdentityCacheStep.java:46)
	at org.gradle.internal.execution.steps.IdentityCacheStep.execute(IdentityCacheStep.java:34)
	at org.gradle.internal.execution.steps.IdentifyStep.execute(IdentifyStep.java:56)
	at org.gradle.internal.execution.steps.IdentifyStep.execute(IdentifyStep.java:38)
	at org.gradle.internal.execution.impl.DefaultExecutionEngine$1.execute(DefaultExecutionEngine.java:68)
	at org.gradle.api.internal.tasks.execution.DefaultTaskNodeExecutor.doExecute(DefaultTaskNodeExecutor.java:364)
	... 25 more


BUILD FAILED in 2m 22s
93 actionable tasks: 84 executed, 9 from cache
```
