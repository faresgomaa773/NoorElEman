import { describe, it, expect } from "vitest";
import { readFileSync, readdirSync } from "node:fs";
import path from "node:path";

// S2 in docs/security-audit-pass-2.md. `connect-src https:` let any script send
// whatever it found to any host, which is the one thing a CSP exists to stop.
// These tests keep the policy an explicit list and keep that list complete, so
// tightening it cannot quietly break audio, search or the quiz.

const ROOT = path.resolve(__dirname, "../..");

function cspDirective(name: string): string[] {
  const vercel = JSON.parse(readFileSync(path.join(ROOT, "vercel.json"), "utf8")) as {
    headers: { source: string; headers: { key: string; value: string }[] }[];
  };
  const global = vercel.headers.find((block) => block.source === "/(.*)");
  const policy = global?.headers.find((header) => header.key === "Content-Security-Policy")?.value ?? "";
  const directive = policy
    .split(";")
    .map((part) => part.trim())
    .find((part) => part.startsWith(`${name} `));
  return directive ? directive.split(/\s+/).slice(1) : [];
}

function walk(dir: string, out: string[] = []): string[] {
  for (const entry of readdirSync(dir, { withFileTypes: true })) {
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) walk(full, out);
    else if (/\.(tsx?|html)$/.test(entry.name)) out.push(full);
  }
  return out;
}

/** Origins that appear as text, not as something the browser fetches. */
const NOT_FETCHED = new Set([
  "schema.org",
  "nooreleman.site",
  "www.nooreleman.site",
  "local.invalid",
  "github.com",
  "reactrouter.com",
  "reactjs.org",
  "www.w3.org",
]);

function hostAllowed(host: string, allowed: string[]): boolean {
  return allowed.some((entry) => {
    const clean = entry.replace(/^https:\/\//, "");
    if (clean === host) return true;
    if (clean.startsWith("*.")) return host === clean.slice(2) || host.endsWith(`.${clean.slice(2)}`);
    return false;
  });
}

describe("Content Security Policy", () => {
  it("does not allow arbitrary https origins to connect or play media", () => {
    for (const directive of ["connect-src", "media-src"]) {
      const values = cspDirective(directive);
      expect(values.length, `${directive} must be explicit`).toBeGreaterThan(0);
      expect(values, `${directive} must not allow every https origin`).not.toContain("https:");
      expect(values, `${directive} must not allow a bare wildcard`).not.toContain("*");
    }
  });

  it("covers every host the app actually calls", () => {
    const allowed = [...cspDirective("connect-src"), ...cspDirective("media-src")];
    const sources = [...walk(path.join(ROOT, "src")).filter((file) => !file.includes(`${path.sep}test${path.sep}`)), path.join(ROOT, "index.html")];
    const hosts = new Set<string>();
    for (const file of sources) {
      for (const match of readFileSync(file, "utf8").matchAll(/https:\/\/([a-z0-9][a-z0-9.-]*)/gi)) {
        hosts.add(match[1].toLowerCase());
      }
    }
    const missing = [...hosts].filter((host) => !NOT_FETCHED.has(host) && !hostAllowed(host, allowed));
    expect(missing).toEqual([]);
  });

  it("keeps framing, objects and base URIs locked", () => {
    expect(cspDirective("frame-ancestors")).toEqual(["'none'"]);
    expect(cspDirective("object-src")).toEqual(["'none'"]);
    expect(cspDirective("base-uri")).toEqual(["'self'"]);
    expect(cspDirective("frame-src")).toEqual(["'none'"]);
  });
});
