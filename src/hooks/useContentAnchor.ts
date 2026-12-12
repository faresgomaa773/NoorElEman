import { useEffect } from "react";
import { useLocation } from "react-router-dom";

/** Focus a search result when its list has rendered. Leave ordinary links alone. */
export function useContentAnchor(items: readonly unknown[]) {
  const { hash } = useLocation();
  useEffect(() => {
    if (!hash.startsWith("#content-") || !items.length) return;
    const target = document.getElementById(hash.slice(1));
    target?.focus({ preventScroll: true });
    target?.scrollIntoView({ block: "center", behavior: "instant" });
  }, [hash, items]);
}
