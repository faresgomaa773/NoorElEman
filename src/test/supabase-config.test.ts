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
