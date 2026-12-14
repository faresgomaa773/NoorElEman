import { SEO } from "@/components/SEO";
import { HOME_FAQS, POPULAR_SURAHS, DUA_CATEGORY_SLUGS, HADITH_CATEGORY_SLUGS } from "@/lib/site";
import { Link } from "react-router-dom";
import {
  Sun,
  Moon,
  BookMarked,
  ScrollText,
  BookOpen,
  Trophy,
  Sparkles,
  ArrowLeft,
  Calendar,
  CircleDot,
  Heart,
  HelpCircle,
} from "lucide-react";
import { Button } from "@/components/ui/button";
import { Layout } from "@/components/Layout";
import { DailyDhikrCard } from "@/components/DailyDhikrCard";
import { WirdCard } from "@/components/WirdCard";
import { PrayerTimesHero } from "@/components/PrayerTimesHero";
import { SmartLink } from "@/components/SmartLink";
import { MobileTabBar } from "@/components/MobileTabBar";

const features = [
  { to: "/morning", title: "أذكار الصباح", desc: "احفظ يومك بأذكار الصباح المباركة مكتوبة كاملة من حصن المسلم", icon: Sun },
  { to: "/evening", title: "أذكار المساء", desc: "اختم يومك بذكر الله والاستغفار مع عدّاد التكرار التفاعلي", icon: Moon },
  { to: "/duas", title: "الأدعية المأثورة", desc: "أدعية صحيحة من القرآن والسنة للفرج والرزق والشفاء والاستغفار", icon: BookMarked },
  { to: "/hadith", title: "كتب الحديث الشريف", desc: "الكتب التسعة ودواوين السنة كاملة: البخاري ومسلم والسنن والموطأ", icon: ScrollText },
  { to: "/quran", title: "القرآن الكريم", desc: "القرآن كاملاً بالرسم العثماني مع التلاوة ووضع القراءة المريح", icon: BookOpen },
  { to: "/tasbih", title: "السبحة الإلكترونية", desc: "سبّح واذكر الله وتابع مجموع تسبيحاتك اليومية بسهولة", icon: CircleDot },
  { to: "/favorites", title: "مفضلتك", desc: "الأذكار والأدعية والأحاديث التي حفظتها للرجوع السريع في أي وقت", icon: Heart },
  { to: "/quiz", title: "الاختبارات الدينية", desc: "اختبر معلوماتك الإسلامية في القرآن والسيرة والفقه واجمع النقاط", icon: Trophy },
  { to: "/profile", title: "حسابي ونقاطي", desc: "تابع تقدمك وإحصائيات إجاباتك ونقاطك في الاختبارات", icon: Sparkles },
];

/** الوجهات الأربع اللي بيفتحها القارئ كل يوم، في صف واحد فوق. */
const quickTiles = [
  { to: "/morning", label: "أذكار الصباح", icon: Sun },
  { to: "/quran", label: "القرآن", icon: BookOpen },
  { to: "/tasbih", label: "السبحة", icon: CircleDot },
  { to: "/profile", label: "حسابي", icon: Sparkles },
];

