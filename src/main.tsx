import { createRoot } from "react-dom/client";
import { HelmetProvider } from "react-helmet-async";
import App from "./App.tsx";
import "./index.css";
// Self-hosted Arabic fonts: no Google Fonts request, no third-party origin.
import "@fontsource-variable/fustat";
import "@fontsource-variable/noto-naskh-arabic";
import "@fontsource/amiri/arabic-400.css";
import { clearLegacyLocalAccounts } from "./lib/legacy-local-accounts";
import { registerServiceWorker } from "./lib/service-worker";
import { ErrorBoundary } from "./components/ErrorBoundary";

// Runs once per browser: drops accounts that only ever existed on the device.
clearLegacyLocalAccounts();

const root = document.getElementById("root");
if (!root) throw new Error("Application root is missing");
createRoot(root).render(
  <ErrorBoundary>
    <HelmetProvider>
      <App />
    </HelmetProvider>
  </ErrorBoundary>
);

registerServiceWorker();
