import { defineConfig } from "vite";
import react from "@vitejs/plugin-react-swc";
import path from "path";
import { FontaineTransform } from "fontaine";
import { VitePWA } from "vite-plugin-pwa";

// https://vitejs.dev/config/
export default defineConfig({
  server: {
    host: "0.0.0.0",
    port: 3000,
    strictPort: true,
    hmr: false,
    allowedHosts: true,
  },
  plugins: [
    react(),
    // Generates metric-matched fallback @font-face rules so Arabic text does not
    // jump when the webfont swaps in.
    VitePWA({
      registerType: "autoUpdate",
      injectRegister: null,
      // The manifest is hand-written in public/, keep it that way.
      manifest: false,
      workbox: {
        // Only hashed assets are precached. The 114 prerendered surah pages are
        // megabytes, so pages are cached at runtime instead of at install.
        // Precache only what every page needs (styles, fonts, icons). JavaScript
        // chunks and the prerendered pages are cached on first use instead, so a
        // phone does not download the whole app at install time.
        // offline.html is the navigation fallback below: Workbox refuses to bind
        // a fallback URL that is not precached, and without it no navigation
        // route registers at all, so visited pages would not open offline.
        globPatterns: ["**/*.{css,woff2,png,svg,ico}", "offline.html"],
        navigateFallback: "/offline.html",
        navigateFallbackDenylist: [/^\/api\//, /^\/assets\//, /\.(xml|txt|webmanifest)$/],
        cleanupOutdatedCaches: true,
        runtimeCaching: [
          {
            urlPattern: ({ request }) => request.mode === "navigate",
            handler: "NetworkFirst",
            options: {
              cacheName: "noor-pages",
              networkTimeoutSeconds: 4,
              expiration: { maxEntries: 60, maxAgeSeconds: 60 * 60 * 24 * 30 },
            },
          },
          {
            urlPattern: /\.(?:js|woff2|png|svg|ico)$/,
            handler: "CacheFirst",
            options: {
              cacheName: "noor-static",
              expiration: { maxEntries: 60, maxAgeSeconds: 60 * 60 * 24 * 365 },
            },
          },
        ],
      },
    }),
    FontaineTransform.vite({
      fallbacks: ["Noto Naskh Arabic Variable", "system-ui"],
      resolvePath: (id) => (id.startsWith("/") ? path.resolve(__dirname, "public", id.slice(1)) : id),
    }),
  ],
  resolve: {
    alias: {
      "@": path.resolve(__dirname, "./src"),
    },
    dedupe: ["react", "react-dom", "react/jsx-runtime", "react/jsx-dev-runtime", "@tanstack/react-query", "@tanstack/query-core"],
  },
});
