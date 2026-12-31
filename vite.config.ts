import { isBrowserKey } from "./src/integrations/supabase/public-config";
import { defineConfig } from "vite";
import react from "@vitejs/plugin-react-swc";
import path from "path";
import { FontaineTransform } from "fontaine";
import { VitePWA } from "vite-plugin-pwa";

// https://vitejs.dev/config/
export default defineConfig({
  server: {
    // Bound to loopback: the dev server is not a public service, and a Vite
    // dev server reachable from the network is a file-read surface (see
    // docs/security-audit.md, S6). Pass --host only when you mean it.
    host: "127.0.0.1",
    port: 3000,
    strictPort: true,
    hmr: false,
    allowedHosts: ["localhost", "127.0.0.1"],
  },
  plugins: [
    {
      name: "noor-public-environment",
      configResolved({ env }) {
        for (const [name, value] of Object.entries(env)) {
          if (!name.startsWith("VITE_") || !value) continue;
          const key = String(value).trim();
          if (key.startsWith("sb_secret_") || /SUPABASE.*(SECRET|SERVICE_ROLE)/i.test(name) ||
              (name === "VITE_SUPABASE_PUBLISHABLE_KEY" && !isBrowserKey(key))) {
            throw new Error("Unsafe public Supabase configuration. Use a publishable or legacy anon key.");
          }
        }
      },
    },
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
        // Only hashed assets are precached. The 114 prerendered surah pages are
        // megabytes, so pages are cached at runtime instead of at install.
        globPatterns: ["**/*.{css,woff2,png,svg,ico}"],
        navigateFallback: null,
        // No navigateFallback on purpose. With generateSW that option registers a
        // NavigationRoute bound to a fallback URL, and because no HTML page is
        // precached it answers *every* navigation with that page - the whole site
        // showed "no internet" while the network was fine. The plugin defaults to
        // navigateFallback: "index.html", so it has to be disabled explicitly.
        // Offline navigation is served by the NetworkFirst route below from the
        // pages the visitor already opened. A real offline page needs
        // injectManifest.
        cleanupOutdatedCaches: true,
        runtimeCaching: [
          {
            urlPattern: ({ url, sameOrigin }) => sameOrigin && url.pathname.startsWith("/mushaf/"),
            handler: "CacheFirst",
            options: {
              cacheName: "noor-mushaf-v1",
              expiration: { maxEntries: 730, maxAgeSeconds: 60 * 60 * 24 * 90 },
              cacheableResponse: { statuses: [200] },
            },
          },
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
            urlPattern: /\.(?:js|woff2|webp|png|svg|ico)$/,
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
  build: {
    rollupOptions: {
      output: {
        manualChunks(id) {
          if (id.endsWith("/scripts/surahs.mjs")) return "surah-index";
          if (id.includes("/node_modules/@supabase/")) return "supabase";
          if (/\/node_modules\/(react|react-dom|scheduler|react-router|react-router-dom)\//.test(id)) return "react";
        },
      },
    },
  },
  resolve: {
    alias: {
      "@": path.resolve(__dirname, "./src"),
    },
    dedupe: ["react", "react-dom", "react/jsx-runtime", "react/jsx-dev-runtime", "@tanstack/react-query", "@tanstack/query-core"],
  },
});
