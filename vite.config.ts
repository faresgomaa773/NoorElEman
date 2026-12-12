import { defineConfig } from "vite";
import react from "@vitejs/plugin-react-swc";
import path from "path";
import { FontaineTransform } from "fontaine";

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
