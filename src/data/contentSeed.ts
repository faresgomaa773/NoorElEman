/**
 * Build-time content source for the seed scripts only.
 *
 * This module pulls in the quiz answer key (`src/data/quizAnswers.ts`), so it
 * must never be imported by anything that ships to the browser: bundling it
 * would put the key back into the published JavaScript. Only
 * `scripts/export-content-sql.mjs` and `scripts/generate-question-seed.mjs`
 * import it, and they run in Node at build time.
 */
import { DEFAULT_AZKAR, DEFAULT_DUAS } from "./islamicData";
import { DEFAULT_QUESTIONS } from "./quizQuestions";
import { QUIZ_ANSWERS } from "./quizAnswers";

export { DEFAULT_AZKAR, DEFAULT_DUAS };

/** A question with its answer key merged back in, for the seed SQL. */
export const SEED_QUESTIONS = DEFAULT_QUESTIONS.map((question) => {
  const answer = QUIZ_ANSWERS[question.id];
  if (!answer) {
    throw new Error(`no answer key for question ${question.id}`);
  }
  return {
    ...question,
    correct_answer: answer.correct_answer,
    explanation: answer.explanation,
  };
});
