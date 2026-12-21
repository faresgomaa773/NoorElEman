# نتيجة جوب instrumented

- الكوميت: 5f20dc7c9d6cb422c432ff18ac387dc2bd5744c6
- وقت التشغيل: 2026-12-21 19:19 UTC

## الاختبارات
- TEST-ci34(AVD) - 14.xml: tests="8" failures="3" errors="0" skipped="0"

## الاختبارات الفاشلة
      <failure>java.lang.IllegalStateException: site.nooreleman.app.MainActivity@865cd58 has already set content. If you have populated the Activity with a ComposeView, make sure to call setContent on that ComposeView instead of on the test rule; and make sure that that call to `setContent {}` is done after the ComposeTestRule has run
	at androidx.compose.ui.test.AndroidComposeUiTestEnvironment$AndroidComposeUiTestImpl.setContent(ComposeUiTest.android.kt:1052)
	at androidx.compose.ui.test.junit4.AndroidComposeTestRule.setContent(AndroidComposeTestRule.android.kt:599)
	at site.nooreleman.app.HomeScreenInstrumentedTest.assertHomeFits(HomeScreenInstrumentedTest.kt:35)
	at site.nooreleman.app.HomeScreenInstrumentedTest.homeScreenFits360DpWidth(HomeScreenInstrumentedTest.kt:26)
</failure>
    </testcase>
    <testcase name="homeScreenFits390DpWidth" classname="site.nooreleman.app.HomeScreenInstrumentedTest" time="1.806">
      <failure>java.lang.IllegalStateException: site.nooreleman.app.MainActivity@296d570 has already set content. If you have populated the Activity with a ComposeView, make sure to call setContent on that ComposeView instead of on the test rule; and make sure that that call to `setContent {}` is done after the ComposeTestRule has run
	at androidx.compose.ui.test.AndroidComposeUiTestEnvironment$AndroidComposeUiTestImpl.setContent(ComposeUiTest.android.kt:1052)
	at androidx.compose.ui.test.junit4.AndroidComposeTestRule.setContent(AndroidComposeTestRule.android.kt:599)
	at site.nooreleman.app.HomeScreenInstrumentedTest.assertHomeFits(HomeScreenInstrumentedTest.kt:35)
	at site.nooreleman.app.HomeScreenInstrumentedTest.homeScreenFits390DpWidth(HomeScreenInstrumentedTest.kt:29)
</failure>
    </testcase>
    <testcase name="homeScreenFits428DpWidth" classname="site.nooreleman.app.HomeScreenInstrumentedTest" time="1.533">
      <failure>java.lang.IllegalStateException: site.nooreleman.app.MainActivity@9341ee9 has already set content. If you have populated the Activity with a ComposeView, make sure to call setContent on that ComposeView instead of on the test rule; and make sure that that call to `setContent {}` is done after the ComposeTestRule has run
	at androidx.compose.ui.test.AndroidComposeUiTestEnvironment$AndroidComposeUiTestImpl.setContent(ComposeUiTest.android.kt:1052)
	at androidx.compose.ui.test.junit4.AndroidComposeTestRule.setContent(AndroidComposeTestRule.android.kt:599)
	at site.nooreleman.app.HomeScreenInstrumentedTest.assertHomeFits(HomeScreenInstrumentedTest.kt:35)
	at site.nooreleman.app.HomeScreenInstrumentedTest.homeScreenFits428DpWidth(HomeScreenInstrumentedTest.kt:32)
</failure>
    </testcase>
  </testsuite>
  <testsuite name="site.nooreleman.app.PrayerScreenInstrumentedTest" tests="2" failures="0" errors="0" skipped="0" time="5.763" timestamp="2026-12-21T19:18:09" hostname="localhost">
    <properties>
      <property name="device" value="emulator-5554" />
    </properties>
    <testcase name="changingTheCityChangesTheNameAndTheTimes" classname="site.nooreleman.app.PrayerScreenInstrumentedTest" time="2.716" />
    <testcase name="prayerScreenShowsTodaysTimesForTheSavedCity" classname="site.nooreleman.app.PrayerScreenInstrumentedTest" time="3.047" />
  </testsuite>
</testsuites>
