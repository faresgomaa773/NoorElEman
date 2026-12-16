import { describe, it, expect } from "vitest";
import { readFileSync } from "node:fs";
import path from "node:path";

// The hardening migration is the first one that has to be safe to run against a
// database that is already in an unknown, half-migrated state (production is:
// azkar/duas are missing, and some grants never applied). It also has to be
// safe to run twice, because a failed attempt is retried by hand.
//
// Without a Postgres server in this environment, this test asserts the shape
// that makes a migration re-runnable: every CREATE is guarded, or dropped
// first. It also asserts the file carries no transaction control of its own, so
// the caller can run the whole file as one implicit transaction (all-or-nothing).

const FILE = path.resolve(__dirname, "../../supabase/migrations/20261216000000_security_hardening.sql");
const sql = readFileSync(FILE, "utf8");

// Function bodies are not DDL, but DO blocks are: the enum guard and the
// "drop every overload" loops live in them, so only $fn$ bodies are removed.
const stripped = sql
  .replace(/--[^\n]*/g, "")
  .replace(/\$fn\$[\s\S]*?\$fn\$/g, "''");

describe("the hardening migration can run more than once", () => {
  it("guards every table and index", () => {
    const tables = [...stripped.matchAll(/create table (?!if not exists)/gi)];
    expect(tables.map((m) => stripped.slice(m.index, (m.index ?? 0) + 60))).toEqual([]);
    const indexes = [...stripped.matchAll(/create (?:unique )?index (?!if not exists)/gi)];
    expect(indexes.map((m) => stripped.slice(m.index, (m.index ?? 0) + 60))).toEqual([]);
  });

  it("drops each policy and trigger before recreating it", () => {
    const policies = [...stripped.matchAll(/create policy "([^"]+)"\s*\n?\s*on public\.(\w+)/gi)];
    expect(policies.length).toBeGreaterThan(0);
    for (const policy of policies) {
      const name = policy[1];
      const table = policy[2];
      const before = stripped.slice(0, policy.index);
      const dropped = new RegExp(`drop policy if exists "${name}" on public\\.${table}`, "i").test(before);
      expect(dropped, `policy ${name} on ${table} must be dropped first`).toBe(true);
    }

    const triggers = [...stripped.matchAll(/create trigger (\w+)/gi)];
    for (const trigger of triggers) {
      const before = stripped.slice(0, trigger.index);
      const dropped = new RegExp(`drop trigger if exists ${trigger[1]}`, "i").test(before);
      expect(dropped, `trigger ${trigger[1]} must be dropped first`).toBe(true);
    }
  });

  it("drops every function it creates without OR REPLACE", () => {
    const created = [...stripped.matchAll(/create function public\.(\w+)\s*\(([^)]*)\)/gi)];
    expect(created.length).toBeGreaterThan(0);
    for (const fn of created) {
      const before = stripped.slice(0, fn.index);
      const explicit = new RegExp(`drop function if exists public\\.${fn[1]}\\s*\\(`, "i").test(before);
      // or the "drop every overload of this name" loop the safe migration uses
      const loop = new RegExp(`proname = '${fn[1]}'`, "i").test(before);
      expect(explicit || loop, `function ${fn[1]} must be dropped first`).toBe(true);
    }
  });

  it("guards enum creation the same way the safe migration does", () => {
    const types = [...stripped.matchAll(/create type public\.(\w+)/gi)];
    expect(types.length).toBeGreaterThan(0);
    for (const type of types) {
      const before = stripped.slice(0, type.index);
      const guarded = new RegExp(`typname = '${type[1]}'`, "i").test(before);
      expect(guarded, `type ${type[1]} must be created only when missing`).toBe(true);
    }
  });

  it("carries no transaction control of its own", () => {
    expect(stripped).not.toMatch(/^\s*(begin|commit|rollback)\s*;/gim);
  });
});