const dailyVerses = [
  { text: "﴿ الَّذِينَ آمَنُوا وَتَطْمَئِنُّ قُلُوبُهُم بِذِكْرِ اللَّهِ ۗ أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ ﴾", ref: "سورة الرعد - آية 28" },
  { text: "﴿ وَمَن يَتَّقِ اللَّهَ يَجْعَل لَّهُ مَخْرَجًا ۝ وَيَرْزُقْهُ مِنْ حَيْثُ لَا يَحْتَسِبُ ﴾", ref: "سورة الطلاق - 2-3" },
  { text: "﴿ إِنَّ مَعَ الْعُسْرِ يُسْرًا ﴾", ref: "سورة الشرح - آية 6" },
  { text: "﴿ وَبَشِّرِ الصَّابِرِينَ ﴾", ref: "سورة البقرة - آية 155" },
  { text: "﴿ وَاذْكُر رَّبَّكَ كَثِيرًا وَسَبِّحْ بِالْعَشِيِّ وَالْإِبْكَارِ ﴾", ref: "سورة آل عمران - آية 41" },
  { text: "﴿ فَاذْكُرُونِي أَذْكُرْكُمْ وَاشْكُرُوا لِي وَلَا تَكْفُرُونِ ﴾", ref: "سورة البقرة - آية 152" },
  { text: "﴿ وَمَن يَتَوَكَّلْ عَلَى اللَّهِ فَهُوَ حَسْبُهُ ﴾", ref: "سورة الطلاق - آية 3" },
  { text: "﴿ ادْعُونِي أَسْتَجِبْ لَكُمْ ﴾", ref: "سورة غافر - آية 60" },
  { text: "﴿ وَإِذَا سَأَلَكَ عِبَادِي عَنِّي فَإِنِّي قَرِيبٌ ۖ أُجِيبُ دَعْوَةَ الدَّاعِ إِذَا دَعَانِ ﴾", ref: "سورة البقرة - آية 186" },
  { text: "﴿ قُلْ يَا عِبَادِيَ الَّذِينَ أَسْرَفُوا عَلَىٰ أَنفُسِهِمْ لَا تَقْنَطُوا مِن رَّحْمَةِ اللَّهِ ﴾", ref: "سورة الزمر - آية 53" },
  { text: "﴿ وَاللَّهُ خَيْرُ الرَّازِقِينَ ﴾", ref: "سورة الجمعة - آية 11" },
  { text: "﴿ حَسْبُنَا اللَّهُ وَنِعْمَ الْوَكِيلُ ﴾", ref: "سورة آل عمران - آية 173" },
  { text: "﴿ وَقُل رَّبِّ زِدْنِي عِلْمًا ﴾", ref: "سورة طه - آية 114" },
  { text: "﴿ إِنَّ اللَّهَ مَعَ الصَّابِرِينَ ﴾", ref: "سورة البقرة - آية 153" },
  { text: "﴿ وَلَا تَيْأَسُوا مِن رَّوْحِ اللَّهِ ۖ إِنَّهُ لَا يَيْأَسُ مِن رَّوْحِ اللَّهِ إِلَّا الْقَوْمُ الْكَافِرُونَ ﴾", ref: "سورة يوسف - آية 87" },
  { text: "﴿ وَعَسَىٰ أَن تَكْرَهُوا شَيْئًا وَهُوَ خَيْرٌ لَّكُمْ ﴾", ref: "سورة البقرة - آية 216" },
  { text: "﴿ إِنَّ اللَّهَ يُحِبُّ الْمُحْسِنِينَ ﴾", ref: "سورة البقرة - آية 195" },
  { text: "﴿ وَاللَّهُ يُحِبُّ الصَّابِرِينَ ﴾", ref: "سورة آل عمران - آية 146" },
  { text: "﴿ وَتَوَكَّلْ عَلَى الْحَيِّ الَّذِي لَا يَمُوتُ وَسَبِّحْ بِحَمْدِهِ ﴾", ref: "سورة الفرقان - آية 58" },
  { text: "﴿ فَإِنَّ مَعَ الْعُسْرِ يُسْرًا ۝ إِنَّ مَعَ الْعُسْرِ يُسْرًا ﴾", ref: "سورة الشرح - 5-6" },
  { text: "﴿ وَمَا تَوْفِيقِي إِلَّا بِاللَّهِ ۚ عَلَيْهِ تَوَكَّلْتُ وَإِلَيْهِ أُنِيبُ ﴾", ref: "سورة هود - آية 88" },
  { text: "﴿ رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ ﴾", ref: "سورة البقرة - آية 201" },
  { text: "﴿ وَأَن لَّيْسَ لِلْإِنسَانِ إِلَّا مَا سَعَىٰ ﴾", ref: "سورة النجم - آية 39" },
  { text: "﴿ إِنَّ الَّذِينَ آمَنُوا وَعَمِلُوا الصَّالِحَاتِ سَيَجْعَلُ لَهُمُ الرَّحْمَٰنُ وُدًّا ﴾", ref: "سورة مريم - آية 96" },
  { text: "﴿ وَسَارِعُوا إِلَىٰ مَغْفِرَةٍ مِّن رَّبِّكُمْ وَجَنَّةٍ عَرْضُهَا السَّمَاوَاتُ وَالْأَرْضُ ﴾", ref: "سورة آل عمران - آية 133" },
  { text: "﴿ وَهُوَ مَعَكُمْ أَيْنَ مَا كُنتُمْ ۚ وَاللَّهُ بِمَا تَعْمَلُونَ بَصِيرٌ ﴾", ref: "سورة الحديد - آية 4" },
  { text: "﴿ إِنَّمَا أَمْرُهُ إِذَا أَرَادَ شَيْئًا أَن يَقُولَ لَهُ كُن فَيَكُونُ ﴾", ref: "سورة يس - آية 82" },
  { text: "﴿ وَمَن يَعْمَلْ مِثْقَالَ ذَرَّةٍ خَيْرًا يَرَهُ ﴾", ref: "سورة الزلزلة - آية 7" },
  { text: "﴿ وَبَشِّرِ الَّذِينَ آمَنُوا أَنَّ لَهُمْ قَدَمَ صِدْقٍ عِندَ رَبِّهِمْ ﴾", ref: "سورة يونس - آية 2" },
  { text: "﴿ كُلُّ نَفْسٍ ذَائِقَةُ الْمَوْتِ ۗ وَإِنَّمَا تُوَفَّوْنَ أُجُورَكُمْ يَوْمَ الْقِيَامَةِ ﴾", ref: "سورة آل عمران - آية 185" },
];

