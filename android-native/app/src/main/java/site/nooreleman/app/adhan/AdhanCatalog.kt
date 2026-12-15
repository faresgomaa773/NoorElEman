package site.nooreleman.app.adhan

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * قائمة أصوات الأذان اللي بتتعرض في «اختار أذانك».
 *
 * المصدر ملف في الأصول (`assets/adhan/muezzins.json`) فيه كل صوت باسمه وملفه
 * وترخيصه ونسبته. القواعد:
 *
 * - «تنبيه» موجود دايمًا في أول القائمة، ومش محتاج ملف ولا ترخيص.
 * - أي صوت مالوش ترخيص مكتوب **مش بيتعرض**، وبيتسجّل في [AdhanCatalogResult.dropped]
 *   عشان يبان في التقرير بدل ما يختفي في صمت.
 * - ملف مكرر بنفس المعرّف بيتجاهل التاني، والأول هو اللي بيفضل.
 * - ملف مش موجود أو مش JSON صالح = قائمة فيها «تنبيه» بس، من غير رمي استثناء.
 */
object AdhanCatalog {

    /** معرّف «تنبيه»: الإشعار بصوت النظام، من غير أي ملف صوت في الريبو. */
    const val NOTIFICATION_ID = "notification"

    const val ASSET_PATH = "adhan/muezzins.json"

    /** العنصر الافتراضي اللي بيشتغل لحد ما المستخدم يختار صوت. */
    val notification = AdhanSound(id = NOTIFICATION_ID, name = "تنبيه")

    /** صوت اتشال من القائمة، وليه. */
    data class Dropped(val id: String, val reason: String)

    data class AdhanCatalogResult(
        val sounds: List<AdhanSound>,
        val dropped: List<Dropped>,
    ) {
        /** القائمة اللي الشاشة بتعرضها: «تنبيه» الأول وبعده الأصوات المرخّصة. */
        val forDisplay: List<AdhanSound> get() = sounds
    }

    /** بيقرا الملف من الأصول. أي فشل بيرجع «تنبيه» لوحده. */
    fun load(context: Context): AdhanCatalogResult {
        val json = try {
            context.assets.open(ASSET_PATH).bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            return AdhanCatalogResult(listOf(notification), listOf(Dropped(ASSET_PATH, "الملف مش موجود في الأصول")))
        }
        return parse(json)
    }

    /** تحليل نص JSON. مفصول عن [load] عشان الاختبارات تشتغل من غير أصول. */
    fun parse(json: String): AdhanCatalogResult {
        val array = try {
            JSONObject(json).optJSONArray("sounds") ?: JSONArray()
        } catch (e: Exception) {
            return AdhanCatalogResult(listOf(notification), listOf(Dropped("sounds", "JSON مش صالح")))
        }

        val sounds = mutableListOf(notification)
        val dropped = mutableListOf<Dropped>()
        val seen = mutableSetOf(NOTIFICATION_ID)

        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index)
            if (item == null) {
                dropped += Dropped("#$index", "مش كائن JSON")
                continue
            }
            val id = item.optString("id").trim()
            val name = item.optString("name").trim()
            val file = item.optString("file").trim()
            val license = item.optString("license").trim()
            val attribution = item.optString("attribution").trim()

            when {
                id.isEmpty() -> dropped += Dropped("#$index", "معرّف فاضي")
                id in seen -> dropped += Dropped(id, "معرّف مكرر")
                name.isEmpty() -> dropped += Dropped(id, "اسم فاضي")
                file.isEmpty() -> dropped += Dropped(id, "مفيش ملف")
                license.isEmpty() -> dropped += Dropped(id, "مفيش ترخيص مكتوب")
                attribution.isEmpty() -> dropped += Dropped(id, "مفيش نسبة للمؤلف")
                else -> {
                    seen += id
                    sounds += AdhanSound(id, name, file, license, attribution)
                }
            }
        }
        return AdhanCatalogResult(sounds, dropped)
    }

    /** الصوت المختار لو موجود في القائمة، وإلا «تنبيه». */
    fun resolve(sounds: List<AdhanSound>, selectedId: String?): AdhanSound =
        sounds.firstOrNull { it.id == selectedId } ?: notification
}
