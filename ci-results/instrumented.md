# نتيجة جوب instrumented

- الكوميت: 10613274e6dd629606c5691d05a8dde875fab5e7
- وقت التشغيل: 2026-12-22 19:29 UTC

## الاختبارات
- TEST-ci34(AVD) - 14.xml: tests="8" failures="3" errors="0" skipped="0"

## الاختبارات الفاشلة
      <failure>java.lang.IllegalStateException: site.nooreleman.app.MainActivity@7bde1fb has already set content. If you have populated the Activity with a ComposeView, make sure to call setContent on that ComposeView instead of on the test rule; and make sure that that call to `setContent {}` is done after the ComposeTestRule has run
	at androidx.compose.ui.test.AndroidComposeUiTestEnvironment$AndroidComposeUiTestImpl.setContent(ComposeUiTest.android.kt:1052)
	at androidx.compose.ui.test.junit4.AndroidComposeTestRule.setContent(AndroidComposeTestRule.android.kt:599)
	at site.nooreleman.app.HomeScreenInstrumentedTest.assertHomeFits(HomeScreenInstrumentedTest.kt:35)
	at site.nooreleman.app.HomeScreenInstrumentedTest.homeScreenFits360DpWidth(HomeScreenInstrumentedTest.kt:26)
</failure>
    </testcase>
    <testcase name="homeScreenFits390DpWidth" classname="site.nooreleman.app.HomeScreenInstrumentedTest" time="2.290">
      <failure>java.lang.IllegalStateException: site.nooreleman.app.MainActivity@c4cb785 has already set content. If you have populated the Activity with a ComposeView, make sure to call setContent on that ComposeView instead of on the test rule; and make sure that that call to `setContent {}` is done after the ComposeTestRule has run
	at androidx.compose.ui.test.AndroidComposeUiTestEnvironment$AndroidComposeUiTestImpl.setContent(ComposeUiTest.android.kt:1052)
	at androidx.compose.ui.test.junit4.AndroidComposeTestRule.setContent(AndroidComposeTestRule.android.kt:599)
	at site.nooreleman.app.HomeScreenInstrumentedTest.assertHomeFits(HomeScreenInstrumentedTest.kt:35)
	at site.nooreleman.app.HomeScreenInstrumentedTest.homeScreenFits390DpWidth(HomeScreenInstrumentedTest.kt:29)
</failure>
    </testcase>
    <testcase name="homeScreenFits428DpWidth" classname="site.nooreleman.app.HomeScreenInstrumentedTest" time="2.134">
      <failure>java.lang.IllegalStateException: site.nooreleman.app.MainActivity@2d82d15 has already set content. If you have populated the Activity with a ComposeView, make sure to call setContent on that ComposeView instead of on the test rule; and make sure that that call to `setContent {}` is done after the ComposeTestRule has run
	at androidx.compose.ui.test.AndroidComposeUiTestEnvironment$AndroidComposeUiTestImpl.setContent(ComposeUiTest.android.kt:1052)
	at androidx.compose.ui.test.junit4.AndroidComposeTestRule.setContent(AndroidComposeTestRule.android.kt:599)
	at site.nooreleman.app.HomeScreenInstrumentedTest.assertHomeFits(HomeScreenInstrumentedTest.kt:35)
	at site.nooreleman.app.HomeScreenInstrumentedTest.homeScreenFits428DpWidth(HomeScreenInstrumentedTest.kt:32)
</failure>
    </testcase>
  </testsuite>
  <testsuite name="site.nooreleman.app.PrayerScreenInstrumentedTest" tests="2" failures="0" errors="0" skipped="0" time="8.088" timestamp="2026-12-22T19:27:34" hostname="localhost">
    <properties>
      <property name="device" value="emulator-5554" />
    </properties>
    <testcase name="changingTheCityChangesTheNameAndTheTimes" classname="site.nooreleman.app.PrayerScreenInstrumentedTest" time="3.966" />
    <testcase name="prayerScreenShowsTodaysTimesForTheSavedCity" classname="site.nooreleman.app.PrayerScreenInstrumentedTest" time="4.122" />
  </testsuite>
</testsuites>
