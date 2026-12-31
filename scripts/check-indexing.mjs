#!/usr/bin/env node
// بوابة الفهرسة: بتتأكد إن كل مسار عام في الـsitemap عنده HTML مسبق البناء
// فيه عنوان فريد، وcanonical على نفسه، وعنوان h1 حقيقي، ومحتوى مش shell فاضي،
// وإن المسارات اللي مش للفهرسة (admin/auth/profile/favorites) عندها noindex.
//
// الاستخدام:
//   node scripts/check-indexing.mjs            # على dist/ بعد npm run build
//   node scripts/check-indexing.mjs --url https://nooreleman.site   # على الموقع الحقيقي
import { readFileSync, existsSync } from "node:fs";
import { join } from "node:path";

const SITE = "https://nooreleman.site";
const DIST = join(process.cwd(), "dist");
const urlIndex = process.argv.indexOf("--url");
const REMOTE = urlIndex !== -1 ? process.argv[urlIndex + 1].replace(/\/$/, "") : null;

const NOINDEX_PATHS = ["/admin", "/auth", "/profile", "/favorites"];
const MIN_BODY_CHARS = 400;

function readHtml(routePath) {
  if (REMOTE) {
    return fetch(`${REMOTE}${routePath}`, {redirect:"manual"}).then(async (res) => ({
      status: res.status,
      html: await res.text(),
    }));
  }
  const file = routePath === "/" ? join(DIST, "index.html") : join(DIST, routePath.slice(1), "index.html");
  if (!existsSync(file)) return Promise.resolve({ status: 404, html: "" });
  return Promise.resolve({ status: 200, html: readFileSync(file, "utf8") });
}

async function routesFromSitemap() {
  const xml = REMOTE ? (await readHtml("/sitemap.xml")).html : readFileSync(join(DIST, "sitemap.xml"), "utf8");
  const links = [...xml.matchAll(/<loc>([^<]+)<\/loc>/g)].map(m => m[1]);
  if (!links.length || links.some(url => !url.startsWith(SITE+"/")) || new Set(links).size !== links.length)
    throw new Error("Empty sitemap, repeated or noncanonical location");
  return links.map(url => url.slice(SITE.length));
}

function title(html) {
  const m = html.match(/<title>([^<]*)<\/title>/i);
  return m ? m[1].trim() : "";
}

function canonical(html) {
  const m = html.match(/rel="canonical" href="([^"]+)"/i);
  return m ? m[1] : "";
}

function h1s(html) {
  return [...html.matchAll(/<h1[^>]*>([\s\S]*?)<\/h1>/gi)]
    .map((m) => m[1].replace(/<[^>]+>/g, "").trim())
    .filter(Boolean);
}

function bodyChars(html) {
  const main = html.match(/<main[\s\S]*?<\/main>/i) || html.match(/<body[\s\S]*?<\/body>/i);
  const text = (main ? main[0] : html)
    .replace(/<script[\s\S]*?<\/script>/gi, " ")
    .replace(/<style[\s\S]*?<\/style>/gi, " ")
    .replace(/<[^>]+>/g, " ")
    .replace(/\s+/g, " ")
    .trim();
  return text.length;
}

function robots(html) {
  const m = html.match(/name="robots" content="([^"]*)"/i);
  return m ? m[1].toLowerCase() : "";
}

const problems = [];
const titles = new Map();
const graph = new Map();

async function checkRoute(routePath) {
  const { status, html } = await readHtml(routePath);
  if (status !== 200 || !html) {
    problems.push(`${routePath}: HTTP ${status} — مفيش HTML مسبق البناء`);
    return;
  }
  graph.set(routePath, [...html.matchAll(/<a\s[^>]*href="(\/[^"#?]*)"/gi)].map(m=>m[1]));
  if ((html.match(/rel="canonical"/gi) || []).length !== 1) problems.push(routePath+" canonical count");
  if (routePath.startsWith("/quran/") && !html.includes('id="prerendered-surah"')) problems.push(routePath+" missing verses");
  const t = title(html);
  const c = canonical(html);
  const headings = h1s(html);
  const chars = bodyChars(html);
  const expectedCanonical = `${SITE}${routePath === "/" ? "/" : routePath}`;

  if (!t) problems.push(`${routePath}: مفيش <title>`);
  if (!c) problems.push(`${routePath}: مفيش canonical`);
  else if (c.replace(/\/$/, "") !== expectedCanonical.replace(/\/$/, "")) {
    problems.push(`${routePath}: canonical بيشاور على ${c} بدل نفسه`);
  }
  if (headings.length === 0) problems.push(`${routePath}: مفيش <h1> في الـHTML`);
  if (chars < MIN_BODY_CHARS) {
    problems.push(`${routePath}: محتوى HTML ${chars} حرف بس (الحد ${MIN_BODY_CHARS}) — يعني shell فاضي`);
  }
  if (robots(html).includes("noindex")) {
    problems.push(`${routePath}: في الـsitemap بس عليه noindex`);
  }
  if (t) {
    if (titles.has(t)) problems.push(`${routePath}: نفس عنوان ${titles.get(t)} (${t})`);
    else titles.set(t, routePath);
  }
}

async function checkNoindex(routePath) {
  const { status, html } = await readHtml(routePath);
  if (status !== 200 || !html) return; // مش موجود أصلًا، مفيش حاجة تتفهرس
  if (!robots(html).includes("noindex")) {
    problems.push(`${routePath}: المفروض noindex ومفيش`);
  }
}

const routes = await routesFromSitemap();
for (const route of routes) await checkRoute(route);
const reachable = new Set(["/"]);
for (const path of reachable) for (const link of graph.get(path) || []) reachable.add(link);
for (const path of routes) if (!reachable.has(path)) problems.push(path+" unreachable from homepage");
for (const route of NOINDEX_PATHS) await checkNoindex(route);

if (problems.length) {
  console.error(`فشل فحص الفهرسة (${problems.length}):`);
  for (const p of problems) console.error(" - " + p);
  process.exit(1);
}
console.log(`فحص الفهرسة نجح: ${routes.length} مسار عام + ${NOINDEX_PATHS.length} مسار noindex — ${REMOTE || DIST}`);