// يتغيّر بشكل يومي اعتماداً على تاريخ اليوم الكامل
const getDailyVerse = () => {
  const today = new Date();
  const seed = today.getFullYear() * 372 + (today.getMonth() + 1) * 31 + today.getDate();
  return dailyVerses[seed % dailyVerses.length];
};

const getHijriToday = () => {
  const now = new Date();
  try {
    return new Intl.DateTimeFormat("ar-SA-u-ca-islamic-umalqura", {
      weekday: "long",
      day: "numeric",
      month: "long",
      year: "numeric",
    }).format(now);
  } catch {
    try {
      return new Intl.DateTimeFormat("ar-SA-u-ca-islamic", {
        weekday: "long",
        day: "numeric",
        month: "long",
        year: "numeric",
      }).format(now);
    } catch {
      return now.toLocaleDateString("ar-EG", {
        weekday: "long",
        day: "numeric",
        month: "long",
        year: "numeric",
      });
    }
  }
};

/** عنوان قسم بشكل تطبيق: العنوان يمين، ولينك «الكل» على الشمال. */
function SectionHeader({
  id,
  title,
  to,
  action,
}: {
  id?: string;
  title: string;
  to?: string;
  action?: string;
}) {
  return (
    <div className="mb-3 flex items-baseline justify-between gap-3">
      <h2 id={id} className="text-lg font-bold text-foreground md:text-xl">
        {title}
      </h2>
      {to && action && (
        <SmartLink
          to={to}
          className="inline-flex min-h-11 items-center gap-1 rounded-lg px-1 text-xs font-semibold text-primary transition-smooth hover:underline"
        >
          {action}
          <ArrowLeft className="h-3.5 w-3.5" />
        </SmartLink>
      )}
    </div>
  );
}

