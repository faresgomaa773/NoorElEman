package site.nooreleman.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import site.nooreleman.app.audio.AyahAudio

/** روابط الصوت: نفس مصدر الموقع، وبرقم الآية في المصحف كله. */
class AyahAudioTest {

    @Test
    fun theUrlIsTheSameSourceTheWebsiteUses() {
        assertEquals(
            "https://cdn.islamic.network/quran/audio/128/ar.husary/1.mp3",
            AyahAudio.url("ar.husary", 1),
        )
        assertEquals(
            "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6236.mp3",
            AyahAudio.url("ar.alafasy", 6236),
        )
    }

    @Test
    fun theDefaultReciterIsTheFirstOne() {
        assertEquals(AyahAudio.RECITERS.first().id, AyahAudio.DEFAULT_RECITER)
        assertEquals("ar.husary", AyahAudio.DEFAULT_RECITER)
    }

    @Test
    fun everyReciterHasAnIdAndAnArabicName() {
        assertTrue(AyahAudio.RECITERS.isNotEmpty())
        AyahAudio.RECITERS.forEach { reciter ->
            assertTrue(reciter.id.isNotBlank())
            assertTrue(reciter.name.isNotBlank())
        }
    }

    @Test
    fun anUnknownReciterFallsBackToItsId() {
        assertEquals("someone", AyahAudio.nameOf("someone"))
        assertEquals("محمود خليل الحصري", AyahAudio.nameOf("ar.husary"))
    }
}
