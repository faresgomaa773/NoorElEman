import { describe, it, expect } from "vitest";
import { readFileSync, readdirSync } from "node:fs";
import path from "node:path";
import { DEFAULT_QUESTIONS } from "../data/quizQuestions";
import { QUIZ_ANSWERS } from "../data/quizAnswers";

// S1 in docs/security-audit-pass-2.md. The answer key used to ship inside the
// bundle: all 40 `correct_answer` values were readable in /assets/index-*.js,
// so "the server scores it" protected nothing. These tests fail if the key ever
// gets back into anything the browser downloads.

const SRC = path.resolve(__dirname, "..");

/** Files allowed to import the key: the build-time seed source and tests. */
const KEY_IMPORTERS_ALLOWED = new Set([
  path.join("data", "quizAnswers.ts"),
  path.join("data", "contentSeed.ts"),
]);

function walk(dir: string, out: string[] = []): string[] {
  for (const entry of readdirSync(dir, { withFileTypes: true })) {
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) walk(full, out);
    else if (/\.tsx?$/.test(entry.name)) out.push(full);
  }
  return out;
}

describe("quiz answer key", () => {
  it("is absent from the questions the browser receives", () => {
    for (const question of DEFAULT_QUESTIONS) {
      expect(Object.keys(question), question.id).not.toContain("correct_answer");
      expect(Object.keys(question), question.id).not.toContain("explanation");
    }
  });

  it("has exactly one answer for every question, and none left over", () => {
    const questionIds = DEFAULT_QUESTIONS.map((q) => q.id).sort();
    expect(Object.keys(QUIZ_ANSWERS).sort()).toEqual(questionIds);
    for (const id of questionIds) {
      expect(["a", "b", "c", "d"]).toContain(QUIZ_ANSWERS[id].correct_answer);
      expect(QUIZ_ANSWERS[id].explanation.length).toBeGreaterThan(0);
    }
  });

  it("is imported by nothing that ships to the browser", () => {
    const offenders = walk(SRC)
      .filter((file) => !file.includes(`${path.sep}test${path.sep}`))
      .filter((file) => {
        const relative = path.relative(SRC, file);
        return !KEY_IMPORTERS_ALLOWED.has(relative);
      })
      .filter((file) => /from\s+["'][^"']*quizAnswers["']/.test(readFileSync(file, "utf8")))
      .map((file) => path.relative(SRC, file));

    expect(offenders).toEqual([]);
  });
});
