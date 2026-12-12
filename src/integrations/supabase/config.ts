/**
 * Supabase configuration is read from Vite environment variables at build time.
 * A missing or malformed value must not take the app down: the client falls back
 * to the bundle so the site stays readable, and the exact problem is logged for
 * whoever deployed it.
 */

const isHttpUrl = (value: string) => /^https?:\/\/[^\s/]+/i.test(value);

/** Returns the reason the configuration is unusable, or null when it is fine. */
export function supabaseConfigProblem(url?: string, key?: string): string | null {
  const trimmedUrl = (url ?? "").trim();
  const trimmedKey = (key ?? "").trim();

  if (!trimmedUrl) {
    return "VITE_SUPABASE_URL is missing. Accounts, points and the admin panel stay read-only.";
  }

  if (!isHttpUrl(trimmedUrl)) {
    return (
      `VITE_SUPABASE_URL must be the full project URL, for example ` +
      `https://<project-ref>.supabase.co — received "${trimmedUrl}". ` +
      `Accounts, points and the admin panel stay read-only.`
    );
  }

  if (!trimmedKey) {
    return "VITE_SUPABASE_PUBLISHABLE_KEY is missing. Accounts, points and the admin panel stay read-only.";
  }

  return null;
}
