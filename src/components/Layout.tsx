import { ReactNode } from "react";
import { Navbar } from "./Navbar";
import { Footer } from "./Footer";

/**
 * هيكل الصفحة: شريط علوي (والدرج بتاعه على الموبايل)، المحتوى، والفوتر.
 *
 * مفيش شريط تنقّل سفلي في الموقع: الشريط السفلي بقى في تطبيق أندرويد بس،
 * عشان الموقع ما يبقاش شكله تطبيق مقلّد. مفيش مساحة محجوزة تحت المحتوى
 * كمان، فالفوتر بقى ملزوق في آخر الصفحة زي أي موقع.
 */
export function Layout({ children }: { children: ReactNode }) {
  return (
    <div className="min-h-screen flex flex-col bg-background">
      <Navbar />
      <main className="flex-1">{children}</main>
      <Footer />
    </div>
  );
}
