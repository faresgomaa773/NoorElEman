/**
 * Registers the offline worker in production builds only. In development a
 * worker would cache the dev server's modules and hide changes, so it stays off.
 */
export function registerServiceWorker(): void {
  if (typeof window === "undefined") return;
  if (!import.meta.env.PROD) return;
  if (!("serviceWorker" in navigator)) return;

  window.addEventListener("load", () => {
    import("virtual:pwa-register")
      .then(({ registerSW }) => registerSW({ immediate: false }))
      .catch(() => {
        // Offline support is an extra; a failure here must not affect the page.
      });
  });
}
