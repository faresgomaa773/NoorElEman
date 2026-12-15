# تدقيق أمان وتقوية — pass 1

آخر تحديث: 15 ديسمبر 2026 (بند 5 و9 اتصححوا، وديب لينكس اتأكد إنه لا ينطبق).

الفرع: `hardening/pass-1`. كل بند بحالته: **موجود واتأكد** / **كان ناقص واتعمل** / **لسه**.

## 1) الأسرار في الكود والتاريخ — موجود واتأكد

| الفحص | الأمر | النتيجة |
|---|---|---|
| كوميتات مفحوصة | `git rev-list --all --count` | 93 |
| مفاتيح Google | `git grep -E "AIza[0-9A-Za-z_-]{30,}" $(git rev-list --all)` | 0 |
| مفاتيح Stripe | `sk_live_[0-9A-Za-z]{10,}` | 0 |
| توكنات GitHub | `ghp_[0-9A-Za-z]{20,}` | 0 |
| توكنات Slack | `xox[abprs]-[0-9A-Za-z-]{10,}` | 0 |
| مفاتيح AWS | `AKIA[0-9A-Z]{16}` | 0 |
| مفاتيح خاصة | `BEGIN [A-Z ]*PRIVATE KEY` | 0 |
| keystore/jks/p12/google-services.json | `git ls-files` | 0 |
| `local.properties` | `git ls-files` | غير متتبع + في `android-native/.gitignore` |
| `.env` حقيقي | `git ls-files` | غير موجود؛ `.env.example` بقيم فاضية |

## 2) أمان الشبكة والأذونات — كان ناقص واتعمل (جزئيًا)

- `http://` في الكود: 8 نتائج، كلها XML namespaces أو sitemap schema، ولا طلب شبكة.
- **اتعمل:** `res/xml/network_security_config.xml` (`cleartextTrafficPermitted="false"`) + `usesCleartextTraffic="false"` و`networkSecurityConfig` في الـmanifest.
- الأذونات: `INTERNET` (تلاوة من الشبكة)، `FOREGROUND_SERVICE` و`FOREGROUND_SERVICE_MEDIA_PLAYBACK` (خدمة الصوت). التلاتة مستخدمة فعلاً.
- deep links: **لا ينطبق** — مفيش `intent-filter` للديب لينكس في المانيفست خالص. اللي موجود: `MAIN`/`LAUNCHER` على MainActivity، و`MediaSessionService` على خدمة `exported="false"`. (لو اتضاف ديب لينك بعدين، محتاج `autoVerify` + `assetlinks.json`.)

## 5) دقة النص الشرعي — اتصلح ومحمي باختبار

- نص الآية في `ReadingScreen` كامل من غير `maxLines` ✅.
- نتائج البحث والمحفوظات في `SurahIndexScreen.kt` بقوا بلا `maxLines` (كانوا `maxLines = 2` + Ellipsis) — الكوميت `2faf641`.
- حاجز: `SacredTextTruncationTest.quranTextIsNeverTruncated` بيفشل أي `Text` بيرندر بنمط القرآن (`QuranTextStyle`/`ayahStyle`) وفيه `maxLines` أو `TextOverflow`.
- **إثبات إن الحاجز بيفشل:** حُقن `maxLines = 2` في `ReadingScreen` → الاختبار فشل (`1 test completed, 1 failed`)، واتشال بعدها.

## 9) ترحيل بيانات المستخدم — اتصلح

- `PrefsSchema.migrate()` كان بيعتبر أي ملف فيه بيانات ومن غير `schema_version` إنه **نسخة 1 جاهزة**، فخطوة `migrateToV1` مكانتش بتشتغل عليه أبدًا: مفاتيح المحفوظات القديمة (`2-255`) مكانتش بتتظبط لـ(`2:255`)، وخطوات الخط بره المدى (99) مكانتش بتتقص.
- **اتصلح:** الملف اللي مالوش رقم إصدار بقى يبدأ من 0، فالترقية بتشتغل عليه. الترقية مش بتمسح أي بيانات.
- محمي بـ`PrefsSchemaTest` (4 اختبارات): بيانات قديمة من غير رقم → نسخة 1 والبيانات موجودة، نسخة 99 → متلمسش، تثبيت جديد → نسخة 1، وقيم بره المدى بتتقص مش بتترمي. **إثبات الفشل:** بتعطيل الترحيل، 2 من 4 اختبارات فشلت.

## 8) الوصول — ملاحظة

7 أيقونات، واحدة `contentDescription = null` (`HomeScreen.kt:232`) ودي زخرفية جنب نص واضح.

## بنود لسه محتاجة شغل

3) حفظ الحالة · 4) ترحيل قاعدة البيانات · 6) التصميم والخطوط والعداد · 7) الأداء والبطارية — وكلها محتاجة قياس على جهاز/إيموليتور مش متاح في البيئة دي.
