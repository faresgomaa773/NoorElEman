import type { ReactNode } from "react";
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

/** عنوان بطاقة: لافتة ذهبية صغيرة فوق العنوان، ولينك «الكل» على الشمال. */
function CardHeader({
  id,
  eyebrow,
  title,
  to,
  action,
}: {
  id?: string;
  eyebrow: string;
  title: string;
  to?: string;
  action?: string;
}) {
  return (
    <div className="flex items-end justify-between gap-3 border-b border-border/70 px-4 py-3.5 md:px-5">
      <div className="min-w-0">
        <p className="eyebrow mb-0.5">{eyebrow}</p>
        <h2
          id={id}
          className="mb-0 font-display text-[1.05rem] font-bold leading-snug text-ink md:text-[1.15rem]"
        >
          {title}
        </h2>
      </div>
      {to && action && (
        <SmartLink
          to={to}
          className="inline-flex min-h-11 shrink-0 items-center gap-1 rounded-lg px-2 text-caption font-semibold text-primary transition-base hover:text-brand-600 hover:underline"
        >
          {action}
          <ArrowLeft className="h-3.5 w-3.5" aria-hidden="true" />
        </SmartLink>
      )}
    </div>
  );
}

/** رقاقة تصنيف: نفس الشكل في الأدعية والحديث. */
function CategoryChip({ to, title, children }: { to: string; title: string; children: ReactNode }) {
  return (
    <li>
      <SmartLink
        to={to}
        title={title}
        className="inline-flex min-h-11 items-center gap-2 rounded-xl border border-border bg-surface px-3 text-label font-semibold text-ink-soft transition-base hover:border-primary/25 hover:bg-brand-50 hover:text-primary"
      >
        <span aria-hidden="true" className="h-1 w-1 rounded-full bg-gold-500" />
        {children}
      </SmartLink>
    </li>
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
    <Layout>
      <SEO faqs={HOME_FAQS} />
      <div className="container space-y-5 pb-4 pt-3 md:space-y-6 md:pt-6">
        {/* البانر: التاريخ، الاسم، سطر شرح، فعلين، والآية في لوحة على الجناب */}
        <section>
          <div className="relative overflow-hidden rounded-[1.75rem] bg-gradient-emerald text-primary-foreground shadow-emerald">
            <div className="absolute inset-0 pattern-arabesque opacity-[0.07]" aria-hidden="true" />
            <div
              className="pointer-events-none absolute -top-28 left-1/2 h-64 w-64 -translate-x-1/2 rounded-full bg-gold-500/10 blur-3xl"
              aria-hidden="true"
            />
            <div
              className="pointer-events-none absolute inset-1.5 rounded-[1.45rem] border border-gold-500/20"
              aria-hidden="true"
            />
            <div className="relative px-5 py-5 md:px-9 md:py-9 lg:flex lg:items-center lg:justify-between lg:gap-8">
              <div className="min-w-0 lg:max-w-2xl">
                <span className="inline-flex items-center gap-1.5 whitespace-nowrap rounded-full border border-gold-500/25 bg-white/5 px-2.5 py-1 text-caption font-medium text-accent-on-emerald">
                  <Calendar className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
                  <span>{hijriToday}</span>
                </span>
                <h1 className="mb-0 mt-3 font-display text-[2rem] font-bold leading-[1.18] text-primary-foreground lg:text-[2.6rem]">
                  نور الإيمان
                </h1>
                <p className="sr-only">
                  نور الإيمان (نور الايمان) — موقع الأذكار والأدعية والأحاديث النبوية والقرآن الكريم
                </p>
                <p className="mb-0 mt-2 max-w-md text-[0.95rem] leading-relaxed text-primary-foreground/80 md:text-base">
                  أذكار الصباح والمساء، الأدعية المأثورة، والقرآن الكريم، في مكان واحد منظّم.
                </p>
                <div className="mt-4 flex flex-col items-stretch gap-1 sm:flex-row sm:items-center sm:gap-x-4 md:mt-5">
                  <Button asChild variant="gold" className="h-12 rounded-xl px-5 font-display text-[0.95rem] sm:w-auto">
                    <Link to="/morning">
                      أذكار الصباح والمساء <ArrowLeft className="h-4 w-4" aria-hidden="true" />
                    </Link>
                  </Button>
                  <Link
                    to="/quran"
                    className="inline-flex min-h-11 items-center justify-center gap-1.5 rounded-lg text-[0.95rem] font-semibold text-accent-on-emerald underline-offset-4 transition-base hover:underline"
                  >
                    تصفح المصحف الشريف
                    <ArrowLeft className="h-4 w-4" aria-hidden="true" />
                  </Link>
                </div>
              </div>
              <div className="mt-5 rounded-2xl border border-white/15 bg-white/[0.06] px-4 py-4 text-center lg:mt-0 lg:w-full lg:max-w-md lg:shrink-0">
                <p className="mb-0 font-quran text-[1.1rem] leading-[2] text-accent-on-emerald md:text-[1.2rem]">
                  ﴿ وَذَكِّرْ فَإِنَّ الذِّكْرَىٰ تَنفَعُ الْمُؤْمِنِينَ ﴾
                </p>
              </div>
            </div>
          </div>
        </section>

        {/* أربع وجهات سريعة */}
        <section aria-label="اختصارات سريعة">
          <div className="grid grid-cols-4 gap-2 md:gap-3">
            {quickTiles.map((tile) => {
              const Icon = tile.icon;
              return (
                <SmartLink
                  key={tile.to}
                  to={tile.to}
                  className="group flex min-h-[84px] flex-col items-center justify-center gap-1.5 rounded-2xl border border-border bg-surface px-1 py-3 text-center shadow-e1 transition-base hover:-translate-y-0.5 hover:border-primary/25 hover:shadow-e2 md:min-h-[68px] md:flex-row md:justify-start md:gap-3 md:px-4"
                >
                  <span className="flex h-10 w-10 items-center justify-center rounded-xl bg-brand-50 text-primary ring-1 ring-inset ring-primary/10 transition-base group-hover:bg-brand-100">
                    <Icon className="h-[18px] w-[18px]" aria-hidden="true" />
                  </span>
                  <span className="text-caption font-semibold leading-tight text-ink-soft md:text-label">
                    {tile.label}
                  </span>

                </SmartLink>
              );
            })}
          </div>
        </section>

        {/* مواقيت الصلاة: نفس الودجت المحسوبة على الجهاز */}
        <section aria-label="مواقيت الصلاة">
          <PrayerTimesHero />
        </section>

        {/* ذكر اليوم + الورد */}
        <section className="grid gap-4 lg:grid-cols-2" aria-label="ذكر اليوم وورد الختمة">
          <DailyDhikrCard />
          <WirdCard />
        </section>

        {/* أقسام الموقع كصفوف داخل بطاقة واحدة */}
        <section aria-labelledby="sections-heading">
          <div className="overflow-hidden rounded-[1.5rem] border border-border bg-surface shadow-e1">
            <CardHeader eyebrow="الأقسام" title="استكشف أقسام الموقع" id="sections-heading" />
            <ul className="grid md:grid-cols-2 lg:grid-cols-3">
              {features.map((feature) => {
                const Icon = feature.icon;
                return (
                  <li
                    key={feature.to}
                    className="border-b border-border/60 last:border-b-0 lg:[&:nth-last-child(-n+3)]:border-b-0"
                  >
                    <SmartLink
                      to={feature.to}
                      className="group flex min-h-[64px] items-center gap-3 px-4 py-3 transition-base hover:bg-brand-50/70 md:px-5"
                    >
                      <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-brand-50 text-primary ring-1 ring-inset ring-primary/10 transition-base group-hover:bg-brand-100">
                        <Icon className="h-[18px] w-[18px]" aria-hidden="true" />
                      </span>
                      <span className="min-w-0 flex-1">
                        <span className="block text-sm font-bold text-ink transition-base group-hover:text-primary">
                          {feature.title}
                        </span>
                        <span className="mt-0.5 line-clamp-2 block text-caption text-muted-foreground">
                          {feature.desc}
                        </span>
                      </span>
                      <ArrowLeft
                        className="h-4 w-4 shrink-0 text-border-strong transition-base group-hover:-translate-x-0.5 group-hover:text-primary"
                        aria-hidden="true"
                      />
                    </SmartLink>
                  </li>
                );
              })}
            </ul>
          </div>
        </section>

        {/* سور مختارة + التصنيفات */}
        <section className="grid gap-4 lg:grid-cols-2" aria-labelledby="surahs-heading">
          <div className="h-fit overflow-hidden rounded-[1.5rem] border border-border bg-surface shadow-e1">
            <CardHeader
              eyebrow="القرآن الكريم"
              title="سور مختارة"
              id="surahs-heading"
              to="/quran"
              action="فهرس السور"
            />
            <ul className="grid sm:grid-cols-2">
              {POPULAR_SURAHS.map((surah) => (
                <li key={surah.slug} className="border-b border-border/60 last:border-b-0">
                  <SmartLink
                    to={`/quran/${surah.slug}`}
                    title={`قراءة واستماع سورة ${surah.name} مكتوبة كاملة`}
                    className="group flex min-h-[54px] items-center justify-between gap-2 px-4 py-2 transition-base hover:bg-brand-50/70"
                  >
                    <span className="font-quran text-[1.05rem] font-bold text-ink transition-base group-hover:text-primary">
                      سورة {surah.name}
                    </span>
                    <span className="shrink-0 rounded-full bg-surface-muted px-2 py-0.5 text-caption tabular-numbers text-muted-foreground">
                      {surah.ayahs} آية
                    </span>
                  </SmartLink>
                </li>
              ))}
            </ul>
          </div>

          <div className="grid gap-4">
            <div className="overflow-hidden rounded-[1.5rem] border border-border bg-surface shadow-e1">
              <CardHeader eyebrow="الأدعية" title="تصنيفات الأدعية" to="/duas" action="كل الأدعية" />
              <ul className="flex flex-wrap gap-2 p-4">
                {Object.values(DUA_CATEGORY_SLUGS).map((cat) => (
                  <CategoryChip key={cat.slug} to={`/duas/${cat.slug}`} title={cat.title}>
                    أدعية {cat.category}
                  </CategoryChip>
                ))}
              </ul>
            </div>

            <div className="overflow-hidden rounded-[1.5rem] border border-border bg-surface shadow-e1">
              <CardHeader eyebrow="الحديث" title="أبواب الحديث" to="/hadith" action="كل الكتب" />
              <ul className="flex flex-wrap gap-2 p-4">
                {Object.values(HADITH_CATEGORY_SLUGS).map((cat) => (
                  <CategoryChip key={cat.slug} to={`/hadith/${cat.slug}`} title={cat.title}>
                    {cat.category}
                  </CategoryChip>
                ))}
              </ul>
            </div>
          </div>
        </section>

        {/* آية اليوم */}
        <section>
          <div className="relative overflow-hidden rounded-[1.75rem] bg-gradient-emerald px-6 py-8 text-center text-primary-foreground shadow-emerald md:px-12 md:py-12">
            <div className="absolute inset-0 pattern-arabesque opacity-[0.08]" aria-hidden="true" />
            <div
              className="pointer-events-none absolute inset-1.5 rounded-[1.45rem] border border-gold-500/20"
              aria-hidden="true"
            />
            <div className="relative">
              <p className="eyebrow eyebrow-on-emerald mb-3">آية اليوم • {today}</p>
              <p className="mx-auto mb-0 max-w-3xl font-quran text-[1.35rem] leading-[2.1] md:text-[1.85rem]">
                {verse.text}
              </p>
              <span aria-hidden="true" className="mx-auto mt-5 block h-px w-16 bg-gold-500/50" />
              <p className="mb-0 mt-3 font-display text-[13px] font-semibold text-accent-on-emerald">
                {verse.ref}
              </p>
            </div>
          </div>
        </section>

        {/* أسئلة شائعة */}
        <section aria-labelledby="home-faq-heading">
          <div className="overflow-hidden rounded-[1.5rem] border border-border bg-surface shadow-e1">
            <div className="flex items-center gap-2 border-b border-border/70 px-4 py-3.5 md:px-5">
              <span className="flex h-9 w-9 items-center justify-center rounded-xl bg-brand-50 text-primary ring-1 ring-inset ring-primary/10">
                <HelpCircle className="h-4 w-4" aria-hidden="true" />
              </span>
              <div>
                <p className="eyebrow mb-0.5">أسئلة وأجوبة</p>
                <h2
                  id="home-faq-heading"
                  className="mb-0 font-display text-[1.05rem] font-bold leading-snug text-ink md:text-[1.15rem]"
                >
                  أسئلة شائعة
                </h2>
              </div>
            </div>
            <div className="grid md:grid-cols-2">
              {HOME_FAQS.map((faq) => (
                <article
                  key={faq.question}
                  className="border-b border-border/60 px-4 py-3.5 last:border-b-0 md:px-5 md:[&:nth-last-child(2)]:border-b-0"
                >
                  <h3 className="mb-1 text-sm font-bold leading-relaxed text-ink">{faq.question}</h3>
                  <p className="mb-0 text-label text-muted-foreground">{faq.answer}</p>
                </article>
              ))}
            </div>
          </div>
        </section>
      </div>
    </Layout>
  );
};

export default Index;
