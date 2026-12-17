package site.nooreleman.app

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * بوابة طقم التصميم: أي قيمة تصميم مكتوبة بإيد في شاشة (لون، مقاس خط، مسافة)
 * لازم تكون معروفة في القايمة تحت بسبب مكتوب، وأي زيادة جديدة تفشل.
 *
 * ليه ratchet مش صفر مطلق: الشاشات الحالية فيها قيم مقصودة (بالِت ورق المصحف،
 * مقاسات خط القرآن لكل شاشة، مقاسات القراءة). المطلوب إن العدد **مايزيدش**،
 * وإن أي ملف ينزل تحت المسموح لازم يتحدّث هنا كمان — عشان القايمة ماتبقاش
 * كذب بعد شوية تعديلات.
 *
 * `ui/theme/` و`ui/home/` مش هنا: التوكنز هي المصدر نفسه، والرئيسية ملك شات
 * جي بي تي وممنوع نلمسها.
 */
class DesignTokenGateTest {

    /** الحد المسموح لكل ملف: لون مكتوب بإيد، مقاس خط، ومقاس مسافة أكبر من ٤dp. */
    private data class Allowed(
        val file: String,
        val colors: Int = 0,
        val fontSizes: Int = 0,
        val spacing: Int = 0,
        val why: String,
    )

    private val allowed = listOf(
        Allowed(
            "mushaf/MushafPage.kt",
            colors = 14,
            fontSizes = 1,
            why = "بالِت ورق وحبر المصحف (فاتح/غامق) — مش ألوان تطبيق، ومقصود إنها محلية " +
                "ومقاسة في لقطات المصحف؛ ومقاس رقم الآية جوه الوردة.",
        ),
        Allowed(
            "mushaf/MushafTypography.kt",
            fontSizes = 2,
            why = "مقاس خط المصحف بيتحسب من مقاس الصفحة والقياسات في MushafPageLayoutTest.",
        ),
        Allowed(
            "adhkar/AdhkarScreen.kt",
            fontSizes = 2,
            why = "مقاس نص الذكر (خط القرآن) لكل شاشة — مستني توكن من صاحب التصميم.",
        ),
        Allowed(
            "duas/DuasScreen.kt",
            fontSizes = 2,
            why = "مقاس نص الدعاء — مستني توكن.",
        ),
        Allowed(
            "hadith/HadithScreen.kt",
            fontSizes = 2,
            why = "مقاس نص الحديث — مستني توكن.",
        ),
        Allowed(
            "favorites/FavoritesScreen.kt",
            fontSizes = 2,
            why = "مقاس نص المفضلة — مستني توكن.",
        ),
        Allowed(
            "tasbih/TasbihCounterCard.kt",
            fontSizes = 2,
            spacing = 1,
            why = "مقاس عدّاد التسبيح — مستني توكن.",
        ),
        Allowed(
            "qibla/QiblaDial.kt",
            fontSizes = 1,
            why = "مقاس نص الدرجات على قرص القبلة — مستني توكن.",
        ),
        Allowed(
            "prayer/PrayerScreen.kt",
            fontSizes = 1,
            spacing = 1,
            why = "مقاس سطر مصدر التاريخ الهجري — مستني توكن.",
        ),
        Allowed(
            "quran/ReadingScreen.kt",
            spacing = 17,
            why = "مقاسات شريط القراءة والمصحف؛ الأغلب مسافات صغيرة داخل الشريط.",
        ),
        Allowed(
            "quran/SurahIndexScreen.kt",
            spacing = 2,
            why = "مسافات فهرس السور.",
        ),
        Allowed(
            "navigation/NoorBottomBar.kt",
            spacing = 2,
            why = "مقاس مؤشر النشاط في الناف بار.",
        ),
        Allowed(
            "licenses/LicensesScreen.kt",
            spacing = 1,
            why = "شكل الشارة (badge) في كارت الترخيص.",
        ),
        Allowed(
            "search/SearchScreen.kt",
            spacing = 1,
            why = "مقاس أيقونة مؤشر التحميل.",
        ),
    )

