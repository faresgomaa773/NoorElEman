package site.nooreleman.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import site.nooreleman.app.adhan.AdhanCatalog

/**
 * قائمة أصوات الأذان: «تنبيه» دايمًا موجود، وأي صوت مالوش ترخيص مكتوب مش
 * بيتعرض. التحليل هنا على org.json بتاع أندرويد، فبيشتغل على Robolectric.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AdhanCatalogTest {

    private val full = """
        {"sounds": [
          {"id":"a","name":"صوت أ","file":"adhan/a.m4a","license":"CC0","attribution":"Wikimedia"},
          {"id":"b","name":"صوت ب","file":"adhan/b.m4a","license":"","attribution":"Wikimedia"},
          {"id":"c","name":"صوت ج","file":"adhan/c.m4a","license":"CC BY 4.0","attribution":""},
          {"id":"a","name":"مكرر","file":"adhan/x.m4a","license":"CC0","attribution":"Wikimedia"},
          {"name":"من غير معرّف","file":"adhan/y.m4a","license":"CC0","attribution":"Wikimedia"}
        ]}
    """.trimIndent()

    @Test
    fun notificationIsAlwaysFirst() {
        val result = AdhanCatalog.parse("""{"sounds": []}""")
        assertEquals(1, result.sounds.size)
        assertEquals(AdhanCatalog.NOTIFICATION_ID, result.sounds.first().id)
        assertTrue(result.sounds.first().isNotificationOnly)
        assertTrue(result.dropped.isEmpty())
    }

    @Test
    fun onlySoundsWithALicenseAndAttributionAreListed() {
        val result = AdhanCatalog.parse(full)
        assertEquals(listOf("notification", "a"), result.sounds.map { it.id })
        assertEquals("CC0", result.sounds[1].license)
        assertEquals("Wikimedia", result.sounds[1].attribution)
        assertEquals(
            setOf("مفيش ترخيص مكتوب", "مفيش نسبة للمؤلف", "معرّف مكرر", "معرّف فاضي"),
            result.dropped.map { it.reason }.toSet(),
        )
    }

    @Test
    fun malformedJsonFallsBackToNotificationOnly() {
        val result = AdhanCatalog.parse("not json at all")
        assertEquals(listOf("notification"), result.sounds.map { it.id })
        assertEquals(1, result.dropped.size)
    }

    @Test
    fun resolveFallsBackToNotificationWhenTheIdIsGone() {
        val result = AdhanCatalog.parse(full)
        assertEquals("a", AdhanCatalog.resolve(result.sounds, "a").id)
        assertEquals(AdhanCatalog.NOTIFICATION_ID, AdhanCatalog.resolve(result.sounds, "b").id)
        assertEquals(AdhanCatalog.NOTIFICATION_ID, AdhanCatalog.resolve(result.sounds, null).id)
    }

    @Test
    fun theShippedAssetParses() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val result = AdhanCatalog.load(context)
        assertEquals(AdhanCatalog.NOTIFICATION_ID, result.sounds.first().id)
        // كل صوت في الملف لازم يكون معاه ترخيص ونسبة، وإلا بيتشال ويظهر في dropped.
        assertTrue("أصوات اتشالت من الملف: ${result.dropped}", result.dropped.isEmpty())
        result.sounds.drop(1).forEach { sound ->
            assertTrue(sound.license!!.isNotBlank())
            assertTrue(sound.attribution!!.isNotBlank())
            assertTrue(sound.file!!.isNotBlank())
        }
    }
}
