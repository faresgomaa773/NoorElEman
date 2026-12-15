# تدقيق أمان — pass 2: هجوم على الموقع والتطبيق

> كل بند هنا مربوط بالإصلاح اللي عمله في نفس الـPR. أرقام S1..S9 (أمان) وF1..F3
> (أخطاء وظيفية) هي نفس الأرقام المستخدمة في رسايل الكوميتات وفي اختبارات
> `src/test/security-migrations.test.ts` و`src/test/csp-allowlist.test.ts`
> و`src/test/quiz-answer-key.test.ts` و`src/test/auth-messages.test.ts`.

**التاريخ:** 16 ديسمبر 2026، 12:05 ص
**النطاق:** `main` @ `185f689` (الريبو كامل بتاريخه) + الموقع المنشور `nooreleman.site` + مشروع Supabase `kxwbpvcuzoskiidozhva`
**القاعدة:** قراءة فقط. مفيش أي تعديل على الريبو، مفيش commit/push/PR، وكل اختبار على المنشور كان قراءة أو طلب مرفوض — مفيش كتابة ولا حذف ولا DoS ولا لمس حساب حقيقي.

---

## 1) الملخص التنفيذي

**مفيش ثغرة حرجة** بالمعنى اللي بيسمح باختراق حساب، قراءة بيانات مستخدمين، أو تنفيذ كود. الجدران الأساسية واقفة: RLS شغال على كل الجداول الموجودة، مفيش أسرار في الشجرة ولا في تاريخ git، والأندرويد نضيف في النقاط الحساسة (مفيش WebView، مفيش cleartext، مفيش مكوّنات مصدَّرة زيادة، مفيش لوج).

**أخطر حاجة لقيتها (عالي):** مفتاح إجابات الاختبار كله متاح لأي زائر مجهول. جبت **٤٠/٤٠ إجابة في ٤١ طلب من غير تسجيل دخول**، ونفس المفاتيح موجودة حرفيًا في ملف الجافاسكريبت المنشور. يعني الحماية اللي عملتها migration `20261212093000` للنقاط بتنهار من باب تاني.

**أهم عيب وظيفي:** جداول `azkar` و`duas` مش موجودة في قاعدة بيانات الإنتاج، فلوحة التحكم في المحتوى مش شغالة، والتطبيق بيسقط بصمت على نسخة الحزمة.

**الإجمالي:** ١ عالي، ٢ متوسط، ٦ منخفض، ٣ أخطاء وظيفية. كلهم يتصلحوا في PR واحد صغير.

| # | البند | الخطورة | المكان |
|---|---|---|---|
| S1 | مفتاح إجابات الاختبار مكشوف بالكامل لأي زائر | عالي | `supabase/migrations/20261212093000_quiz_backend_safe.sql:180,362` + `src/data/islamicData.ts:877` |
| S2 | CSP فعليًا مطفية كخط دفاع تاني | متوسط | `vercel.json:25-26` |
| S3 | تسجيل مفتوح بدون CAPTCHA + تعداد إيميلات من رسالة الخطأ | متوسط | `src/pages/Auth.tsx:47` |
| S4 | `submit_quiz_answer` بدون حد للمعدل (تكرار صفوف) | منخفض | `20261212093000_quiz_backend_safe.sql:362` |
| S5 | `allowBackup=true` بدون قواعد نسخ احتياطي | منخفض | `android-native/app/src/main/AndroidManifest.xml:11` |
| S6 | سيرفر التطوير على `0.0.0.0` مع `allowedHosts: true` | منخفض | `vite.config.ts:10,14` |
| S7 | ١١ ثغرة معروفة في dependencies (٢ حرج، ١ عالي) | منخفض (أدوات بناء فقط) | `package-lock.json` |
| S8 | `has_role` قابلة للنداء من anon | منخفض | `20261212093000_quiz_backend_safe.sql` |
| S9 | release بدون تصغير/تشويش | منخفض | `android-native/app/build.gradle.kts:22` |

---

## 2) البنود بالتفصيل

### S1 — مفتاح إجابات الاختبار مكشوف بالكامل لأي زائر مجهول  `عالي`

**المكان:**
- `supabase/migrations/20261212093000_quiz_backend_safe.sql:362` — `grant execute on function public.submit_quiz_answer(uuid, text) to anon, authenticated;`
- نفس الملف `:180` — `grant execute on function public.get_public_questions() to public;`
- `src/data/islamicData.ts:877` — `DEFAULT_QUESTIONS` وفيه ٤٠ سطر `correct_answer`

