// بيحمّل نفس مصادر البيانات اللي الصفحات بتقرا منها (src/data/*.ts) وقت البناء،
// وبيبني منها بلوكات HTML حقيقية تتكتب في الصفحات المسبقة البناء.
// مفيش أي محتوى جديد بيتكتب هنا: كل نص بييجي من ملفات الموقع نفسها.
import { readFileSync, writeFileSync, mkdirSync } from "node:fs";
import { join, dirname } from "node:path";
import { buildSync } from "esbuild";
import { SURAH_META } from "./surahs.mjs";

const CACHE = join(process.cwd(), "node_modules", ".cache", "prerender-data");

// بنحوّل الـTS لـJS مرة واحدة. الملفات دي فيها `import type` بس، فمفيش اعتماديات وقت التشغيل.
function loadTsModule(relPath) {
  const out = join(CACHE, relPath.replace(/[\\/]/g, "_").replace(/\.ts$/, ".mjs"));
  mkdirSync(dirname(out), { recursive: true });
  buildSync({
    entryPoints: [join(process.cwd(), relPath)],
    outfile: out,
    bundle: true,
    format: "esm",
    platform: "node",
    target: "es2022",
    logLevel: "silent",
  });
  return import(`file://${out}`);
}

const escapeHtml = (value) =>
  String(value ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");

const toArabicDigits = (value) => String(value).replace(/[0-9]/g, (d) => "٠١٢٣٤٥٦٧٨٩"[Number(d)]);

let cache = null;

export async function loadSiteContent() {
  if (cache) return cache;
  const islamic = await loadTsModule("src/data/islamicData.ts");
  const hadith = await loadTsModule("src/data/hadithData.ts");
  const quiz = await loadTsModule("src/data/quizQuestions.ts");
  const site = await loadTsModule("src/lib/site.ts");

  const azkar = islamic.DEFAULT_AZKAR ?? [];
  const duas = islamic.DEFAULT_DUAS ?? [];
  const books = hadith.HADITH_BOOKS ?? [];
  const questions = quiz.DEFAULT_QUESTIONS ?? [];

  cache = {
    hadithSlugs: site.HADITH_CATEGORY_SLUGS ?? {},
    duaSlugs: site.DUA_CATEGORY_SLUGS ?? {},
    hadiths: hadith.DEFAULT_HADITHS ?? [],
    azkar,
    duas,
    books,
    questions,
    azkarByCategory: (category) =>
      azkar.filter((row) => row.category === category).sort((a, b) => (a.display_order ?? 0) - (b.display_order ?? 0)),
    duasByCategory: () => {
      const groups = new Map();
      for (const row of duas) {
        const key = row.category ?? "أدعية";
        if (!groups.has(key)) groups.set(key, []);
        groups.get(key).push(row);
      }
      return [...groups.entries()];
    },
  };
  return cache;
}

// --- بلوكات المحتوى ---------------------------------------------------------

const STYLE = `<style>#prerendered-content{max-width:46rem;margin:1.5rem auto;padding:0 1rem;line-height:1.9}#prerendered-content h2{margin:1.6rem 0 .6rem;font-size:1.25rem}#prerendered-content h3{margin:1.1rem 0 .35rem;font-size:1.05rem}#prerendered-content .dhikr{margin:0 0 1.1rem;padding-inline-start:.9rem;border-inline-start:3px solid #b8892e}#prerendered-content .src{display:block;font-size:.85rem;opacity:.75;margin-top:.25rem}#prerendered-content ul{padding-inline-start:1.4rem}#prerendered-content li{margin:.25rem 0}</style>`;

function wrap(title, body) {
  return `${STYLE}\n<article id="prerendered-content" lang="ar" dir="rtl">\n<h2>${escapeHtml(title)}</h2>\n${body}\n</article>`;
}

export function azkarContent(category, title) {
  const rows = cache.azkarByCategory(category);
  if (!rows.length) return "";
  const items = rows
    .map((row, index) => {
      const repeat = row.repeat_count > 1 ? `<span class="src">التكرار: ${toArabicDigits(row.repeat_count)} مرات</span>` : "";
      const virtue = row.virtue ? `<span class="src">الفضل: ${escapeHtml(row.virtue)}</span>` : "";
      const source = row.source ? `<span class="src">المصدر: ${escapeHtml(row.source)}</span>` : "";
      return `<div class="dhikr"><h3>الذكر ${toArabicDigits(index + 1)}</h3><p>${escapeHtml(row.text)}</p>${virtue}${source}${repeat}</div>`;
    })
    .join("\n");
  return wrap(`${title} — ${toArabicDigits(rows.length)} ذكرًا بالترتيب`, items);
}

export function duasContent() {
  const groups = cache.duasByCategory();
  if (!groups.length) return "";
  const total = cache.duas.length;
  const body = groups
    .map(([category, rows]) => {
      const items = rows
        .map(
          (row) =>
            `<div class="dhikr"><h3>${escapeHtml(row.title)}</h3><p>${escapeHtml(row.text)}</p>${
              row.source ? `<span class="src">المصدر: ${escapeHtml(row.source)}</span>` : ""
            }</div>`
        )
        .join("\n");
      return `<section><h2>${escapeHtml(category)} (${toArabicDigits(rows.length)})</h2>\n${items}</section>`;
    })
    .join("\n");
  return wrap(`الأدعية المأثورة — ${toArabicDigits(total)} دعاءً في ${toArabicDigits(groups.length)} أبواب`, body);
}

export function hadithBooksContent() {
  if (!cache.books.length) return "";
  const items = cache.books
    .map(
      (book) =>
        `<li><strong>${escapeHtml(book.title)}</strong> — ${escapeHtml(book.author ?? "")} (${toArabicDigits(
          book.totalHadiths ?? 0
        )} حديثًا)${book.description ? `<span class="src">${escapeHtml(book.description)}</span>` : ""}</li>`
    )
    .join("\n");
  return wrap(`كتب الحديث الشريف — ${toArabicDigits(cache.books.length)} كتابًا`, `<ul>\n${items}\n</ul>`);
}

export function quranIndexContent() {
  const items = SURAH_META.map(
    (surah) =>
      `<li><a href="/quran/${surah.slug}">سورة ${escapeHtml(surah.name)}</a> — ${toArabicDigits(
        surah.ayahs
      )} آية، ${surah.revelationType === "Meccan" ? "مكية" : "مدنية"}</li>`
  ).join("\n");
  return wrap(`فهرس سور القرآن الكريم — ${toArabicDigits(SURAH_META.length)} سورة`, `<ul>\n${items}\n</ul>`);
}

export function searchContent() {
  const azkarCount = cache.azkar.length;
  const duasCount = cache.duas.length;
  const hadithCount = cache.books.reduce((sum, book) => sum + (book.totalHadiths ?? 0), 0);
  const body = `<p>البحث في نور الإيمان بيشتغل على نص القرآن الكريم بالرسم العثماني، والأذكار، والأدعية المأثورة، والأحاديث النبوية. البحث بيتجاهل التشكيل والهمزات، فتقدر تكتب الكلمة زي ما بتكتبها عادةً.</p>
<ul>
<li>القرآن الكريم — ${toArabicDigits(SURAH_META.length)} سورة كاملة</li>
<li>الأذكار — ${toArabicDigits(azkarCount)} ذكرًا</li>
<li>الأدعية المأثورة — ${toArabicDigits(duasCount)} دعاءً</li>
<li>كتب الحديث — ${toArabicDigits(cache.books.length)} كتابًا، ${toArabicDigits(hadithCount)} حديثًا</li>
</ul>`;
  return wrap("إيه اللي تقدر تبحث فيه", body);
}

// مواقيت الصلاة: أسماء الصلوات ومنهج الحساب، من غير أي رقم.
// الأرقام بتتحسب على جهاز الزائر حسب مدينته (src/lib/local-prayer-times.ts، أم القرى).
export function prayerTimesContent() {
  return wrap(
    "مواقيت الصلاة الخمس",
    `<p>بيعرض نور الإيمان مواقيت الصلوات الخمس: <strong>الفجر</strong> و<strong>الظهر</strong> و<strong>العصر</strong> و<strong>المغرب</strong> و<strong>العشاء</strong>.</p>
<p>المواقيت بتتحسب على جهازك أنت حسب مدينتك اللي بتحددها، على مذهب أم القرى المعتمد في المملكة العربية السعودية. مفيش مواقيت ثابتة بتتحمّل من السيرفر، فلو غيّرت مدينتك بتتغير المواقيت معاها.</p>
<p>المواقيت محسوبة فلكيًا، فراجع توقيت مسجدك المحلي قبل الاعتماد عليها في الصلاة.</p>`
  );
}

export function tasbihContent() {
  return wrap(
    "السبحة الإلكترونية",
    `<p>السبحة الإلكترونية في نور الإيمان بتعدّ لك التسبيح والتحميد والتكبير والتهليل، وبتفضل شغالة من غير إنترنت، وبتفتكر العدّاد لما تقفل الصفحة وتفتحها تاني.</p>
<p>الأذكار اللي بتتقال على السبحة من السنة الصحيحة: «سبحان الله»، «الحمد لله»، «لا إله إلا الله»، «الله أكبر»، و«لا حول ولا قوة إلا بالله».</p>`
  );
}

export function privacyContent() {
  // نفس قائمة المضيفين اللي في src/lib/privacy-hosts.ts — الاختبار
  // src/test/privacy-hosts.test.ts بيفشل لو اتنين منهم اختلفوا.
  const hosts = [
    ["openidconnect.googleapis.com", "التحقق من هوية حساب Google عند ربط مزامنة القراءة على أندرويد"],
    ["www.googleapis.com", "مزامنة القراءة الاختيارية على Google Drive"],
    ["api.alquran.cloud", "نص القرآن الكريم والبحث فيه"],
    ["cdn.jsdelivr.net", "نص كتب الحديث (hadith-api المستضافة على jsDelivr)"],
    ["cdn.islamic.network", "ملفات تلاوة القرآن (المصدر الأساسي)"],
    ["cdn.mp3quran.net", "ملفات تلاوة بديلة"],
    ["server7.mp3quran.net", "سيرفر تلاوة بديل"],
    ["server8.mp3quran.net", "سيرفر تلاوة بديل"],
    ["server10.mp3quran.net", "سيرفر تلاوة بديل"],
    ["server11.mp3quran.net", "سيرفر تلاوة بديل"],
    ["server12.mp3quran.net", "سيرفر تلاوة بديل"],
    ["server13.mp3quran.net", "سيرفر تلاوة بديل"],
    ["everyayah.com", "ملفات تلاوة آية بآية"],
    ["download.quranicaudio.com", "ملفات تلاوة بديلة"],
    ["supabase.co", "الحساب الاختياري ونتايج الاختبارات والنقاط — بس لو سجلت دخول"],
    ["tanzil.net", "لينك في شاشة التراخيص جوه التطبيق (مصدر نص القرآن) — مش طلب من التطبيق"],
    ["qurancomplex.gov.sa", "لينك في شاشة التراخيص جوه التطبيق (مصحف المدينة) — مش طلب من التطبيق"],
  ];
  const hostItems = hosts
    .map(([host, purpose]) => `<li><span class="src" dir="ltr">${escapeHtml(host)}</span> — ${escapeHtml(purpose)}</li>`)
    .join("\n");
  return wrap(
    "سياسة الخصوصية",
    `<p>نور الإيمان بيعمل من غير حساب، ومش بيبيع بيانات ولا بيتبع حد. مفيش إعلانات ومفيش أدوات تحليل استخدام ومفيش تتبع عبر المواقع.</p>
<p>على جهازك (تطبيق أندرويد) بيتخزن: المفضلة والعلامات، عدّاد السبحة وتقدّم الأذكار، إعدادات القراءة والمواقيت والتنبيهات، وملفات الصوت اللي بتنزّلها بنفسك. ونص القرآن جوه التطبيق في قاعدة بيانات محلية، فبيشتغل بدون إنترنت.</p>
<p>في متصفحك (الموقع) بيتخزن: المدينة اللي تختارها للمواقيت، والإحداثيات لو وافقت على الوصول لموقعك، وعدّاد السبحة والمفضلة، وجلسة الدخول لو سجلت بحساب.</p>
<p>على أندرويد، ربط Google اختياري في النسخ المفعّلة. يحتفظ الجهاز ببريد الحساب للربط. بعد موافقتك، نرسل اسم القارئ ومعرّفات الملف والختمة والصفحات المسجلة وتواريخها وآخر موضع إلى مجلد التطبيق الخاص في Google Drive. لا تشمل المزامنة الصوت أو الورد. سجّل الخروج على كل أجهزتك لإيقاف المزامنة، ثم احذف بيانات التطبيق المخفية من إدارة التطبيقات في إعدادات Drive إذا أردت حذف النسخة السحابية. ملفات المزامنة التي تختارها يدويًا أو تفعّل تحديثها التلقائي غير مشفّرة، احذفها من مكان حفظها لدى المزوّد الذي اخترته.</p>
<p>بيانات حساب الموقع الاختياري تشمل بريدك الإلكتروني ونتايج الاختبارات والنقاط، وده بس لو سجلت دخول وشاركت في الاختبار.</p>
<h3>طلبات الشبكة اللي بتحصل فعلًا</h3>
<p>دي كل المضيفين الخارجيين اللي الكود بيتواصل معاهم، وكل واحد بيتبعت له إيه:</p>
<ul>
${hostItems}
</ul>
<p>سيرفرات الصوت والحديث بتشوف طلب الملف زي أي طلب ويب عادي، ومش بنبعت لها أي بيانات عنك.</p>
<p>الاستضافة: الموقع على Vercel، والحسابات ونتايج الاختبارات على Supabase.</p>
<p>لمسح بياناتك: في التطبيق من إعدادات أندرويد ← التطبيقات ← نور الإيمان ← التخزين ← مسح البيانات، أو إلغاء التثبيت. وفي الموقع امسح بيانات الموقع من المتصفح. بيانات الحساب على السيرفر بتتمسح بطلب حذف من نفس البريد اللي سجلت بيه.</p>
<p>أذونات التطبيق: الإنترنت لتنزيل التلاوة، والإشعارات والمنبّه الدقيق للتنبيه بمواعيد الصلاة، والتشغيل في الخلفية لاستمرار الصوت والتنبيهات. التطبيق مش بيطلب الوصول لموقعك ولا لجهات الاتصال ولا للصور.</p>`
  );
}

export function qiblaContent() {
  return wrap(
    "اتجاه القبلة",
    `<p>صفحة القبلة بتحدد اتجاه الكعبة المشرفة من مكانك باستخدام موقع جهازك، وبتديك الزاوية بالدرجة والمسافة التقريبية للمسجد الحرام.</p>
<p>لو المتصفح مش سامح بالوصول لموقعك، تقدر تدوّر على مدينتك يدويًا وتشوف اتجاه القبلة منها.</p>`
  );
}

export function quizContent() {
  const categories = [...new Set(cache.questions.map((q) => q.category).filter(Boolean))];
  const items = categories.map((category) => `<li>${escapeHtml(category)}</li>`).join("\n");
  return wrap(
    "الاختبارات الدينية",
    `<p>الاختبارات في نور الإيمان بتغطي ${toArabicDigits(cache.questions.length)} سؤالًا في ${toArabicDigits(
      categories.length
    )} بابًا، والتصحيح بيحصل على السيرفر مش في المتصفح.</p>\n<ul>\n${items}\n</ul>`
  );
}

// صفحة كتاب حديث: تفاصيل الكتاب وأبوابه، كلها من HADITH_BOOKS.
export function hadithCategoryContent(slug) {
  const meta = cache.hadithSlugs[slug];
  if (!meta) return "";
  const book = cache.books.find((item) => item.slug === slug || item.title === meta.category);
  if (book) {
    const sections = (book.fallbackSections ?? [])
      .map((section) => `<li>${escapeHtml(section.title)} — ${toArabicDigits(section.count ?? 0)} حديثًا</li>`)
      .join("\n");
    const body = `<p>${escapeHtml(book.description ?? "")}</p>
<ul>
<li>المؤلف: ${escapeHtml(book.author ?? "")}${book.deathHijri ? ` (${escapeHtml(book.deathHijri)})` : ""}</li>
<li>عدد الأحاديث: ${toArabicDigits(book.totalHadiths ?? 0)}</li>
<li>عدد الأبواب: ${toArabicDigits(book.totalSections ?? 0)}</li>
${book.gradeSummary ? `<li>الدرجة: ${escapeHtml(book.gradeSummary)}</li>` : ""}
</ul>
${sections ? `<h3>أبواب الكتاب</h3><ul>\n${sections}\n</ul>` : ""}`;
    return wrap(`${book.title} — ${escapeHtml(book.fullTitle ?? "")}`, body);
  }

  const rows = cache.hadiths.filter((item) => item.category === meta.category);
  if (!rows.length) return "";
  const items = rows
    .map(
      (row) =>
        `<div class="dhikr"><h3>${escapeHtml(row.title ?? "")}</h3><p>${escapeHtml(row.text ?? "")}</p>${
          row.narrator ? `<span class="src">الراوي: ${escapeHtml(row.narrator)}</span>` : ""
        }${row.explanation ? `<span class="src">${escapeHtml(row.explanation)}</span>` : ""}</div>`
    )
    .join("\n");
  return wrap(`${meta.category} — ${toArabicDigits(rows.length)} حديثًا`, items);
}

// صفحة باب أدعية: الأدعية اللي في الباب ده من DEFAULT_DUAS.
export function duaCategoryContent(slug) {
  const meta = cache.duaSlugs[slug];
  if (!meta) return "";
  const rows = cache.duas.filter((row) => row.category === meta.category);
  if (!rows.length) return "";
  const items = rows
    .map(
      (row) =>
        `<div class="dhikr"><h3>${escapeHtml(row.title)}</h3><p>${escapeHtml(row.text)}</p>${
          row.source ? `<span class="src">المصدر: ${escapeHtml(row.source)}</span>` : ""
        }</div>`
    )
    .join("\n");
  return wrap(`${meta.category} — ${toArabicDigits(rows.length)} دعاءً`, items);
}