const Index = () => {
  const verse = getDailyVerse();
  const hijriToday = getHijriToday();
  const today = new Date().toLocaleDateString("ar-EG", {
    weekday: "long",
    year: "numeric",
    month: "long",
    day: "numeric",
  });

  return (
    <Layout bottomBar={<MobileTabBar />}>
      <SEO faqs={HOME_FAQS} />
      <div>
        {/* البانر: تاريخ، آية، اسم الموقع، وفعلين */}
        <section className="container pt-4 md:pt-8">
          <div className="relative overflow-hidden rounded-[1.75rem] bg-gradient-emerald px-5 py-7 text-primary-foreground shadow-glow md:px-10 md:py-12">
            <div className="absolute inset-0 pattern-arabesque opacity-10" aria-hidden="true" />
            <div className="relative md:flex md:items-end md:justify-between md:gap-10">
              <div className="md:max-w-2xl">
                <span className="inline-flex items-center gap-2 rounded-full border border-accent/35 bg-accent/15 px-3 py-1.5 text-[11px] font-medium text-accent-on-emerald md:text-xs">
                  <Calendar className="h-3.5 w-3.5 shrink-0" />
                  <span>{hijriToday}</span>
                </span>
                <p className="mt-4 font-quran text-xl leading-relaxed text-accent-on-emerald md:text-2xl">
                  ﴿ وَذَكِّرْ فَإِنَّ الذِّكْرَىٰ تَنفَعُ الْمُؤْمِنِينَ ﴾
                </p>
                <h1 className="mb-0 mt-3 text-3xl font-bold leading-tight text-primary-foreground md:text-5xl">
                  نور الإيمان
                </h1>
                <p className="sr-only">
                  نور الإيمان (نور الايمان) — موقع الأذكار والأدعية والأحاديث النبوية والقرآن الكريم
                </p>
                <p className="mt-2 text-sm leading-relaxed text-primary-foreground/85 md:mt-3 md:text-base">
                  أذكار الصباح والمساء، الأدعية المأثورة، والقرآن الكريم، في مكان واحد منظّم.
                </p>
              </div>
              <div className="mt-5 flex flex-col gap-2 md:mt-0 md:shrink-0 md:flex-row md:items-center">
                <Button asChild variant="hero" className="h-12 w-full rounded-xl md:h-14 md:w-auto md:px-7">
                  <Link to="/morning">
                    أذكار الصباح والمساء <ArrowLeft className="h-4 w-4" />
                  </Link>
                </Button>
                <Button
                  asChild
                  variant="outline"
                  className="h-12 w-full rounded-xl border-white/30 bg-white/10 text-primary-foreground hover:bg-white/20 md:h-14 md:w-auto md:px-7"
                >
                  <Link to="/quran">تصفح المصحف الشريف</Link>
                </Button>
              </div>
            </div>
          </div>
        </section>

        {/* أربع وجهات سريعة */}
        <section className="container mt-3 md:mt-4" aria-label="اختصارات سريعة">
          <div className="grid grid-cols-4 gap-2 md:gap-3">
            {quickTiles.map((tile) => {
              const Icon = tile.icon;
              return (
                <SmartLink
                  key={tile.to}
                  to={tile.to}
                  className="group flex min-h-[76px] flex-col items-center justify-center gap-1.5 rounded-2xl border border-border bg-card px-1 py-3 text-center shadow-soft transition-smooth hover:border-primary/30 hover:shadow-medium"
                >
                  <span className="flex h-9 w-9 items-center justify-center rounded-xl bg-primary/10 text-primary transition-smooth group-hover:bg-primary/15">
                    <Icon className="h-4 w-4" />
                  </span>
                  <span className="text-[11px] font-semibold leading-tight text-foreground md:text-xs">
                    {tile.label}
                  </span>
                </SmartLink>
              );
            })}
          </div>
        </section>

        {/* مواقيت الصلاة: نفس الودجت المحسوبة على الجهاز */}
        <section className="container pt-6 md:pt-8" aria-label="مواقيت الصلاة">
          <PrayerTimesHero />
        </section>

        {/* ذكر اليوم + الورد */}
        <section className="container grid gap-3 py-3 md:gap-4 lg:grid-cols-2" aria-label="ذكر اليوم وورد الختمة">
          <DailyDhikrCard />
          <WirdCard />
        </section>

        {/* أقسام الموقع كصفوف، مش شبكة بلاطات */}
        <section className="container py-3 md:py-4" aria-labelledby="sections-heading">
          <div className="rounded-3xl border border-border bg-card p-4 shadow-soft md:p-6">
            <SectionHeader id="sections-heading" title="استكشف أقسام الموقع" />
            <ul className="grid md:grid-cols-2 md:gap-x-8">
              {features.map((feature) => {
                const Icon = feature.icon;
                return (
                  <li key={feature.to}>
                    <SmartLink
                      to={feature.to}
                      className="group flex min-h-[60px] items-center gap-3 border-b border-border/70 py-2.5 transition-smooth hover:text-primary md:last:border-b-0"
                    >
                      <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-primary/10 text-primary transition-smooth group-hover:bg-primary/15">
                        <Icon className="h-[18px] w-[18px]" />
                      </span>
                      <span className="min-w-0 flex-1">
                        <span className="block text-sm font-semibold text-foreground group-hover:text-primary">
                          {feature.title}
                        </span>
                        <span className="mt-0.5 line-clamp-1 text-xs leading-relaxed text-muted-foreground">
                          {feature.desc}
                        </span>
                      </span>
                      <ArrowLeft className="h-4 w-4 shrink-0 text-muted-foreground transition-smooth group-hover:text-primary" />
                    </SmartLink>
                  </li>
                );
              })}
            </ul>
          </div>
        </section>

        {/* سور مختارة + التصنيفات */}
        <section className="container grid gap-3 py-3 md:gap-4 lg:grid-cols-2" aria-labelledby="surahs-heading">
          <div className="self-start rounded-3xl border border-border bg-card p-4 shadow-soft md:p-6">
            <SectionHeader id="surahs-heading" title="سور مختارة" to="/quran" action="فهرس السور" />
            <ul className="grid sm:grid-cols-2 sm:gap-x-8">
              {POPULAR_SURAHS.map((surah) => (
                <li key={surah.slug}>
                  <SmartLink
                    to={`/quran/${surah.slug}`}
                    title={`قراءة واستماع سورة ${surah.name} مكتوبة كاملة`}
                    className="flex min-h-[52px] items-center justify-between gap-2 border-b border-border/70 py-2 text-sm transition-smooth hover:text-primary"
                  >
                    <span className="font-quran text-base font-bold">سورة {surah.name}</span>
                    <span className="shrink-0 text-xs text-muted-foreground">{surah.ayahs} آية</span>
                  </SmartLink>
                </li>
              ))}
            </ul>
          </div>

          <div className="grid gap-3 md:gap-4">
            <div className="rounded-3xl border border-border bg-card p-4 shadow-soft md:p-6">
              <SectionHeader title="تصنيفات الأدعية" to="/duas" action="كل الأدعية" />
              <ul className="flex flex-wrap gap-2">
                {Object.values(DUA_CATEGORY_SLUGS).map((cat) => (
                  <li key={cat.slug}>
                    <SmartLink
                      to={`/duas/${cat.slug}`}
                      title={cat.title}
                      className="inline-flex min-h-11 items-center rounded-xl border border-border bg-background/70 px-3.5 text-xs font-medium transition-smooth hover:border-primary/40 hover:bg-primary/5 hover:text-primary sm:text-sm"
                    >
                      أدعية {cat.category}
                    </SmartLink>
                  </li>
                ))}
              </ul>
            </div>

            <div className="rounded-3xl border border-border bg-card p-4 shadow-soft md:p-6">
              <SectionHeader title="أبواب الحديث" to="/hadith" action="كل الكتب" />
              <ul className="flex flex-wrap gap-2">
                {Object.values(HADITH_CATEGORY_SLUGS).map((cat) => (
                  <li key={cat.slug}>
                    <SmartLink
                      to={`/hadith/${cat.slug}`}
                      title={cat.title}
                      className="inline-flex min-h-11 items-center rounded-xl border border-border bg-background/70 px-3.5 text-xs font-medium transition-smooth hover:border-primary/40 hover:bg-primary/5 hover:text-primary sm:text-sm"
                    >
                      {cat.category}
                    </SmartLink>
                  </li>
                ))}
              </ul>
            </div>
          </div>
        </section>

        {/* آية اليوم */}
        <section className="container py-3 md:py-4">
          <div className="relative overflow-hidden rounded-3xl bg-gradient-emerald p-7 text-center text-primary-foreground shadow-glow md:p-14">
            <div className="absolute inset-0 pattern-arabesque opacity-10" aria-hidden="true" />
            <div className="relative">
              <div className="mb-4 inline-flex items-center gap-2 rounded-full border border-accent/30 bg-accent/20 px-4 py-1.5 text-[11px] text-accent-on-emerald md:text-xs">
                <Calendar className="h-3.5 w-3.5" />
                آية اليوم • {today}
              </div>
              <p className="font-quran text-xl leading-loose md:text-3xl">{verse.text}</p>
              <p className="mt-4 font-display text-sm text-accent-on-emerald md:text-base">{verse.ref}</p>
            </div>
          </div>
        </section>

        {/* أسئلة شائعة */}
        <section className="container py-3 md:py-4" aria-labelledby="home-faq-heading">
          <div className="mb-4 flex items-center gap-2">
            <HelpCircle className="h-4 w-4 text-primary" />
            <h2 id="home-faq-heading" className="text-lg font-bold text-foreground md:text-xl">
              أسئلة شائعة
            </h2>
          </div>
          <div className="grid gap-3 md:grid-cols-2 md:gap-4">
            {HOME_FAQS.map((faq) => (
              <article
                key={faq.question}
                className="rounded-2xl border border-border bg-card p-4 shadow-soft md:p-5"
              >
                <h3 className="mb-1.5 text-sm font-bold leading-relaxed text-foreground md:text-base">
                  {faq.question}
                </h3>
                <p className="mb-0 text-xs leading-relaxed text-muted-foreground md:text-sm">
                  {faq.answer}
                </p>
              </article>
            ))}
          </div>
        </section>
      </div>
    </Layout>
  );
};

export default Index;
