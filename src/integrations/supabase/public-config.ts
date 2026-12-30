// Build-time guard only. Authorization is enforced by Postgres, never by these claims.
export function isBrowserKey(key: string) {
  if (/^sb_publishable_[a-zA-Z0-9_-]+$/.test(key)) return true;
  const parts = key.split(".");
  if (parts.length !== 3 || !parts.every(p => /^[\w-]+$/.test(p))) return false;
  try {
    const body = JSON.parse(atob(parts[1].replace(/-/g, "+").replace(/_/g, "/")));
    return body?.role === "anon";
  } catch {
    return false;
  }
}

export function isProjectOrigin(value: string) {
  try {
    const u = new URL(value);
    const local = ["localhost", "127.0.0.1", "[::1]"].includes(u.hostname);
    return (u.protocol === "https:" || (local && u.protocol === "http:")) &&
      !u.username && !u.password && !u.search && !u.hash && u.pathname === "/" &&
      /^https?:\/\/[^\s/?#@]+\/?$/i.test(value);
  } catch {
    return false;
  }
}
