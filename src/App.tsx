import { MotionConfig } from "framer-motion";
import { RouteMotion } from "./components/RouteMotion";
import { lazy, Suspense, useEffect } from "react";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { BrowserRouter, Route, Routes, useLocation } from "react-router-dom";
import { Toaster } from "@/components/ui/toaster";
import { TooltipProvider } from "@/components/ui/tooltip";
import { QuranAudioProvider } from "@/contexts/QuranAudioContext";
import { ThemeProvider } from "@/hooks/use-theme";
import { MiniPlayer } from "@/components/MiniPlayer";
import { prefetchPriorityRoutes } from "@/lib/route-prefetch";
import Index from "./pages/Index.tsx";

const Morning = lazy(() => import("./pages/Morning.tsx"));
const Evening = lazy(() => import("./pages/Evening.tsx"));
const Duas = lazy(() => import("./pages/Duas.tsx"));
const Hadith = lazy(() => import("./pages/Hadith.tsx"));
const Favorites = lazy(() => import("./pages/Favorites.tsx"));
const Tasbih = lazy(() => import("./pages/Tasbih.tsx"));
const Qibla = lazy(() => import("./pages/Qibla.tsx"));
const Quran = lazy(() => import("./pages/Quran.tsx"));
const Quiz = lazy(() => import("./pages/Quiz.tsx"));
const Profile = lazy(() => import("./pages/Profile.tsx"));
const Auth = lazy(() => import("./pages/Auth.tsx"));
const Admin = lazy(() => import("./pages/Admin.tsx"));
const Search = lazy(() => import("./pages/Search.tsx"));
const Privacy = lazy(() => import("./pages/Privacy.tsx"));
const NotFound = lazy(() => import("./pages/NotFound.tsx"));

const queryClient = new QueryClient();

const PageLoader = () => (
  <div
    className="container space-y-4 pb-10 pt-3 md:space-y-5 md:pt-6"
    role="status"
    aria-live="polite"
  >
    <span className="sr-only">جاري تحميل الصفحة</span>
    <div className="skeleton h-[210px] w-full rounded-[1.75rem] md:h-[240px]" />
    <div className="grid grid-cols-4 gap-2 md:gap-3">
      {[0, 1, 2, 3].map((i) => (
        <div key={i} className="skeleton h-[84px] rounded-2xl md:h-[68px]" />
      ))}
    </div>
    <div className="skeleton h-[170px] w-full rounded-[1.5rem]" />
    <div className="skeleton h-[120px] w-full rounded-[1.5rem]" />
  </div>
);

/**
 * أي تنقّل بين صفحتين بيبدأ من فوق. من غير كده الواحد يضغط لينك تحت
 * في الصفحة الطويلة، فتفتح الصفحة الجديدة وهو في نصها.
 * اللينكات اللي فيها # بتسيب المتصفح ينزل على العنصر بنفسه.
 */
const ScrollToTop = () => {
  const { pathname, hash } = useLocation();
  useEffect(() => {
    if (hash) return;
    window.scrollTo({ top: 0, left: 0, behavior: "auto" });
  }, [pathname, hash]);
  return null;
};

const App = () => {
  useEffect(() => {
    return prefetchPriorityRoutes(["/morning", "/evening", "/quran"]);
  }, []);

  return (
    <ThemeProvider>
    <QueryClientProvider client={queryClient}>
      <QuranAudioProvider>
        <TooltipProvider>
          <Toaster />
          
          <BrowserRouter>
            <MotionConfig reducedMotion="user">
            <ScrollToTop />
            <Suspense fallback={<PageLoader />}>
              <RouteMotion />
              <Routes>
                <Route path="/" element={<Index />} />
                <Route path="/search" element={<Search />} />
                {/* Morning Azkar & descriptive aliases */}
                <Route path="/morning" element={<Morning />} />
                <Route path="/azkar-al-sabah" element={<Morning />} />
                <Route path="/morning-azkar" element={<Morning />} />

                {/* Evening Azkar & descriptive aliases */}
                <Route path="/evening" element={<Evening />} />
                <Route path="/azkar-al-masaa" element={<Evening />} />
                <Route path="/evening-azkar" element={<Evening />} />

                {/* Duas, category slugs & descriptive aliases */}
                <Route path="/duas" element={<Duas />} />
                <Route path="/duas/:categorySlug" element={<Duas />} />
                <Route path="/islamic-duas" element={<Duas />} />

                {/* Prophetic Hadiths, category slugs & descriptive aliases */}
                <Route path="/hadith" element={<Hadith />} />
                <Route path="/hadith/:categorySlug" element={<Hadith />} />
                <Route path="/prophetic-hadiths" element={<Hadith />} />
                <Route path="/ahadith-nabawiya" element={<Hadith />} />
                <Route path="/ahadith" element={<Hadith />} />

                {/* Favorites */}
                <Route path="/favorites" element={<Favorites />} />

                {/* Tasbih & descriptive aliases */}
                <Route path="/tasbih" element={<Tasbih />} />
                <Route path="/electronic-tasbih" element={<Tasbih />} />

                {/* Qibla */}
                <Route path="/qibla" element={<Qibla />} />
                <Route path="/qibla-direction" element={<Qibla />} />

                {/* Quran, Surah descriptive URLs & aliases */}
                <Route path="/quran" element={<Quran />} />
                <Route path="/quran/:surahSlug" element={<Quran />} />
                <Route path="/holy-quran" element={<Quran />} />

                {/* Quiz & descriptive aliases */}
                <Route path="/quiz" element={<Quiz />} />
                <Route path="/islamic-quiz" element={<Quiz />} />

                {/* سياسة الخصوصية: صفحة ثابتة مطلوبة للـPlay Store */}
                <Route path="/privacy" element={<Privacy />} />

                {/* User & Admin routes */}
                <Route path="/profile" element={<Profile />} />
                <Route path="/auth" element={<Auth />} />
                <Route path="/admin" element={<Admin />} />
                <Route path="*" element={<NotFound />} />
              </Routes>
            </Suspense>
            <MiniPlayer />
            </MotionConfig>
          </BrowserRouter>
        </TooltipProvider>
      </QuranAudioProvider>
    </QueryClientProvider>
    </ThemeProvider>
  );
};

export default App;