**طريقة الاستغلال (اتجربت فعليًا على المنشور، من غير تسجيل دخول):**
1. `POST /rest/v1/rpc/get_public_questions` بمفتاح anon المنشور → بيرجّع الـ٤٠ سؤال بمعرّفاتهم، ومعاهم حقل `explanation` اللي بيقول الإجابة بنصه.
2. لكل معرّف: `POST /rest/v1/rpc/submit_quiz_answer {"_question_id":"<id>","_selected_answer":"a"}` → بيرجّع `correct_answer` مباشرة.
3. النتيجة: `answers recovered: 40` — التوزيع `{b:20, a:12, c:7, d:1}`.
4. الباب التالت: الإجابات الـ٤٠ كلها موجودة نصًّا في `/assets/index-*.js` المنشور (`correct_answer` اتكررت ٤٣ مرة في الحزمة).

**التأثير:** أي حد يجاوب ١٠٠٪ ويجمع نقاط كاملة. `submit_quiz_answer` بتمنع تكرار النقطة لنفس السؤال، لكن مش بتمنع إن اللاعب يعرف الإجابة قبل ما يختار. النقاط دلوقتي مش بتغذّي حاجة ظاهرة (الليدربورد اتشال)، فالأثر الحقيقي محدود — **وبس أول ما ترجّع ليدربورد أو أي ترتيب، البند ده يبقى حرج فورًا**.

**الإصلاح المقترح (migration جديدة):**
```sql
-- 1) مفيش إجابة صح تطلع لحد قبل ما يجاوب
create or replace function public.get_public_questions() ... -- من غير explanation
revoke execute on function public.submit_quiz_answer(uuid, text) from anon;
-- 2) anon يجاوب من غير ما يشوف المفتاح
--    إما نسخة منفصلة للزائر بترجّع is_correct بس، أو نطلب تسجيل دخول للاختبار
```
و**الأهم:** بلاش `correct_answer` في `DEFAULT_QUESTIONS` اللي بتتبني في الحزمة. التصحيح المحلي (fallback) بيحتاج المفتاح، فالحل الصح إن اللعب بدون حساب يبقى "تدريب" من غير نقاط ولا تصحيح من العميل — أو يتشال خالص ويعتمد على السيرفر.

---

### S2 — CSP فعليًا مطفية كخط دفاع تاني  `متوسط`

**المكان:** `vercel.json:25-26`
```
script-src 'self' 'unsafe-inline'; connect-src 'self' https: wss:
```
**التأثير:** `connect-src https:` معناها إن أي XSS مستقبلي (أو مكتبة مخترقة) تقدر تبعت توكن الجلسة من `localStorage` لأي سيرفر على الإنترنت. و`'unsafe-inline'` بتخلي حماية السكربتات شكلية.

**ملاحظة مهمة:** دلوقتي **مفيش XSS** — فحصت الشجرة كلها: صفر `dangerouslySetInnerHTML`، صفر `innerHTML`، صفر `eval`. فالبند ده "شبكة أمان ناقصة" مش ثغرة قايمة.

**الإصلاح:** `connect-src 'self' https://<project>.supabase.co https://api.alquran.cloud https://cdn.islamic.network https://cdn.mp3quran.net https://everyayah.com`، و`script-src 'self'` مع nonce للسكربت الوحيد اللي في `index.html` (JSON-LD بيتنقل لـ`<script type="application/ld+json">` بمفتاح ثابت أو nonce).

---

### S3 — تسجيل مفتوح بدون CAPTCHA + تعداد إيميلات  `متوسط`

**المكان:** `src/pages/Auth.tsx:47` + إعدادات المشروع (`disable_signup: false`, `mailer_autoconfirm: false`).
**الاستغلال:** `formatAuthError` بترجّع "هذا البريد الإلكتروني مسجّل بالفعل" لما Supabase تقول `already registered`. يعني سكربت بسيط يعرف أي إيميل عنده حساب على الموقع. وكمان مفيش CAPTCHA، فأي حد يقدر يولّد حسابات بالجملة ويستهلك حصة إيميلات التأكيد.
**التأثير:** تعداد مستخدمين + إغراق التسجيل (بيأثر على حصة الإيميل ويوقف تسجيل مستخدمين حقيقيين).
**الإصلاح:** رسالة موحّدة ("لو الإيميل ده مش مسجّل هتلاقي رسالة تأكيد")، وتشغيل CAPTCHA في Supabase Auth (Turnstile/hCaptcha)، وتحديد معدل على `/auth`.

---

### S4 — `submit_quiz_answer` بدون حد للمعدل  `منخفض`

كل نداء من مستخدم مسجّل بيدخل صف في `quiz_attempts`. مفيش حد لعدد النداءات، فسكربت بحساب واحد يقدر يضخّم الجدول (تضخيم تخزين بطيء).
**الإصلاح:** حد أقصى للصفوف لكل مستخدم/سؤال، أو `rate limit` على مستوى الـRPC، أو حذف الصفوف الخاطئة بعد فترة.

