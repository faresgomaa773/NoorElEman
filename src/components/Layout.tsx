import { ReactNode } from "react";
import { Navbar } from "./Navbar";
import { Footer } from "./Footer";

export function Layout({ children, bottomBar }: { children: ReactNode; bottomBar?: ReactNode }) {
  return (
    <div className="min-h-screen flex flex-col bg-background">
      <Navbar />
      <main className="flex-1">{children}</main>
      <Footer />
      {bottomBar && (
        <>
          {/* مساحة بتحرّي الشريط السفلي الثابت عشان ما يغطّيش آخر الصفحة */}
          <div className="h-[calc(4.25rem+env(safe-area-inset-bottom))] lg:hidden" aria-hidden="true" />
          {bottomBar}
        </>
      )}
    </div>
  );
}
