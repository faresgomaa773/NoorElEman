import { DURATION, EASE, DISTANCE } from "@/lib/motion";
import { useEffect } from "react";
import { useLocation } from "react-router-dom";

/** Animate the mounted route without remounting forms, scroll containers or audio. */
export function RouteMotion() {
  const { pathname, hash } = useLocation();
  useEffect(() => {
    if (hash || !window.matchMedia || !Element.prototype.animate) return;
    const preference = window.matchMedia("(prefers-reduced-motion: reduce)");
    if (preference.matches) return;
    const main = document.querySelector("main");
    if (!main) return;
    const animations: Animation[] = [];
    const sections = Array.from(main.children).filter(el => !el.matches("script, style, [hidden]"));
    const targets = sections.length ? sections.slice(0, 5) : [main];
    targets.forEach((item, index) => {
      if (["fixed", "sticky"].includes(getComputedStyle(item).position)) return;
      animations.push(item.animate(
        [{ opacity: 0.68, translate: `0 ${DISTANCE.small}px` }, { opacity: 1, translate: "0 0" }],
        { duration: DURATION.surface * 1000, delay: index * 32, easing: `cubic-bezier(${EASE.enter.join(",")})`, fill: "backwards" },
      ));
    });
    const stop = () => animations.forEach(a => a.cancel());
    preference.addEventListener?.("change", stop);
    return () => {
      preference.removeEventListener?.("change", stop);
      stop();
    };
  }, [pathname, hash]);
  return null;
}