    @Test
    fun screensUseDesignTokensAndNoNewHandWrittenValues() {
        val uiDir = uiSourceDir()
        val problems = mutableListOf<String>()

        val seen = mutableSetOf<String>()
        uiDir.walkTopDown().filter { it.isFile && it.extension == "kt" }.sortedBy { it.path }.forEach { file ->
            val rel = file.relativeTo(uiDir).invariantSeparatorsPath
            if (rel.startsWith("theme/") || rel.startsWith("home/")) return@forEach
            val source = file.readText()
            val colors = COLOR_LITERAL.findAll(source).count()
            val fontSizes = FONT_SIZE.findAll(source).count()
            val spacing = SPACING_LITERAL.findAll(source)
                .map { it.groupValues[1].toFloat() }
                .count { it > 4f }
            val limit = allowed.firstOrNull { it.file == rel }
            if (limit != null) seen += rel
            val allowedColors = limit?.colors ?: 0
            val allowedFont = limit?.fontSizes ?: 0
            val allowedSpacing = limit?.spacing ?: 0
            if (colors > allowedColors) {
                problems += "$rel: ${colors - allowedColors} لون مكتوب بإيد زيادة عن المسموح ($allowedColors)"
            }
            if (fontSizes > allowedFont) {
                problems += "$rel: ${fontSizes - allowedFont} مقاس خط مكتوب بإيد زيادة عن المسموح ($allowedFont)"
            }
            if (spacing > allowedSpacing) {
                problems += "$rel: ${spacing - allowedSpacing} مقاس مسافة (>4dp) زيادة عن المسموح ($allowedSpacing)"
            }
            if (limit != null && colors < limit.colors) {
                problems += "$rel: الألوان قلت (${colors} < ${limit.colors}) — قلّل الحد في القايمة"
            }
            if (limit != null && fontSizes < limit.fontSizes) {
                problems += "$rel: مقاسات الخط قلت (${fontSizes} < ${limit.fontSizes}) — قلّل الحد في القايمة"
            }
            if (limit != null && spacing < limit.spacing) {
                problems += "$rel: مقاسات المسافة قلت (${spacing} < ${limit.spacing}) — قلّل الحد في القايمة"
            }
        }

        allowed.filter { it.file !in seen }.forEach {
            problems += "${it.file}: مذكور في القايمة ومش موجود في الكود — امسحه"
        }

        assertTrue(
            "قيم تصميم مكتوبة بإيد خارج التوكنز:\n" + problems.joinToString("\n"),
            problems.isEmpty(),
        )
    }

    private fun uiSourceDir(): File {
        var dir = File(".").absoluteFile
        repeat(6) {
            val candidate = File(dir, "app/src/main/java/site/nooreleman/app/ui")
            if (candidate.isDirectory) return candidate
            val nested = File(dir, "android-native/app/src/main/java/site/nooreleman/app/ui")
            if (nested.isDirectory) return nested
            dir = dir.parentFile ?: dir
        }
        throw AssertionError("مش لاقي مجلد ui في ${File(".").absolutePath}")
    }

    private companion object {
        val COLOR_LITERAL = Regex("""Color\(0x[0-9A-Fa-f]{8}\)""")
        val FONT_SIZE = Regex("""(?<![\w.])\d+(?:\.\d+)?\.sp\b""")

        /** مسافة/مقاس مكتوب بإيد جوه نداء تخطيط، وبنسيب الهيرلاين (≤4dp) مسموح. */
        val SPACING_LITERAL = Regex(
            """(?:padding|spacedBy|RoundedCornerShape|offset|size|width|height)\([^)]*?(?<![\w.])(\d+(?:\.\d+)?)\.dp""",
        )
    }
}
