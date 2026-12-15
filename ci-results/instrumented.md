# نتيجة جوب instrumented

- الكوميت: 4eb29b6077a56765482dba749b0dde7b6f28580f
- وقت التشغيل: 2026-12-15 09:03 UTC

## الاختبارات
- TEST-test(AVD) - 14.xml: tests="10" failures="4" errors="0" skipped="0"

## الاختبارات الفاشلة
      <failure>java.lang.AssertionError
	at org.junit.Assert.fail(Assert.java:87)
	at org.junit.Assert.assertTrue(Assert.java:42)
	at org.junit.Assert.assertTrue(Assert.java:53)
	at site.nooreleman.app.AccessibilityInstrumentedTest.navigatingToQuranShowsSurahList(AccessibilityInstrumentedTest.kt:73)
</failure>
    </testcase>
    <testcase name="everyTabHasAccessibleLabel" classname="site.nooreleman.app.AccessibilityInstrumentedTest" time="2.989" />
    <testcase name="everyClickableNodeHasANameOnEveryMainScreen" classname="site.nooreleman.app.AccessibilityInstrumentedTest" time="4.871">
      <failure>java.lang.AssertionError: عناصر قابلة للضغط بدون اسم: home#0, home#1, home#2, home#3, home#4, home#5, home#6, quran#1, quran#2, quran#3, quran#4, quran#5, quran#6, quran#7, quran#8, quran#9, quran#10, quran#11, quran#12, quran#13, quran#14, quran#15, quran#16, quran#17, quran#18, quran#19, adhkar#0, adhkar#1, adhkar#2, adhkar#3, adhkar#4, prayer#0, prayer#1, prayer#2, prayer#3, prayer#4, profile#0, profile#1, profile#2, profile#3, profile#4, profile#5
	at org.junit.Assert.fail(Assert.java:89)
	at org.junit.Assert.assertTrue(Assert.java:42)
	at site.nooreleman.app.AccessibilityInstrumentedTest.everyClickableNodeHasANameOnEveryMainScreen(AccessibilityInstrumentedTest.kt:65)
</failure>
    </testcase>
  </testsuite>
  <testsuite name="site.nooreleman.app.QuranDatabaseInstrumentedTest" tests="2" failures="0" errors="0" skipped="0" time="0.175" timestamp="2026-12-15T09:02:58" hostname="localhost">
    <properties>
      <property name="device" value="emulator-5554" />
    </properties>
    <testcase name="textIsStoredComplete" classname="site.nooreleman.app.QuranDatabaseInstrumentedTest" time="0.175" />
    <testcase name="shippedDatabaseOpensWithAllSurahs" classname="site.nooreleman.app.QuranDatabaseInstrumentedTest" time="0.000" />
  </testsuite>
  <testsuite name="site.nooreleman.app.ReadingStateInstrumentedTest" tests="2" failures="0" errors="0" skipped="0" time="0.125" timestamp="2026-12-15T09:02:58" hostname="localhost">
    <properties>
      <property name="device" value="emulator-5554" />
    </properties>
    <testcase name="positionIsKeptPerSurah" classname="site.nooreleman.app.ReadingStateInstrumentedTest" time="0.089" />
    <testcase name="fontStepSurvivesProcessRestart" classname="site.nooreleman.app.ReadingStateInstrumentedTest" time="0.036" />
  </testsuite>
--
      <failure>java.lang.AssertionError: Failed to assert the following: (Text + EditableText = [5])
Reason: Expected exactly '1' node but could not find any node that satisfies: (TestTag = 'tasbih-count')
However, the unmerged tree contains '1' node that matches. Are you missing `useUnmergedNode = true` in your finder?

	at androidx.compose.ui.test.SemanticsNodeInteraction.fetchOneOrThrow(SemanticsNodeInteraction.kt:178)
	at androidx.compose.ui.test.SemanticsNodeInteraction.fetchOneOrThrow$default(SemanticsNodeInteraction.kt:150)
	at androidx.compose.ui.test.SemanticsNodeInteraction.fetchSemanticsNode(SemanticsNodeInteraction.kt:84)
	at androidx.compose.ui.test.AssertionsKt.assert(Assertions.kt:346)
	at androidx.compose.ui.test.AssertionsKt.assert$default(Assertions.kt:338)
	at androidx.compose.ui.test.AssertionsKt.assertTextEquals(Assertions.kt:256)
	at androidx.compose.ui.test.AssertionsKt.assertTextEquals$default(Assertions.kt:251)
	at site.nooreleman.app.TasbihCounterInstrumentedTest.fiveTapsGiveFiveAndSurviveProcessDeath(TasbihCounterInstrumentedTest.kt:41)
</failure>
    </testcase>
    <testcase name="hapticsAreOffByDefault" classname="site.nooreleman.app.TasbihCounterInstrumentedTest" time="1.980" />
    <testcase name="resetBringsItBackToZero" classname="site.nooreleman.app.TasbihCounterInstrumentedTest" time="3.163">
      <failure>java.lang.AssertionError: Failed to assert the following: (Text + EditableText = [0])
Reason: Expected exactly '1' node but could not find any node that satisfies: (TestTag = 'tasbih-count')
However, the unmerged tree contains '1' node that matches. Are you missing `useUnmergedNode = true` in your finder?

	at androidx.compose.ui.test.SemanticsNodeInteraction.fetchOneOrThrow(SemanticsNodeInteraction.kt:178)
	at androidx.compose.ui.test.SemanticsNodeInteraction.fetchOneOrThrow$default(SemanticsNodeInteraction.kt:150)
	at androidx.compose.ui.test.SemanticsNodeInteraction.fetchSemanticsNode(SemanticsNodeInteraction.kt:84)
	at androidx.compose.ui.test.AssertionsKt.assert(Assertions.kt:346)
	at androidx.compose.ui.test.AssertionsKt.assert$default(Assertions.kt:338)
	at androidx.compose.ui.test.AssertionsKt.assertTextEquals(Assertions.kt:256)
	at androidx.compose.ui.test.AssertionsKt.assertTextEquals$default(Assertions.kt:251)
	at site.nooreleman.app.TasbihCounterInstrumentedTest.resetBringsItBackToZero(TasbihCounterInstrumentedTest.kt:54)
</failure>
    </testcase>
  </testsuite>
</testsuites>
