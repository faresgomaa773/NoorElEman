import { SEO } from "@/components/SEO";
import { HOME_FAQS, POPULAR_SURAHS, DUA_CATEGORY_SLUGS, HADITH_CATEGORY_SLUGS } from "@/lib/site";
import { Link } from "react-router-dom";
import { Sun, Moon, BookMarked, ScrollText, BookOpen, Trophy, Sparkles, ArrowLeft, Calendar, CircleDot, Heart, HelpCircle, Search } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Layout } from "@/components/Layout";
import { DailyDhikrCard } from "@/components/DailyDhikrCard";
import { WirdCard } from "@/components/WirdCard";
import { PrayerTimesHero } from "@/components/PrayerTimesHero";
import { SmartLink } from "@/components/SmartLink";

const features = [
  { to: "/morning", title: "أذكار الصباح", desc: "احفظ يومك بأذكار الصباح المباركة مكتوبة كاملة من حصن المسلم", cta: "تصفّح أذكار الصباح", icon: Sun, color: "from-amber-400 to-orange-500" },
  { to: "/evening", title: "أذكار المساء", desc: "اختم يومك بذكر الله والاستغفار مع عدّاد التكرار التفاعلي", cta: "تصفّح أذكار المساء", icon: Moon, color: "from-indigo-500 to-purple-600" },
  { to: "/duas", title: "الأدعية المأثورة", desc: "أدعية صحيحة من القرآن والسنة للفرج والرزق والشفاء والاستغفار", cta: "اقرأ الأدعية المأثورة", icon: BookMarked, color: "from-emerald-500 to-teal-600" },
  { to: "/hadith", title: "كتب الحديث الشريف", desc: "الكتب التسعة ودواوين السنة كاملة (صحيح البخاري ومسلم والسنن الأربعة والموطأ والأربعون النووية)", cta: "تصفّح كتب الحديث الكاملة", icon: ScrollText, color: "from-teal-600 to-emerald-700" },
  { to: "/favorites", title: "مفضلتك", desc: "الأذكار والأدعية والأحاديث التي حفظتها للرجوع السريع في أي وقت", cta: "افتح قائمة مفضلتك", icon: Heart, color: "from-rose-500 to-red-600" },
  { to: "/tasbih", title: "السبحة الإلكترونية", desc: "سبّح واذكر الله وتابع مجموع تسبيحاتك اليومية بسهولة", cta: "ابدأ التسبيح الآن", icon: CircleDot, color: "from-amber-500 to-rose-600" },
  { to: "/quran", title: "القرآن الكريم", desc: "القرآن كاملاً بالرسم العثماني مع التلاوة ووضع القراءة المريح", cta: "تلاوة وقراءة القرآن الكريم", icon: BookOpen, color: "from-rose-500 to-pink-600" },
  { to: "/quiz", title: "الاختبارات الدينية", desc: "اختبر معلوماتك الإسلامية في القرآن والسيرة والفقه واجمع النقاط", cta: "ابدأ الاختبار الديني", icon: Trophy, color: "from-yellow-500 to-amber-600" },
  { to: "/profile", title: "حسابي ونقاطي", desc: "تابع تقدمك وإحصائيات إجاباتك ونقاطك في الاختبارات", cta: "عرض حسابي ونقاطي", icon: Sparkles, color: "from-cyan-500 to-blue-600" },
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
    <Layout>
      <SEO faqs={HOME_FAQS} />

      {/* Hero — flat emerald band, gold marks, one action */}
      <section className="bg-primary text-primary-foreground">
        <div className="container max-w-3xl py-16 text-center md:py-28">
          <p className="mb-6 inline-flex items-center gap-2 text-xs font-semibold text-accent-on-emerald">
            <span aria-hidden="true" className="h-1 w-1 rounded-full bg-accent" />
            {hijriToday}
          </p>
          <p className="mb-4 font-quran text-xl leading-loose text-accent-on-emerald md:text-2xl">
            ﴿ وَذَكِّرْ فَإِنَّ الذِّكْرَىٰ تَنفَعُ الْمُؤْمِنِينَ ﴾
          </p>
          <h1 className="mb-3 font-display text-3xl leading-tight text-primary-foreground md:text-5xl">
            نور الإيمان
          </h1>
          <p className="sr-only">
            نور الإيمان (نور الايمان) — موقع الأذكار والأدعية والأحاديث النبوية والقرآن الكريم
          </p>
          <p className="mx-auto mb-8 max-w-xl text-base leading-relaxed text-primary-foreground/85 md:text-lg">
            أذكار الصباح والمساء، الأدعية المأثورة، القرآن الكريم، واختبارات دينية تفاعلية لتعزيز ارتباطك بدينك.
          </p>
          <div className="flex flex-col items-center justify-center gap-3 sm:flex-row">
            <Button asChild size="xl" className="w-full bg-primary-foreground text-primary hover:bg-primary-foreground/90 sm:w-auto">
              <Link to="/morning">
                أذكار الصباح والمساء <ArrowLeft className="h-5 w-5" />
              </Link>
            </Button>
            <Link
              to="/quran"
              className="inline-flex h-11 items-center justify-center rounded-md border border-primary-foreground/30 px-5 text-sm font-semibold text-primary-foreground transition-colors hover:border-primary-foreground/60"
            >
              تصفح المصحف الشريف
            </Link>
            <Link
              to="/search"
              className="inline-flex h-11 items-center justify-center gap-2 rounded-md px-3 text-sm font-semibold text-primary-foreground/85 transition-colors hover:text-primary-foreground"
            >
              <Search className="h-4 w-4" />
              ابحث في الموقع
            </Link>
          </div>
        </div>
      </section>

      {/* Prayer times */}
      <section className="container pt-12 pb-4 md:pt-16">
        <PrayerTimesHero />
      </section>

      {/* Daily dhikr */}
      <section className="container py-4">
        <DailyDhikrCard />
      </section>

      {/* الورد والختمة */}
      <section className="container py-4" aria-labelledby="wird-heading">
        <WirdCard />
      </section>

      {/* Sections — a hairline-ruled grid, not a wall of cards */}
      <section className="container py-14 md:py-24" aria-labelledby="home-sections-heading">
        <header className="mb-8 max-w-2xl md:mb-12">
          <p className="mb-2 text-xs font-semibold text-accent-ink">الأقسام</p>
          <h2 id="home-sections-heading" className="mb-3 font-display text-2xl text-foreground md:text-3xl">
            استكشف أقسام الموقع
          </h2>
          <p className="leading-relaxed text-muted-foreground">
            كل ما تحتاجه في رحلتك الإيمانية، في مكان واحد منظّم وأنيق.
          </p>
        </header>

        <div className="grid border-t border-border sm:grid-cols-2 lg:grid-cols-3">
          {features.map((feature) => {
            const Icon = feature.icon;
            return (
              <SmartLink
                key={feature.to}
                to={feature.to}
                className="group flex items-start gap-4 border-b border-border py-5 transition-colors hover:bg-muted/50 sm:px-5"
              >
                <span className="mt-0.5 inline-flex h-10 w-10 shrink-0 items-center justify-center rounded-md bg-primary/10 text-primary">
                  <Icon className="h-5 w-5" />
                </span>
                <span className="min-w-0 flex-1">
                  <span className="block font-display text-base font-bold text-foreground transition-colors group-hover:text-primary">
                    {feature.title}
                  </span>
                  <span className="mt-1 block text-sm leading-relaxed text-muted-foreground">{feature.desc}</span>
                  <span className="sr-only">{feature.cta}</span>
                </span>
                <ArrowLeft className="mt-1 h-4 w-4 shrink-0 text-muted-foreground transition-transform group-hover:-translate-x-1" />
              </SmartLink>
            );
          })}
        </div>
      </section>

      {/* Popular surahs & categories */}
      <section className="container pb-14 md:pb-24" aria-labelledby="quick-seo-links-heading">
        <header className="mb-8 max-w-2xl">
          <p className="mb-2 text-xs font-semibold text-accent-ink">وصول سريع</p>
          <h2 id="quick-seo-links-heading" className="mb-3 font-display text-2xl text-foreground md:text-3xl">
            السور والأدعية الأكثر قراءة
          </h2>
          <p className="text-sm leading-relaxed text-muted-foreground">
            روابط مباشرة وصفية لأشهر سور القرآن الكريم وتصنيفات الأدعية والأحاديث.
          </p>
        </header>

        <div className="mb-10">
          <h3 className="mb-3 flex items-center gap-2 font-display text-base font-bold text-foreground">
            <BookOpen className="h-4 w-4 text-primary" />
            <span>سور قرآنية مختارة</span>
          </h3>
          <div className="grid grid-cols-1 gap-x-6 sm:grid-cols-2 lg:grid-cols-4">
            {POPULAR_SURAHS.map((surah) => (
              <SmartLink
                key={surah.slug}
                to={`/quran/${surah.slug}`}
                title={`قراءة واستماع سورة ${surah.name} مكتوبة كاملة`}
                className="group flex min-h-11 items-center justify-between gap-3 border-b border-border py-3 text-sm transition-colors hover:text-primary"
              >
                <span className="font-quran text-base font-bold">سورة {surah.name}</span>
                <span className="shrink-0 text-xs text-muted-foreground">
                  {surah.ayahs} آية
                </span>
              </SmartLink>
            ))}
          </div>
        </div>

        <div className="mb-10">
          <h3 className="mb-3 flex items-center gap-2 font-display text-base font-bold text-foreground">
            <BookMarked className="h-4 w-4 text-primary" />
            <span>تصنيفات الأدعية المأثورة</span>
          </h3>
          <div className="flex flex-wrap gap-2">
            {Object.values(DUA_CATEGORY_SLUGS).map((cat) => (
              <SmartLink
                key={cat.slug}
                to={`/duas/${cat.slug}`}
                title={cat.title}
                className="inline-flex min-h-11 items-center rounded-full border border-border bg-card px-4 text-xs font-medium transition-colors hover:border-primary/40 hover:text-primary sm:text-sm"
              >
                أدعية {cat.category}
              </SmartLink>
            ))}
          </div>
        </div>

        <div>
          <h3 className="mb-3 flex items-center gap-2 font-display text-base font-bold text-foreground">
            <ScrollText className="h-4 w-4 text-primary" />
            <span>أبواب الأحاديث النبوية الشريفة</span>
          </h3>
          <div className="flex flex-wrap gap-2">
            {Object.values(HADITH_CATEGORY_SLUGS).map((cat) => (
              <SmartLink
                key={cat.slug}
                to={`/hadith/${cat.slug}`}
                title={cat.title}
                className="inline-flex min-h-11 items-center rounded-full border border-border bg-card px-4 text-xs font-medium transition-colors hover:border-primary/40 hover:text-primary sm:text-sm"
              >
                {cat.category}
              </SmartLink>
            ))}
          </div>
        </div>
      </section>

      {/* Daily verse — the one emerald band on the page */}
      <section className="container pb-14 md:pb-24">
        <div className="rounded-xl border-y-2 border-accent bg-primary px-6 py-12 text-center text-primary-foreground md:px-16 md:py-16">
          <p className="mb-4 inline-flex items-center gap-2 text-xs font-semibold text-accent-on-emerald">
            <Calendar className="h-3.5 w-3.5" />
            آية اليوم • {today}
          </p>
          <p className="mx-auto mb-6 max-w-3xl font-quran text-2xl leading-loose md:text-4xl">{verse.text}</p>
          <p className="text-sm font-semibold text-accent-on-emerald md:text-base">{verse.ref}</p>
        </div>
      </section>

      {/* FAQ — hairline rows, matching the FAQPage structured data */}
      <section className="container pb-16 md:pb-24" aria-labelledby="home-faq-heading">
        <div className="max-w-3xl">
          <header className="mb-8">
            <p className="mb-2 flex items-center gap-2 text-xs font-semibold text-accent-ink">
              <HelpCircle className="h-4 w-4" />
              <span>معلومات إسلامية تهمّك</span>
            </p>
            <h2 id="home-faq-heading" className="font-display text-2xl text-foreground md:text-3xl">
              أسئلة شائعة حول الأذكار والأدعية والقرآن الكريم
            </h2>
          </header>
          <div className="border-t border-border">
            {HOME_FAQS.map((faq) => (
              <article key={faq.question} className="border-b border-border py-6">
                <h3 className="mb-2 font-display text-lg font-bold text-foreground">{faq.question}</h3>
                <p className="text-sm leading-relaxed text-muted-foreground">{faq.answer}</p>
              </article>
            ))}
          </div>
        </div>
      </section>
    </Layout>
  );
};

export default Index;
