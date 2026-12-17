package site.nooreleman.app

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import site.nooreleman.app.ui.theme.QuranTextStyle
import java.io.File
import java.security.MessageDigest

/**
 * فحص الخط: هل الرسم في الاختبار بيستخدم خط التطبيق فعلًا، ولا بيقع على خط
 * النظام؟ ولو بيستخدمه، هل النص القرآني مرسوم بخط المصحف ولا بأميري العادي؟
 *
 * لو اللقطات طلعت متطابقة، يبقى الرسم مش دقيق ومينفعش نستنتج منه شكل الجهاز.
 * ولو مختلفة، يبقى اللي بنشوفه في اللقطات هو اللي هيظهر على الجهاز.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-w390dp-h844dp-xxhdpi")
class FontProbeTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val sample = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"
    private val style = mutableStateOf(QuranTextStyle)

    private val quranStyle = TextStyle(
        fontFamily = FontFamily(Font(R.font.amiri_quran, FontWeight.Normal)),
        fontSize = 21.sp,
        lineHeight = 44.sp,
    )
    private val systemStyle = TextStyle(fontSize = 21.sp, lineHeight = 44.sp)

    @Test
    fun theRenderUsesTheAppFontsAndTheyDiffer() {
        rule.setContent {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White)
                    .padding(16.dp)
            ) {
                Text(text = sample, style = style.value, modifier = Modifier.fillMaxWidth())
            }
        }
        rule.waitForIdle()
        val current = capture("probe-current")

        rule.runOnUiThread { style.value = quranStyle }
        rule.waitForIdle()
        val quran = capture("probe-amiri-quran")

        rule.runOnUiThread { style.value = systemStyle }
        rule.waitForIdle()
        val system = capture("probe-system")

        println("PROBE current=${current.md5} bytes=${current.bytes}")
        println("PROBE quran=${quran.md5} bytes=${quran.bytes}")
        println("PROBE system=${system.md5} bytes=${system.bytes}")

        assertTrue(
            "الرسم مش بيستخدم خط التطبيق: الخط الحالي والنظام طلعوا نفس الصورة",
            current.md5 != system.md5
        )
        assertTrue(
            "خط المصحف (amiri_quran) بيرسم نفس الشكل الحالي (amiri_regular)",
            current.md5 != quran.md5
        )
    }

    private data class Shot(val md5: String, val bytes: Int)

    private fun capture(name: String): Shot {
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        val outDir = File("../../ci-results").absoluteFile.apply { mkdirs() }
        val file = File(outDir, "shots390-$name.png")
        file.outputStream().use { stream ->
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, stream)
        }
        val digest = MessageDigest.getInstance("MD5").digest(file.readBytes())
        return Shot(digest.joinToString("") { "%02x".format(it) }, file.length().toInt())
    }
}
