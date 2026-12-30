import { describe, it, expect } from "vitest";
import { supabaseConfigProblem } from "../integrations/supabase/config";

const PROJECT_URL = "https://abcdefghijklmnopqrst.supabase.co";
const KEY = "sb_publishable_x";

describe("supabase configuration", () => {
  it("accepts a full project URL with a key", () => {
    expect(supabaseConfigProblem(PROJECT_URL, KEY)).toBeNull();
  });

  it("rejects a bare project ref, which is what broke the site", () => {
    const problem = supabaseConfigProblem("abcdefghijklmnopqrst", KEY);
    expect(problem).toContain("VITE_SUPABASE_URL");
    expect(problem).toContain("abcdefghijklmnopqrst");
    expect(problem).toContain("supabase.co");
  });

  it("names the variable that is missing", () => {
    expect(supabaseConfigProblem(undefined, KEY)).toContain("VITE_SUPABASE_URL");
    expect(supabaseConfigProblem(PROJECT_URL, "   ")).toContain("VITE_SUPABASE_PUBLISHABLE_KEY");
  });
});

it("allows local development and legacy public tokens only", () => {
  const token = (role: string) => "header." + btoa(JSON.stringify({ role })).replace(/=+$/, "") + ".signature";
  expect(supabaseConfigProblem("http://127.0.0.1:54321", token("anon"))).toBeNull();
  for (const key of [token("service_role"), "sb_secret_example", "malformed"]) {
    expect(supabaseConfigProblem(PROJECT_URL, key)).toContain("PUBLISHABLE_KEY");
  }
});

it("rejects remote HTTP, URL credentials and query strings without logging them", () => {
  for (const url of ["http://abcdefghijklmnopqrst.supabase.co", "https://name:private@abcdefghijklmnopqrst.supabase.co", PROJECT_URL + "?key=private"]) {
    const issue = supabaseConfigProblem(url, KEY);
    expect(issue).toContain("VITE_SUPABASE_URL");
    expect(issue).not.toContain("private");
  }
});
