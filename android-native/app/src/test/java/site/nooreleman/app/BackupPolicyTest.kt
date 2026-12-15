package site.nooreleman.app

import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * المحفوظات وموضع القراءة والمدينة وعدّاد التسبيح كانوا بيطلعوا نسخة احتياطية
 * على سحابة جوجل: المانيفست كان فيه `allowBackup="true"` من غير أي قواعد.
 * الاختبار ده بيثبت إن القواعد موجودة وإن التفضيلات مستثناة من النسخ السحابي.
 */
class BackupPolicyTest {

    private fun moduleDir(): File? {
        var dir: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
        repeat(5) {
            val current = dir ?: return null
            if (File(current, "src/main/AndroidManifest.xml").isFile) return current
            dir = current.parentFile
        }
        return null
    }

    @Test
    fun manifestDeclaresBackupRules() {
        val module = moduleDir()
        assumeTrue("app module not found from ${System.getProperty("user.dir")}", module != null)
        val manifest = File(module!!, "src/main/AndroidManifest.xml").readText()

        assertTrue(
            "Android 12+ needs dataExtractionRules",
            manifest.contains("android:dataExtractionRules=\"@xml/data_extraction_rules\""),
        )
        assertTrue(
            "Android 8-11 needs fullBackupContent",
            manifest.contains("android:fullBackupContent=\"@xml/backup_rules\""),
        )
    }

    @Test
    fun cloudBackupExcludesUsagePreferences() {
        val module = moduleDir()
        assumeTrue("app module not found", module != null)
        val rules = File(module!!, "src/main/res/xml/data_extraction_rules.xml").readText()
        val cloudBackup = rules.substringAfter("<cloud-backup>").substringBefore("</cloud-backup>")

        assertTrue("sharedpref must be excluded from cloud backup", cloudBackup.contains("domain=\"sharedpref\""))
        assertTrue("downloaded audio must be excluded from cloud backup", cloudBackup.contains("quran-audio"))

        val legacy = File(module!!, "src/main/res/xml/backup_rules.xml").readText()
        assertTrue("legacy rules must exclude sharedpref", legacy.contains("domain=\"sharedpref\""))
    }
}
