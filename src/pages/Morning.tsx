import { Sun } from "lucide-react";
import { AzkarPage } from "@/components/AzkarPage";
import { SEO } from "@/components/SEO";

const Morning = () => (
  <>
    <SEO />
    <AzkarPage
      category="morning"
      title="أذكار الصباح"
      subtitle="احفظ يومك بذكر الله من الفجر إلى طلوع الشمس"
      Icon={Sun}
      gradient="from-[#113125] via-[#1d4a37] to-[#2d6a4f]"
    />
  </>
);
export default Morning;
