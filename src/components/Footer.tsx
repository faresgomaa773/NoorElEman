import { Link } from "react-router-dom";
import { Sparkles, Heart } from "lucide-react";

const publicLinks = [
  { to: "/search", label: "البحث", title: "البحث في الموقع" },
  { to: "/qibla", label: "اتجاه القبلة", title: "تحديد اتجاه القبلة" },
  { to: "/morning", label: "أذكار الصباح مكتوبة", title: "قراءة أذكار الصباح الصحيحة من حصن المسلم" },
  { to: "/evening", label: "أذكار المساء مكتوبة", title: "قراءة أذكار المساء الصحيحة من حصن المسلم" },
  { to: "/duas", label: "الأدعية المأثورة", title: "أدعية من القرآن الكريم والسنة النبوية" },
  { to: "/hadith", label: "الأحاديث النبوية", title: "أحاديث نبوية صحيحة مع الشرح من الصحيحين والأربعين النووية" },
  { to: "/quran", label: "المصحف الشريف", title: "قراءة واستماع القرآن الكريم كاملاً" },
  { to: "/tasbih", label: "السبحة الإلكترونية", title: "عداد التسبيح والاستغفار الإلكتروني" },
  { to: "/quiz", label: "الاختبارات الدينية", title: "أسئلة دينية تفاعلية في القرآن والسيرة" },
  { to: "/privacy", label: "سياسة الخصوصية", title: "إيه اللي بيتخزن وإيه اللي بيتبعت، وإزاي تمسح بياناتك" },
];

export function Footer() {
  return (
    <footer className="mt-16 border-t border-gold-500/25 bg-gradient-emerald text-panel-foreground">
      <div className="container py-10 md:py-12">
        <div className="grid gap-8 text-center md:grid-cols-3 md:gap-10 md:text-right">
          <div>
            <Link
              to="/"
              className="mb-3 inline-flex min-h-[44px] items-center justify-center gap-2 font-display text-lg font-bold text-panel-foreground transition-fast hover:opacity-90 md:justify-start"
            >
              <span className="flex h-9 w-9 items-center justify-center rounded-xl bg-white/10 ring-1 ring-inset ring-gold-500/30">
                <Sparkles className="h-4 w-4 text-accent-on-emerald" aria-hidden="true" />
              </span>
              نور الإيمان
            </Link>
            <p className="text-[13px] leading-relaxed text-panel-foreground">
              منصة شاملة للأذكار والأدعية والقرآن الكريم، نسأل الله أن يجعلها في موازين حسناتنا.
            </p>
          </div>

          <nav aria-label="روابط أقسام الموقع">
            <h3 className="eyebrow eyebrow-on-emerald mb-2">أقسام الموقع</h3>
            <ul className="grid grid-cols-2 gap-x-4 text-[13px]">
              {publicLinks.map((item) => (
                <li key={item.to}>
                  <Link
                    to={item.to}
                    title={item.title}
                    className="inline-flex min-h-[44px] items-center py-1 text-panel-foreground underline-offset-4 transition-fast hover:text-accent-on-emerald hover:underline"
                  >
                    {item.label}
                  </Link>
                </li>
              ))}
            </ul>
          </nav>

          <div>
            <h3 className="eyebrow eyebrow-on-emerald mb-2">دعاء</h3>
            <p className="font-quran text-[1.05rem] leading-[2] text-accent-on-emerald">
              "اللَّهُمَّ تَقَبَّلْ مِنَّا إِنَّكَ أَنْتَ السَّمِيعُ الْعَلِيمُ"
            </p>
          </div>
        </div>

        <div className="mt-8 flex flex-col items-center gap-2 border-t border-white/10 pt-5 text-caption text-panel-foreground/85">
          <div className="flex items-center justify-center gap-1.5">
            صُنع بـ <Heart className="h-3 w-3 fill-gold-400 text-gold-400" aria-hidden="true" /> لخدمة الإسلام والمسلمين
          </div>
          <div className="flex items-center gap-1">
            <span>©</span>
            <span className="tabular-numbers">{new Date().getFullYear()}</span>
            <span>نور الإيمان. جميع الحقوق محفوظة.</span>
          </div>
        </div>
      </div>
    </footer>
  );
}
