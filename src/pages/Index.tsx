import { SEO } from "@/components/SEO";
import { HOME_FAQS, POPULAR_SURAHS, DUA_CATEGORY_SLUGS, HADITH_CATEGORY_SLUGS } from "@/lib/site";
import { Link } from "react-router-dom";
import { motion } from "framer-motion";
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
      {/* Hero */}
      <section className="relative overflow-hidden bg-gradient-hero text-primary-foreground">
        <div className="absolute inset-0 pattern-arabesque opacity-20" />
        <div className="container relative py-24 md:py-36 text-center">
          <motion.div
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.7 }}
          >
            <h1 className="font-display text-primary-foreground mb-3 text-center text-4xl md:text-6xl font-bold leading-tight">
              نور الإيمان
            </h1>
            <p className="sr-only">
              نور الإيمان (نور الايمان) — موقع الأذكار والأدعية والأحاديث النبوية والقرآن الكريم
            </p>
            <p className="text-accent-on-emerald text-xl md:text-2xl font-normal font-quran mb-6 text-center">
              ﴿ وَذَكِّرْ فَإِنَّ الذِّكْرَىٰ تَنفَعُ الْمُؤْمِنِينَ ﴾
            </p>
            <div className="mb-8 flex justify-center">
              <span className="inline-flex items-center justify-center gap-2 rounded-2xl bg-accent/15 border border-accent/35 px-4 py-2 text-xs sm:text-sm font-medium text-accent-on-emerald shadow-soft tracking-normal">
                <Calendar className="h-3.5 w-3.5 shrink-0" />
                <span>{hijriToday}</span>
              </span>
            </div>
            <p className="max-w-2xl mx-auto text-base md:text-lg text-primary-foreground/85 mb-12 leading-relaxed">
              أذكار الصباح والمساء، الأدعية المأثورة، القرآن الكريم، واختبارات دينية تفاعلية لتعزيز ارتباطك بدينك.
            </p>
            <div className="flex flex-wrap items-center justify-center gap-4">
              <Button asChild variant="hero" size="xl">
                <Link to="/morning">
                  أذكار الصباح والمساء <ArrowLeft className="h-5 w-5" />
                </Link>
              </Button>
              <Button asChild variant="outline" size="xl" className="bg-white/10 border-white/30 text-primary-foreground hover:bg-white/20">
                <Link to="/quran">
                  تصفح المصحف الشريف
                </Link>
              </Button>
              <Button asChild variant="outline" size="xl" className="bg-white/10 border-white/30 text-primary-foreground hover:bg-white/20">
                <Link to="/search"><Search className="h-5 w-5" /> ابحث في الموقع</Link>
              </Button>
            </div>
          </motion.div>
        </div>
      </section>

      {/* Prayer Times — full-width hero widget */}
      <section className="container pt-16 pb-6">
        <PrayerTimesHero />
      </section>

      {/* Daily Dhikr */}
      <section className="container py-6">
        <DailyDhikrCard />
      </section>

      {/* الورد والختمة — تتبّع شخصي محفوظ على الجهاز */}
      <section className="container py-6" aria-labelledby="wird-heading">
        <WirdCard />
      </section>

      {/* Features */}
      <section className="container py-20">
        <header className="text-center mb-16 max-w-2xl mx-auto">
          <h2 className="text-foreground mb-4">
            استكشف أقسام الموقع
          </h2>
          <p className="text-muted-foreground leading-relaxed">
            كل ما تحتاجه في رحلتك الإيمانية، في مكان واحد منظّم وأنيق.
          </p>
        </header>

        <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
          {features.map((feature, idx) => {
            const Icon = feature.icon;
            return (
              <motion.div
                key={feature.to}
                initial={{ opacity: 0, y: 30 }}
                whileInView={{ opacity: 1, y: 0 }}
                viewport={{ once: true }}
                transition={{ duration: 0.5, delay: idx * 0.08 }}
              >
                <SmartLink
                  to={feature.to}
                  className="group block h-full bg-gradient-card rounded-2xl p-7 border border-border hover:border-primary/30 shadow-soft hover:shadow-medium transition-smooth"
                >
                  <div className={`inline-flex h-14 w-14 items-center justify-center rounded-xl bg-gradient-to-br ${feature.color} mb-6 shadow-medium group-hover:scale-110 transition-spring`}>
                    <Icon className="h-7 w-7 text-white" />
                  </div>
                  <h3 className="mb-3 text-foreground group-hover:text-primary transition-smooth">
                    {feature.title}
                  </h3>
                  <p className="text-sm text-muted-foreground leading-relaxed mb-5">
                    {feature.desc}
                  </p>
                  <div className="flex items-center gap-1 text-primary text-sm font-medium">
                    <span>{feature.cta}</span>
                    <ArrowLeft className="h-4 w-4 group-hover:-translate-x-1 transition-smooth" />
                  </div>
                </SmartLink>
              </motion.div>
            );
          })}
        </div>
      </section>

      {/* Popular Surahs & Dua Categories with descriptive URLs */}
      <section className="container pb-16" aria-labelledby="quick-seo-links-heading">
        <div className="bg-gradient-card border border-border rounded-3xl p-6 sm:p-10 shadow-soft">
          <div className="text-center max-w-2xl mx-auto mb-8">
            <h2 id="quick-seo-links-heading" className="text-foreground text-2xl md:text-3xl font-bold mb-2">
              وصول سريع للسور والأدعية الأكثر قراءة
            </h2>
            <p className="text-sm text-muted-foreground">
              روابط مباشرة وصفية لأشهر سور القرآن الكريم وتصنيفات الأدعية المأثورة
            </p>
          </div>

          <div className="mb-8">
            <h3 className="font-display text-base font-bold text-foreground mb-3 flex items-center gap-2">
              <BookOpen className="h-4 w-4 text-primary" />
              <span>سور قرآنية مختارة</span>
            </h3>
            <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
              {POPULAR_SURAHS.map((surah) => (
                <SmartLink
                  key={surah.slug}
                  to={`/quran/${surah.slug}`}
                  title={`قراءة واستماع سورة ${surah.name} مكتوبة كاملة`}
                  className="flex items-center justify-between rounded-xl border border-border bg-background/70 px-4 py-3 text-sm font-medium hover:border-primary/40 hover:text-primary transition-smooth"
                >
                  <span className="font-quran text-base font-bold">سورة {surah.name}</span>
                  <span className="text-xs text-muted-foreground">{surah.ayahs} آية</span>
                </SmartLink>
              ))}
            </div>
          </div>

          <div className="mb-8">
            <h3 className="font-display text-base font-bold text-foreground mb-3 flex items-center gap-2">
              <BookMarked className="h-4 w-4 text-primary" />
              <span>تصنيفات الأدعية المأثورة</span>
            </h3>
            <div className="flex flex-wrap gap-2.5">
              {Object.values(DUA_CATEGORY_SLUGS).map((cat) => (
                <SmartLink
                  key={cat.slug}
                  to={`/duas/${cat.slug}`}
                  title={cat.title}
                  className="rounded-xl border border-border bg-background/70 px-4 py-2 text-xs sm:text-sm font-medium hover:border-primary/40 hover:bg-primary/5 hover:text-primary transition-smooth"
                >
                  أدعية {cat.category}
                </SmartLink>
              ))}
            </div>
          </div>

          <div>
            <h3 className="font-display text-base font-bold text-foreground mb-3 flex items-center gap-2">
              <ScrollText className="h-4 w-4 text-primary" />
              <span>أبواب الأحاديث النبوية الشريفة</span>
            </h3>
            <div className="flex flex-wrap gap-2.5">
              {Object.values(HADITH_CATEGORY_SLUGS).map((cat) => (
                <SmartLink
                  key={cat.slug}
                  to={`/hadith/${cat.slug}`}
                  title={cat.title}
                  className="rounded-xl border border-border bg-background/70 px-4 py-2 text-xs sm:text-sm font-medium hover:border-primary/40 hover:bg-primary/5 hover:text-primary transition-smooth"
                >
                  {cat.category}
                </SmartLink>
              ))}
            </div>
          </div>
        </div>
      </section>

      {/* Daily verse banner */}
      <section className="container pb-16">
        <motion.div
          key={verse.ref}
          initial={{ opacity: 0, scale: 0.95 }}
          whileInView={{ opacity: 1, scale: 1 }}
          viewport={{ once: true }}
          transition={{ duration: 0.6 }}
          className="relative rounded-3xl bg-gradient-emerald p-12 md:p-20 text-center text-primary-foreground overflow-hidden shadow-glow"
        >
          <div className="absolute inset-0 pattern-arabesque opacity-20" />
          <div className="relative">
            <div className="inline-flex items-center gap-2 rounded-full bg-accent/20 border border-accent/30 px-4 py-1.5 text-xs text-accent-on-emerald mb-6">
              <Calendar className="h-3.5 w-3.5" />
              آية اليوم • {today}
            </div>
            <p className="font-quran text-2xl md:text-4xl leading-loose mb-6">
              {verse.text}
            </p>
            <p className="text-accent-on-emerald font-display text-sm md:text-base">{verse.ref}</p>
          </div>
        </motion.div>
      </section>

      {/* Semantic FAQ section matching FAQPage structured data */}
      <section className="container pb-24" aria-labelledby="home-faq-heading">
        <div className="max-w-3xl mx-auto">
          <header className="text-center mb-10">
            <div className="inline-flex items-center gap-2 text-primary text-sm font-medium mb-2">
              <HelpCircle className="h-4 w-4" />
              <span>معلومات إسلامية تهمّك</span>
            </div>
            <h2 id="home-faq-heading" className="text-foreground text-2xl md:text-3xl font-bold">
              أسئلة شائعة حول الأذكار والأدعية والقرآن الكريم
            </h2>
          </header>
          <div className="grid gap-4">
            {HOME_FAQS.map((faq) => (
              <article
                key={faq.question}
                className="bg-gradient-card border border-border rounded-2xl p-6 shadow-soft"
              >
                <h3 className="font-display text-lg font-bold text-foreground mb-2">
                  {faq.question}
                </h3>
                <p className="text-sm text-muted-foreground leading-relaxed">
                  {faq.answer}
                </p>
              </article>
            ))}
          </div>
        </div>
      </section>
    </Layout>
  );
};

export default Index;

