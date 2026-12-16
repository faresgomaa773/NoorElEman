import { describe, it, expect } from "vitest";
import { readFileSync } from "node:fs";
import path from "node:path";

// S7 in docs/security-audit-pass-2.md. The remaining advisories in these three
// packages are fixed by forcing a newer transitive version, not by upgrading a
// direct dependency. The overrides are the whole fix, so the test fails if they
// are dropped or if a fresh install quietly resolves back to a vulnerable one.

const ROOT = path.resolve(__dirname, "../..");

type Lockfile = { packages: Record<string, { version?: string }> };

const MINIMUM: Record<string, string> = {
  "postcss-selector-parser": "6.1.5",
  minimatch: "11.0.1",
  glob: "15.0.5",
};

function compare(a: string, b: string): number {
  const left = a.split(".").map(Number);
  const right = b.split(".").map(Number);
  for (let i = 0; i < Math.max(left.length, right.length); i += 1) {
    const diff = (left[i] ?? 0) - (right[i] ?? 0);
    if (diff !== 0) return diff;
  }
  return 0;
}

describe("dependency overrides", () => {
  it("are declared in package.json", () => {
    const pkg = JSON.parse(readFileSync(path.join(ROOT, "package.json"), "utf8")) as {
      overrides?: Record<string, string>;
    };
    for (const [name, minimum] of Object.entries(MINIMUM)) {
      const override = pkg.overrides?.[name];
      expect(override, `override for ${name}`).toBeTruthy();
      expect(override, `override for ${name} must pin a minimum`).toMatch(/^\^\d+\.\d+\.\d+$/);
      expect(
        compare((override as string).slice(1), minimum),
        `${name} override ${override} must be at least ${minimum}`
      ).toBeGreaterThanOrEqual(0);
    }
  });

  it("resolve to a version without the advisory in the lockfile", () => {
    const lock = JSON.parse(readFileSync(path.join(ROOT, "package-lock.json"), "utf8")) as Lockfile;
    for (const [name, minimum] of Object.entries(MINIMUM)) {
      const resolved = lock.packages[`node_modules/${name}`]?.version;
      expect(resolved, `${name} must be installed`).toBeTruthy();
      expect(compare(resolved as string, minimum), `${name} ${resolved} >= ${minimum}`).toBeGreaterThanOrEqual(0);
    }
  });
});
