#!/usr/bin/env node
// يولّد src/styles/dark-tokens.css من design/tokens.json (قسم darkMode.cssVars).
// الملف المولّد ممنوع يتعدّل بإيد: عدّل design/tokens.json وشغّل السكربت.
import { readFileSync, writeFileSync } from "node:fs";

const tokens = JSON.parse(readFileSync("design/tokens.json", "utf8"));
const vars = tokens.darkMode?.cssVars;
if (!vars || Object.keys(vars).length === 0) {
  console.error("design/tokens.json: darkMode.cssVars فاضي");
  process.exit(1);
}

const groups = { gradients: [], shadows: [] };
const lines = [];
for (const [name, value] of Object.entries(vars)) {
  lines.push(`    ${name}: ${value};`);
}

const css = `/* مولّد من design/tokens.json بقسم darkMode.cssVars — متعدّلوش بإيد. */
:root.dark {
${lines.join("\n")}
}
`;
writeFileSync("src/styles/dark-tokens.css", css, "utf8");
console.log(`dark-tokens.css: ${Object.keys(vars).length} متغير`);
