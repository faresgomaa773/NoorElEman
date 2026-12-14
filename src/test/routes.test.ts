import { describe, it, expect } from "vitest";
import { readFileSync, readdirSync } from "node:fs";

/**
 * حراسة جدول المسارات: كل صفحة موجودة في src/pages لازم يكون لها مسار
 * في App.tsx، والمسارات ما تتكرّرش. الصفحة اللي من غير مسار بتبقى 404
 * من غير ما حد ياخد باله — ده اللي حصل مع صفحة القبلة.
 */
const app = readFileSync("src/App.tsx", "utf8");

const paths = [...app.matchAll(/<Route\s+path="([^"]+)"/g)].map((match) => match[1]);

const pagesOnDisk = readdirSync("src/pages")
  .filter((file) => file.endsWith(".tsx"))
  .map((file) => file.replace(/\.tsx$/, ""));

describe("route table", () => {
  it("routes the qibla page", () => {
    expect(paths).toContain("/qibla");
  });

  it("declares every route exactly once", () => {
    const duplicates = paths.filter((path, index) => paths.indexOf(path) !== index);
    expect(duplicates).toEqual([]);
  });

  it("has a route for every page that is not a helper", () => {
    // Index هو الصفحة الرئيسية على "/" و NotFound صفحة الخطأ على "*"
    const helpers = new Set(["Index", "NotFound"]);
    const unrouted = pagesOnDisk.filter((page) => {
      if (helpers.has(page)) return false;
      return !paths.some((path) => path.toLowerCase().includes(page.toLowerCase()));
    });
    expect(unrouted).toEqual([]);
  });
});
