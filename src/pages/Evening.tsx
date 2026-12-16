import { Moon } from "lucide-react";
import { AzkarPage } from "@/components/AzkarPage";
import { SEO } from "@/components/SEO";

const Evening = () => (
  <>
    <SEO />
    <AzkarPage
      category="evening"
      title="أذكار المساء"
      subtitle="اختم يومك بذكر الله من العصر إلى المغرب"
      Icon={Moon}
      gradient="from-indigo-800 via-purple-800 to-violet-900"
    />
  </>
);
export default Evening;
