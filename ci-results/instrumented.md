# نتيجة جوب instrumented

- الكوميت: c8b8d6080618e81dee28381038b46107c134eee7
- وقت التشغيل: 2026-12-24 08:44 UTC

## الاختبارات
- TEST-ci34(AVD) - 14.xml: tests="10" failures="1" errors="0" skipped="0"

## الاختبارات الفاشلة
      <failure>java.lang.IllegalStateException: الحركات مش على حروفها: النسبة 0.500 أقل من 0.9 (marks=16 letters=7 attached=0.500 belowBaseline=1 inkHeight=57)
	at site.nooreleman.app.MarksAttachmentTest.assertMarksOnLetters(MarksAttachmentTest.kt:66)
	at site.nooreleman.app.MarksAttachmentTest.contentStyleDrawsMarksOnTheirLetters(MarksAttachmentTest.kt:45)
</failure>
    </testcase>
  </testsuite>
  <testsuite name="site.nooreleman.app.PrayerScreenInstrumentedTest" tests="2" failures="0" errors="0" skipped="0" time="9.874" timestamp="2026-12-24T08:32:41" hostname="localhost">
    <properties>
      <property name="device" value="emulator-5554" />
    </properties>
    <testcase name="changingTheCityChangesTheNameAndTheTimes" classname="site.nooreleman.app.PrayerScreenInstrumentedTest" time="6.078" />
    <testcase name="prayerScreenShowsTodaysTimesForTheSavedCity" classname="site.nooreleman.app.PrayerScreenInstrumentedTest" time="3.796" />
  </testsuite>
</testsuites>
