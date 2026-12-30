import { ShieldCheck, Smartphone, Server, Trash2, Globe, Ban } from "lucide-react";
import { Layout } from "@/components/Layout";
import { SEO } from "@/components/SEO";
import { PageBreadcrumb } from "@/components/PageBreadcrumb";
import { HOST_KIND_LABELS, PRIVACY_HOSTS, type PrivacyHostKind } from "@/lib/privacy-hosts";

/**
 * سياسة الخصوصية: صفحة ثابتة مطلوبة لـPlay Store وللمستخدم.
 * كل جملة فيها متحققة من الكود: مفيش وعود مش مقاسة.
 * لو اتغير حاجة في التطبيق أو الموقع (تخزين/إرسال)، الجملة بتتغير معاها.
 */

const DEVICE_APP_ITEMS = [
  "المفضلة والعلامات اللي بتحفظها على الآيات والأذكار",
  "عدّاد السبحة وتقدّمك في الأذكار",
  "إعدادات القراءة (حجم الخط وتباعد السطور) وإعدادات المواقيت والتنبيهات",
  "ملفات الصوت اللي بتنزّلها بنفسك للاستماع بدون إنترنت",
];

const DEVICE_WEB_ITEMS = [
  "المدينة اللي بتختارها لحساب المواقيت، ولو وافقت على الوصول لموقعك بتتخزن الإحداثيات في متصفحك نفسه",
  "عدّاد السبحة والمفضلة",
  "جلسة الدخول لو سجلت بحساب (في المتصفح نفسه)",
];

const SERVER_ITEMS = [
  "نتايج الاختبارات والنقاط — وده بيحصل بس لو سجلت دخول بحساب وشاركت في الاختبار",
  "بريدك الإلكتروني اللي بتسجل بيه، عشان تقدر تدخل تاني",
];

const HOST_KIND_ORDER: PrivacyHostKind[] = ["quran", "hadith", "audio", "backend", "link"];

const HOSTS_BY_KIND = HOST_KIND_ORDER.map((kind) => ({
  kind,
  label: HOST_KIND_LABELS[kind],
  hosts: PRIVACY_HOSTS.filter((item) => item.kind === kind),
})).filter((group) => group.hosts.length > 0);

const Section = ({
  icon: Icon,
  title,
  children,
}: {
  icon: typeof ShieldCheck;
  title: string;
  children: React.ReactNode;
}) => (
  <section className="rounded-3xl border border-gold-500/25 bg-card p-5 shadow-soft md:p-7">
    <h2 className="mb-3 flex items-center gap-2 font-display text-xl font-bold text-foreground md:text-2xl">
      <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-emerald-500/10 text-emerald-700 ring-1 ring-inset ring-emerald-600/20 dark:text-emerald-300">
        <Icon className="h-5 w-5" aria-hidden="true" />
      </span>
      {title}
    </h2>
    <div className="space-y-3 text-[15px] leading-relaxed text-muted-foreground">{children}</div>
  </section>
);

