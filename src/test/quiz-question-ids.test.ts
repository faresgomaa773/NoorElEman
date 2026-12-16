import { describe, it, expect } from "vitest";
import { readFileSync } from "node:fs";
import path from "node:path";
import { DEFAULT_QUESTIONS } from "../data/quizQuestions";

// The quiz sends the question id to submit_quiz_answer, which takes a uuid, and
// the seed inserts the same rows into public.questions. Both only work if every
// bundled question carries a real, stable uuid, and if the seed is regenerated
// whenever the bundle changes.
const UUID_RE = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

describe("bundled quiz questions", () => {
  it("give every question a uuid the RPC can accept", () => {
    const invalid = DEFAULT_QUESTIONS.filter((q) => !UUID_RE.test(q.id)).map((q) => q.id);
    expect(invalid).toEqual([]);
  });

  it("keep those uuids unique", () => {
    const ids = DEFAULT_QUESTIONS.map((q) => q.id);
    expect(new Set(ids).size).toBe(ids.length);
  });

  it("match the generated seed, one insert per question", () => {
    const seed = readFileSync(path.resolve(__dirname, "../../supabase/seed/quiz_questions.sql"), "utf8");
    for (const question of DEFAULT_QUESTIONS) {
      const occurrences = seed.split(`'${question.id}'`).length - 1;
      expect(occurrences, `seed rows for ${question.id}`).toBeGreaterThanOrEqual(1);
      expect(occurrences, `seed rows for ${question.id}`).toBeLessThanOrEqual(2); // id + final select
    }
    expect(seed).not.toMatch(/'q-\d+'/);
  });
});
