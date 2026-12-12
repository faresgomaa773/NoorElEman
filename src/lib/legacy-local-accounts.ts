/**
 * Accounts used to be created in localStorage whenever Supabase was missing or
 * returned an error. Those rows hold a password hash on the visitor's device and
 * mean nothing on the server, so the first load after this change removes them.
 * Favourites, reading settings and tasbih counters are kept.
 */
const CLEANUP_MARKER = "al_noor_legacy_local_auth_cleared_v1";

const LEGACY_AUTH_KEYS = [
  "al_noor_local_db_accounts",
  "al_noor_local_db_session",
  "al_noor_local_db_user_roles",
  "al_noor_local_db_profiles",
  "al_noor_local_db_quiz_attempts",
  "al_noor_regular_signup_users_v1",
];

export function clearLegacyLocalAccounts(): void {
  if (typeof window === "undefined") return;
  try {
    if (window.localStorage.getItem(CLEANUP_MARKER)) return;
    LEGACY_AUTH_KEYS.forEach((key) => window.localStorage.removeItem(key));
    window.localStorage.setItem(CLEANUP_MARKER, new Date().toISOString());
  } catch {
    // Storage can be blocked entirely; nothing to clean then.
  }
}
