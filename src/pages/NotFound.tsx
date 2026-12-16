import { SEO } from "@/components/SEO";
import { Button } from "@/components/ui/button";
import { Link } from "react-router-dom";
import { Home, Search } from "lucide-react";
import { Layout } from "@/components/Layout";

const NotFound = () => {
  return (
    <Layout>
      <SEO
        noindex
        title="الصفحة غير موجودة | نور الإيمان"
        description="هذه الصفحة غير موجودة، يمكنك العودة إلى نور الإيمان."
      />
      <section className="container flex min-h-[60vh] flex-col items-center justify-center py-16 text-center">
        <p className="font-display text-[3.5rem] font-extrabold leading-none text-primary/25">٤٠٤</p>
        <h1 className="mt-4 font-display text-2xl font-bold text-ink sm:text-3xl">
          الصفحة غير موجودة
        </h1>
        <p className="mx-auto mt-2 max-w-md text-label text-muted-foreground">
          يمكن الرابط قديم أو فيه خطأ في الكتابة. تقدر ترجع للرئيسية أو تدوّر على اللي محتاجه.
        </p>
        <div className="mt-6 flex flex-wrap items-center justify-center gap-2">
          <Button asChild variant="emerald" className="h-11">
            <Link to="/">
              <Home className="h-4 w-4" aria-hidden="true" />
              الرئيسية
            </Link>
          </Button>
          <Button asChild variant="outline" className="h-11">
            <Link to="/search">
              <Search className="h-4 w-4" aria-hidden="true" />
              ابحث في الموقع
            </Link>
          </Button>
        </div>
      </section>
    </Layout>
  );
};

export default NotFound;
