import { createRoot } from "react-dom/client";
import { HelmetProvider } from "react-helmet-async";
import App from "./App.tsx";
import "./index.css";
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
