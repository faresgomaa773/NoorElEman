/**
 * قائمة المضيفين الخارجيين اللي الموقع أو التطبيق بيتواصلوا معاهم فعلًا.
 *
 * دي المصدر الوحيد لصفحة الخصوصية، واختبار `src/test/privacy-hosts.test.ts`
 * بيفشل لو ظهر مضيف في الكود مش موجود هنا، أو مضيف هنا مش موجود في الكود،
 * أو مضيف هنا مش ظاهر في النص المسبق البناء للصفحة.
 *
 * أي مضيف جديد في `src/` أو `android-native/app/src/main/` لازم يتضاف هنا
 * ومعاه جملة بتقول بيتبعت له إيه.
 */
export type PrivacyHostKind = "audio" | "quran" | "hadith" | "backend" | "link";

export interface PrivacyHost {
  /** اسم المضيف كما هو مكتوب في الكود. */
  host: string;
  /** الشكل اللي يظهر للمستخدم، لو مختلف عن اسم المضيف في الكود. */
  display?: string;
  /** إيه اللي بيروح له. */
  purpose: string;
  kind: PrivacyHostKind;
}

export const PRIVACY_HOSTS: PrivacyHost[] = [
  {
    host: "openidconnect.googleapis.com",
    purpose: "التحقق من هوية حساب Google عند ربط مزامنة القراءة في تطبيق أندرويد",
    kind: "backend",
  },
  {
    host: "www.googleapis.com",
    purpose: "مزامنة ملف القراءة مع مجلد التطبيق في Google Drive بعد اختيار الربط على أندرويد",
    kind: "backend",
  },
  {
    host: "cdn.islamic.network",
    purpose: "ملفات تلاوة القرآن (المصدر الأساسي للصوت في الموقع والتطبيق)",
    kind: "audio",
  },
  {
    host: "cdn.mp3quran.net",
    purpose: "ملفات تلاوة بديلة لما المصدر الأساسي ميردّش",
    kind: "audio",
  },
  {
    host: "server7.mp3quran.net",
    purpose: "سيرفر تلاوة بديل",
    kind: "audio",
  },
  {
    host: "server8.mp3quran.net",
    purpose: "سيرفر تلاوة بديل",
    kind: "audio",
  },
  {
    host: "server10.mp3quran.net",
    purpose: "سيرفر تلاوة بديل",
    kind: "audio",
  },
  {
    host: "server11.mp3quran.net",
    purpose: "سيرفر تلاوة بديل",
    kind: "audio",
  },
  {
    host: "server12.mp3quran.net",
    purpose: "سيرفر تلاوة بديل",
    kind: "audio",
  },
  {
    host: "server13.mp3quran.net",
    purpose: "سيرفر تلاوة بديل",
    kind: "audio",
  },
  {
    host: "everyayah.com",
    purpose: "ملفات تلاوة آية بآية",
    kind: "audio",
  },
  {
    host: "download.quranicaudio.com",
    purpose: "ملفات تلاوة بديلة",
    kind: "audio",
  },
  {
    host: "api.alquran.cloud",
    purpose: "نص القرآن الكريم والبحث فيه",
    kind: "quran",
  },
  {
    host: "cdn.jsdelivr.net",
    purpose: "نص كتب الحديث (hadith-api المستضافة على jsDelivr)",
    kind: "hadith",
  },
  {
    host: "supabase.co",
    display: "*.supabase.co (Supabase)",
    purpose: "الحساب الاختياري ونتايج الاختبارات والنقاط — وده بس لو سجلت دخول",
    kind: "backend",
  },
  {
    host: "tanzil.net",
    purpose: "لينك في شاشة التراخيص جوه التطبيق (مصدر نص القرآن) — التطبيق مش بيطلبه",
    kind: "link",
  },
  {
    host: "qurancomplex.gov.sa",
    purpose: "لينك في شاشة التراخيص جوه التطبيق (مصحف المدينة) — التطبيق مش بيطلبه",
    kind: "link",
  },
];

/**
 * مضيفين مش مكتوبين حرفيًا في الكود لأنهم بيجوا من متغيرات بيئة.
 * الاختبار بيتأكد إنهم مذكورين في CSP بتاع vercel.json.
 */
export const ENV_DERIVED_HOSTS: Record<string, string> = {
  "supabase.co": "المشروع بيجي من VITE_SUPABASE_URL وقت البناء، ومسموح صراحة في CSP بتاع vercel.json",
};

/**
 * مضيفين ظاهرين في الكود بس مش مقصد شبكة: مساحات أسماء (namespace) في ملفات
 * XML/JSON-LD، وروابط في تعليقات وتوثيق، وأمثلة في الاختبارات. الاختبار
 * بيتأكد إن أي حاجة مش هنا ومش في PRIVACY_HOSTS بتفشل.
 */
export const NON_NETWORK_HOSTS: Record<string, string> = {
  "nooreleman.site": "موقعنا نفسه (canonical والـsitemap)، مش مقصد طلب",
  "schema.org": "مساحة أسماء JSON-LD، مش طلب شبكة",
  "www.sitemaps.org": "مساحة أسماء sitemap XML، مش طلب شبكة",
  "schemas.android.com": "مساحة أسماء Android XML في الـmanifest",
  "developer.android.com": "لينك توثيق في تعليق",
  "kotlinlang.org": "لينك توثيق في تعليق",
  "junit.org": "لينك توثيق في تعليق",
  "robolectric.org": "لينك توثيق في تعليق",
  "github.com": "لينك في نص التراخيص/التعليقات",
  "local.invalid": "عنوان وهمي في الاختبارات",
};

export const HOST_KIND_LABELS: Record<PrivacyHostKind, string> = {
  audio: "ملفات التلاوة (صوت)",
  quran: "نص القرآن والبحث",
  hadith: "نص كتب الحديث",
  backend: "الحساب والنتائج (اختياري)",
  link: "لينكات بتتفتح في المتصفح (مش طلبات من التطبيق)",
};