---

### S5 — `allowBackup=true` بدون قواعد  `منخفض`

**المكان:** `android-native/app/src/main/AndroidManifest.xml:11`
مفيش `dataExtractionRules` (أندرويد ١٢+) ولا `fullBackupContent`. يعني المحفوظات، موضع القراءة، المدينة المختارة للمواقيت، وعدّاد التسبيح بيروحوا نسخة احتياطية على سحابة جوجل، وينفع تترجع على جهاز تاني.
**ملاحظة:** مفيش توكنات ولا كلمات مرور في تفضيلات التطبيق (فحصت `ReadingPreferences`/`Bookmarks`/`PrayerPreferences`/`TasbihCounter` — كلها بيانات قراءة محلية). فالتأثير خصوصية بسيطة، مش تسريب أسرار.
**الإصلاح:** `<data-extraction-rules>` تستثني `prayer`/`bookmarks`، أو `allowBackup="false"` لو النسخ مش مطلوب.

---

### S6 — سيرفر التطوير مفتوح على الشبكة  `منخفض`

**المكان:** `vite.config.ts:10` (`host: "0.0.0.0"`) و`:14` (`allowedHosts: true`)
الكومبو ده بيعرّض سيرفر التطوير لأي جهاز على نفس الشبكة، ومعاه ثغرات قراءة ملفات معروفة في Vite dev server. مش بيأثر على الإنتاج (المنشور ستاتيك على Vercel)، لكنه خطر لو حد شغّل `npm run dev` على شبكة مشتركة أو Wi-Fi عام.
**الإصلاح:** `host: "127.0.0.1"` أو `allowedHosts: ['localhost']`.

---

### S7 — ثغرات معروفة في dependencies  `منخفض` (أدوات بناء فقط)

`npm audit` على `package-lock.json`: **١١ ثغرة — ٢ حرج، ١ عالي، ٨ متوسط**.
- `vitest 3.2.7` / `tinypool 1.1.1` (حرج): prototype pollution → RCE في الـworker.
- `vite 5.4.21` (عالي): path traversal في معالجة `.map`، ومشاكل `launch-editor`.
- الباقي متوسط: `esbuild 0.21.5`, `glob`, `minimatch`, `postcss-selector-parser`, `workbox-build`.

**التأثير الحقيقي:** كلهم `devDependencies` — مش بيوصلوا للمستخدم في الحزمة المنشورة. الخطر يبقى لو الـCI بيشغّل اختبارات على كود من PR خارجي. **مش مستعجل، ومش بيأثر على الزوار.**

---

### S8 — `has_role` قابلة للنداء من anon  `منخفض`

`POST /rest/v1/rpc/has_role` بـanon بترجّع `false` بدل ما ترفض. أوراكل بسيطة (هل المستخدم الفلاني أدمن؟) لكن محتاجة معرّف مستخدم، ومعرّفات المستخدمين مخفية بـRLS. أثر عملي ≈ صفر. **الإصلاح:** `revoke execute ... from anon`.

### S9 — release بدون تصغير  `منخفض`

`isMinifyEnabled = false` في `build.gradle.kts:22` مع `proguard-rules.pro` فاضي. مفيش مفاتيح ولا أسرار في الـAPK (فحصت — التطبيق كله بيانات محلية + روابط CDN ثابتة)، فالفايدة تشويش بس. **الإصلاح:** تفعيل R8 للـrelease.

---

## 3) أخطاء وظيفية (مش أمنية)

### F1 — جداول المحتوى مش موجودة في الإنتاج، ولوحة التحكم معطّلة  `عالي وظيفيًا`
`GET /rest/v1/azkar` و`/rest/v1/duas` بيرجعوا `404 PGRST205: Could not find the table 'public.azkar' in the schema cache`. يعني:
- تبويب الأذكار والأدعية في `/admin` بيقرأ من جداول مش موجودة → القوائم فاضية، والإضافة/التعديل هتفشل.
- الموقع بيعرض المحتوى من الحزمة (`DEFAULT_AZKAR`/`DEFAULT_DUAS`) فالمستخدم مش شايف مشكلة — العطل مخفي تمامًا عن الزائر وواضح بس للي بيحاول يعدّل.
**الإصلاح:** تشغيل `20261212093000_quiz_backend_safe.sql` مش كفاية — محتاج migration تنشئ `azkar` و`duas` (نفس تعريف `20260423083059`)، أو تشغيل الـseed من `scripts/export-content-sql.mjs`.

