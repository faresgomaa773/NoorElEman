# نتيجة جوب instrumented

- الكوميت: 30611d00c71891a7ce062c6a3bd79aa1112863a9
- وقت التشغيل: 2026-12-21 19:32 UTC

## الاختبارات
- TEST-ci34(AVD) - 14.xml: tests="8" failures="3" errors="0" skipped="0"

## الاختبارات الفاشلة
      <failure>java.lang.AssertionError: Assert failed: The component with TestTag = 'home-pill-quran' is not displayed!
	at androidx.compose.ui.test.AssertionsKt.assertIsDisplayed(Assertions.kt:35)
	at site.nooreleman.app.HomeScreenInstrumentedTest.assertHomeFits(HomeScreenInstrumentedTest.kt:55)
	at site.nooreleman.app.HomeScreenInstrumentedTest.homeScreenFits360DpWidth(HomeScreenInstrumentedTest.kt:33)
</failure>
    </testcase>
    <testcase name="homeScreenFits390DpWidth" classname="site.nooreleman.app.HomeScreenInstrumentedTest" time="2.431">
      <failure>java.lang.AssertionError: Assert failed: The component with TestTag = 'home-pill-quran' is not displayed!
	at androidx.compose.ui.test.AssertionsKt.assertIsDisplayed(Assertions.kt:35)
	at site.nooreleman.app.HomeScreenInstrumentedTest.assertHomeFits(HomeScreenInstrumentedTest.kt:55)
	at site.nooreleman.app.HomeScreenInstrumentedTest.homeScreenFits390DpWidth(HomeScreenInstrumentedTest.kt:36)
</failure>
    </testcase>
    <testcase name="homeScreenFits428DpWidth" classname="site.nooreleman.app.HomeScreenInstrumentedTest" time="2.683">
      <failure>java.lang.AssertionError: Assert failed: The component with TestTag = 'home-pill-quran' is not displayed!
	at androidx.compose.ui.test.AssertionsKt.assertIsDisplayed(Assertions.kt:35)
	at site.nooreleman.app.HomeScreenInstrumentedTest.assertHomeFits(HomeScreenInstrumentedTest.kt:55)
	at site.nooreleman.app.HomeScreenInstrumentedTest.homeScreenFits428DpWidth(HomeScreenInstrumentedTest.kt:39)
</failure>
    </testcase>
  </testsuite>
  <testsuite name="site.nooreleman.app.PrayerScreenInstrumentedTest" tests="2" failures="0" errors="0" skipped="0" time="7.312" timestamp="2026-12-21T19:31:02" hostname="localhost">
    <properties>
      <property name="device" value="emulator-5554" />
    </properties>
    <testcase name="changingTheCityChangesTheNameAndTheTimes" classname="site.nooreleman.app.PrayerScreenInstrumentedTest" time="4.581" />
    <testcase name="prayerScreenShowsTodaysTimesForTheSavedCity" classname="site.nooreleman.app.PrayerScreenInstrumentedTest" time="2.731" />
  </testsuite>
</testsuites>