const Privacy = () => (
  <Layout>
    <SEO
      title="سياسة الخصوصية | نور الإيمان"
      description="سياسة خصوصية نور الإيمان: مفيش حساب مطلوب، إيه اللي بيتخزن على جهازك، إيه اللي بيتبعت للسيرفر، مفيش إعلانات ومفيش تتبع، وإزاي تمسح بياناتك."
      keywords="سياسة الخصوصية, خصوصية تطبيق نور الإيمان, بيانات المستخدم, نور الإيمان"
      canonicalPath="/privacy"
    />

    <section className="reading-banner relative overflow-hidden text-panel-foreground">
      <div className="absolute inset-0 pattern-arabesque opacity-20" />
      <div className="container relative text-center">
        <PageBreadcrumb items={[{ label: "سياسة الخصوصية" }]} className="mb-5 text-panel-foreground/80" />
        <ShieldCheck className="mx-auto mb-4 h-12 w-12 text-accent" aria-hidden="true" />
        <h1 className="mb-3 font-display text-3xl font-bold sm:text-4xl md:text-5xl">سياسة الخصوصية</h1>
        <p className="mx-auto max-w-2xl text-panel-foreground/85">
          نور الإيمان بيعمل من غير حساب، ومش بيبيع بيانات ولا بيتبع حد. الصفحة دي بتقول بالتفصيل إيه اللي بيتخزن
          وإيه اللي بيتبعت، وإزاي تمسحه.
        </p>
      </div>
    </section>

    <div className="container max-w-3xl space-y-5 py-10 md:space-y-6 md:py-14">
      <Section icon={Ban} title="مفيش حساب مطلوب">
        <p>
          تقدر تقرا الأذكار والأدعية والقرآن، وتستخدم السبحة والمواقيت والقبلة، من غير ما تسجل ولا تدخل أي بيانات.
          حساب الموقع اختياري لحفظ نتائج الاختبارات. ربط Google في تطبيق أندرويد اختياري لمزامنة القراءة.
        </p>
      </Section>

      <Section icon={Smartphone} title="اللي بيتخزن على جهازك (تطبيق أندرويد)">
        <p>التطبيق بيخزن البيانات دي على جهازك بس، ومش بيبعتها لأي مكان:</p>
        <ul className="list-inside list-disc space-y-1.5 pr-1">
          {DEVICE_APP_ITEMS.map((item) => (
            <li key={item}>{item}</li>
          ))}
        </ul>
        <p>نص القرآن نفسه جوه التطبيق (ملف قاعدة بيانات محلي)، فبيشتغل بدون إنترنت.</p>
      </Section>

      <Section icon={Server} title="مزامنة القراءة">
        <p>على أندرويد، ربط Google اختياري في النسخ المفعّلة. يحتفظ الجهاز ببريد الحساب للربط. بعد موافقتك، نرسل اسم القارئ ومعرّفات الملف والختمة والصفحات المسجلة وتواريخها وآخر موضع إلى مجلد التطبيق الخاص في Google Drive. لا تشمل المزامنة الصوت أو الورد. سجّل الخروج على كل أجهزتك لإيقاف المزامنة، ثم احذف بيانات التطبيق المخفية من إدارة التطبيقات في إعدادات Drive إذا أردت حذف النسخة السحابية. ملفات المزامنة التي تختارها يدويًا أو تفعّل تحديثها التلقائي غير مشفّرة، احذفها من مكان حفظها لدى المزوّد الذي اخترته.</p>
      </Section>

      <Section icon={Globe} title="اللي بيتخزن في متصفحك (الموقع)">
        <p>الموقع بيخزن في متصفحك بس:</p>
        <ul className="list-inside list-disc space-y-1.5 pr-1">
          {DEVICE_WEB_ITEMS.map((item) => (
            <li key={item}>{item}</li>
          ))}
        </ul>
        <p>لو مسحت بيانات الموقع من المتصفح، كل ده بيتمسح.</p>
      </Section>

      <Section icon={Server} title="اللي بيتبعت للسيرفر">
        <p>بيانات حساب الموقع تشمل الآتي</p>
        <ul className="list-inside list-disc space-y-1.5 pr-1">
          {SERVER_ITEMS.map((item) => (
            <li key={item}>{item}</li>
          ))}
        </ul>
        <p>
          يمكنك القراءة محليًا دون تفعيل المزامنة.
        </p>
      </Section>

      <Section icon={Globe} title="طلبات الشبكة اللي بتحصل فعلًا">
        <p>
          دي كل المضيفين الخارجيين اللي الكود بيتواصل معاهم، وكل واحد بندرج تحته بيتبعت له إيه. القائمة دي بتتطابق مع
          الكود باختبار بيفشل لو ظهر مضيف جديد مش مذكور.
        </p>
        {HOSTS_BY_KIND.map((group) => (
          <div key={group.kind} className="space-y-1.5">
            <h3 className="text-sm font-semibold text-foreground">{group.label}</h3>
            <ul className="list-inside list-disc space-y-1.5 pr-1">
              {group.hosts.map((item) => (
                <li key={item.host}>
                  <span className="font-semibold text-foreground" dir="ltr">
                    {item.display ?? item.host}
                  </span>{" "}
                  — {item.purpose}
                </li>
              ))}
            </ul>
          </div>
        ))}
        <p>
          سيرفرات الصوت والحديث بتشوف طلب الملف زي أي طلب ويب عادي (زي أي موقع بتفتحه)، ومش بنبعت لها أي بيانات عنك.
        </p>
      </Section>

      <Section icon={Ban} title="مفيش إعلانات ومفيش تتبع">
        <p>
          مفيش إعلانات، ومفيش أدوات تحليل استخدام، ومفيش تتبع عبر المواقع، ومفيش بيع أو مشاركة بيانات مع أي طرف
          تالت لأغراض تسويقية.
        </p>
      </Section>

      <Section icon={Server} title="مين بيستضيف">
        <p>
          الموقع مستضاف على <span className="font-semibold text-foreground">Vercel</span>، والحسابات ونتايج
          الاختبارات على <span className="font-semibold text-foreground">Supabase</span>. الاتنين مزودي خدمات
          استضافة، وبيتعاملوا مع البيانات بالقدر اللازم لتشغيل الخدمة.
        </p>
      </Section>

      <Section icon={Trash2} title="إزاي تمسح بياناتك">
        <ul className="list-inside list-disc space-y-1.5 pr-1">
          <li>
            <span className="font-semibold text-foreground">في التطبيق:</span> إعدادات أندرويد ← التطبيقات ← نور
            الإيمان ← التخزين ← مسح البيانات. أو إلغاء تثبيت التطبيق، وكل حاجة على الجهاز بتروح معاه.
          </li>
          <li>
            <span className="font-semibold text-foreground">في الموقع:</span> امسح بيانات الموقع من إعدادات
            المتصفح، وهيتشال كل اللي متخزن محليًا.
          </li>
          <li>
            <span className="font-semibold text-foreground">بيانات الحساب على السيرفر:</span> لو مسجلتش دخول، مفيش
            أي بيانات ليك على السيرفر من الأساس. لو سجلت وعايز تمسح حسابك ونتايجك، ابعت طلب الحذف من نفس البريد
            اللي سجلت بيه، وهنمسحها.
          </li>
        </ul>
      </Section>

      <Section icon={ShieldCheck} title="الأذونات في تطبيق أندرويد">
        <ul className="list-inside list-disc space-y-1.5 pr-1">
          <li>
            <span className="font-semibold text-foreground">الإنترنت:</span> لتنزيل ملفات التلاوة والاستماع.
          </li>
          <li>
            <span className="font-semibold text-foreground">الإشعارات والمنبّه الدقيق:</span> لتنبيهك بمواعيد
            الصلاة.
          </li>
          <li>
            <span className="font-semibold text-foreground">التشغيل في الخلفية:</span> عشان الصوت يكمل والتنبيهات
            توصل.
          </li>
        </ul>
        <p>التطبيق مش بيطلب الوصول لموقعك ولا لجهات الاتصال ولا للصور.</p>
      </Section>

      <p className="pt-2 text-center text-caption text-muted-foreground">
        الصفحة دي مش بديل عن مراجعة قانونية متخصصة. لو عندك سؤال عن بياناتك، تواصل معانا قبل ما تستخدم حساب.
      </p>
    </div>
  </Layout>
);

export default Privacy;