### F2 — إحصائيات لوحة التحكم غلط
`Admin.tsx:40` بتقرأ `profiles.select("*")` كلها عشان تحسب عدد المستخدمين والنقاط، لكن سياسة `profiles` بتسمح للمستخدم يقرأ صفه هو بس → الأدمن بيشوف مستخدم واحد بس (نفسه) وإجمالي نقاطه. محتاج RPC إداري `security definer` بيتحقق من `has_role` (زي `admin_get_questions`).

### F3 — مرجع Supabase قديم في الموقع والإعدادات
`index.html:23-24` بيعمل `dns-prefetch` و`preconnect` لـ`xqthflomjeqpkhahzkbx.supabase.co`، و`supabase/config.toml:1` نفس المعرّف، بينما الحزمة المنشورة بتتكلم مع `kxwbpvcuzoskiidozhva`. يعني الموقع بيفتح اتصال بمشروع مش مستخدم، والمشروع القديم **لسه شغال** (ردّ `401` مش `404`). مش ثغرة بحد ذاته، بس ده مشروع ظل شغال من غير سبب.
**الإصلاح:** تحديث السطرين في `index.html` و`config.toml`، وقفل/حذف المشروع القديم من لوحة Supabase.

---

## 4) اللي هجمت عليه وطلع نضيف (بإثبات)

عشان التقرير يبقى مفيد زي ما هو صادق، دي الحاجات اللي جرّبتها وطلعت سليمة:

**الويب / Supabase (اتجرب على المنشور):**
- قراءة `questions` مباشرة بـanon (بما فيها `correct_answer`) → `[]` (RLS واقف).
- قراءة `profiles` / `user_roles` / `quiz_attempts` بـanon → `[]`.
- إدخال بـanon في `quiz_attempts` و`user_roles` → `42501 new row violates row-level security policy`.
- `admin_get_questions` بـanon → `Access denied`.
- فحص ٢٣ اسم جدول محتمل → مفيش جدول واحد مكشوف؛ الموجود بس الـ٤ المحمية.
- Storage buckets → `[]` (مفيش bucket عام).
- `/assets/*.js.map` → `403` (السورس ماب مش منشور).
- الهيدرز: HSTS + `nosniff` + `X-Frame-Options: DENY` + `frame-ancestors 'none'` + `Referrer-Policy` + `Permissions-Policy` كلهم موجودين.
- الشجرة: صفر `dangerouslySetInnerHTML` / `innerHTML` / `eval` / `new Function` / `document.write`، وصفر `target="_blank"` بدون `rel`.
- تاريخ git كامل (٤٠٥٧ object، كل الفروع): بحث عن `service_role`، `sk_live`، `AKIA…`، مفاتيح خاصة، `postgres://`، JWT → **صفر** (الوحيد اللي ظهر هو نص الـregex جوه `docs/security-audit.md` نفسه). مفيش `.env` حقيقي اتكوميت، و`.env.example` بقيم فاضية.

**الأندرويد:**
- `AndroidManifest.xml`: مفيش `WebView` خالص (Compose native)، مكوّن مصدَّر واحد بس هو الـlauncher، الخدمة `exported="false"`، مفيش deep links ولا `intent-filter` لـVIEW.
- الشبكة: `usesCleartextTraffic="false"` + `network_security_config` بيمنع cleartext ويثق في شهادات النظام بس.
- الصلاحيات: ٣ بس (`INTERNET`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`) وكلها مستخدمة.
- SQL: كل الاستعلامات في `QuranDatabase.kt` بباراميترات `?`، مفيش interpolation.
- مفيش أي `Log.*` ولا `println` في كود الإنتاج.
- أسماء ملفات التنزيل من `globalAyahNumber` (رقم)، مش من URL → مفيش path traversal.
- `PendingIntent` في خدمة الصوت بـ`FLAG_IMMUTABLE`.
- مفيش مفاتيح مدفونة في الكود (روابط CDN ثابتة بس).

---

## 5) اللي ماتجربش (بصراحة)

- **مسارات المستخدم المسجّل:** ماقدرتش أختبر RLS كـ`authenticated` من غير ما أنشئ حساب حقيقي (وده كتابة في قاعدة بياناتك). كل استنتاجاتي عن المسارات دي من نص السياسات في الميجريشنز.
- **تحديد المعدل:** ماعملتش أي اختبار إغراق (ممنوع DoS)، فغياب الحدود استنتاجه من الكود وإعدادات Supabase مش من قياس.
- **الأندرويد على جهاز:** فحص ستاتيك للكود والمانيفست، مش بناء APK ولا تشغيل على جهاز/إيموليتور.
- **Vercel preview deployments:** ماقدرتش أعدّدها، فمش عارف لو فيه نسخ معاينة قديمة مفتوحة.
