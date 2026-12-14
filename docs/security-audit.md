# تدقيق أمان وتقوية — pass 1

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
- deep links: مفيش. الـintent filters: `MAIN`/`LAUNCHER` على MainActivity، و`MediaSessionService` على خدمة `exported="false"`.

## 5) دقة النص الشرعي — مخالفة واحدة

- نص الآية في `ReadingScreen` كامل من غير `maxLines` ✅.
- **مخالفة:** `SurahIndexScreen.kt:340` (نتائج البحث) و`:396` (المحفوظات) بيتعرضوا بـ`maxLines = 2` + Ellipsis، يعني النص القرآني بيتقطع. محتاج قرار: عرض كامل ولا سطور أكتر مع علامة إن فيه باقي.

## 8) الوصول — ملاحظة

7 أيقونات، واحدة `contentDescription = null` (`HomeScreen.kt:232`) ودي زخرفية جنب نص واضح.

## بنود لسه محتاجة شغل

3) حفظ الحالة · 4) ترحيل قاعدة البيانات · 6) التصميم والخطوط والعداد · 7) الأداء والبطارية — وكلها محتاجة قياس على جهاز/إيموليتور مش متاح في البيئة دي.
