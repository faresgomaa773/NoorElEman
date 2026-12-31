import { describe, it, expect } from "vitest";
import { existsSync, readFileSync } from "node:fs";
import {
  PUBLIC_PATHS,
  ROUTE_SEO_META,
  SITEMAP_FILES,
  SITEMAP_PATHS,
  SITE_URL,
  createSurahSlug,
  getCanonicalUrl,
  getDuaCategorySlug,
  getHadithCategorySlug,
  isIndexablePath,
  normalizePath,
  parseSurahNumberFromSlug,
} from "../lib/site";
import { allowsBackgroundPrefetch } from "../lib/prefetch-policy";
import { SURAH_META } from "../../scripts/surahs.mjs";

const EXPECTED_SITEMAP_URLS = SITEMAP_PATHS.map((path) => getCanonicalUrl(path)).sort();

describe("Public discovery & Google Search Console indexing policy", () => {
  it("lists all indexable public routes and deep categories in sitemap.xml on the canonical origin", () => {
    const xml = readFileSync("public/sitemap.xml", "utf8");
    const urls = [...xml.matchAll(/<loc>(.*?)<\/loc>/g)].map((m) => m[1]);
    expect(urls.sort()).toEqual(EXPECTED_SITEMAP_URLS);
    expect(SITE_URL).toBe("https://nooreleman.site");
  });

  it("maintains synchronized modular sitemaps and sitemap-index.xml with zero duplicate URLs across child sitemaps", () => {
    const indexXml = readFileSync("public/sitemap-index.xml", "utf8");
    const indexLocs = [...indexXml.matchAll(/<loc>(.*?)<\/loc>/g)].map((m) => m[1]);
    expect(indexLocs).toEqual([
      `${SITE_URL}/sitemap-pages.xml`,
      `${SITE_URL}/sitemap-hadith.xml`,
      `${SITE_URL}/sitemap-duas.xml`,
      `${SITE_URL}/sitemap-quran.xml`,
    ]);

    const childFiles = ["sitemap-pages.xml", "sitemap-hadith.xml", "sitemap-duas.xml", "sitemap-quran.xml"];
    const childUrls: string[] = [];

    for (const file of childFiles) {
      const content = readFileSync(`public/${file}`, "utf8");
      const locs = [...content.matchAll(/<loc>(.*?)<\/loc>/g)].map((m) => m[1]);
      childUrls.push(...locs);
      expect(content).toContain('<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">');
      expect(content).not.toContain("xmlns:xhtml");
    }

    // Zero duplicate URLs across the 4 child sitemaps, and their union matches sitemap.xml
    expect(new Set(childUrls).size).toBe(childUrls.length);
    expect(childUrls.sort()).toEqual(EXPECTED_SITEMAP_URLS);

    for (const file of SITEMAP_FILES) {
      const content = readFileSync(`public/${file}`, "utf8");
      expect(content).toContain(SITE_URL);
      expect(content.toLowerCase()).not.toContain("lovable");
      expect(content).not.toContain("/auth");
      expect(content).not.toContain("/admin");
      expect(content).not.toContain("/profile");
      expect(content).not.toContain("/favorites");
    }
  });

  it("does not index removed or private pages", () => {
    for (const path of ["/search?q=test", "/prayer-times", "/auth", "/admin", "/profile", "/favorites", "/missing"]) {
      expect(isIndexablePath(path)).toBe(false);
    }
    expect(isIndexablePath("/quran")).toBe(true);
    for (const path of SITEMAP_PATHS) expect(isIndexablePath(path), path).toBe(true);
    expect(isIndexablePath("/hadith")).toBe(true);
  });

  it("supports descriptive URLs for Quran surahs, Dua categories, Hadith collections, and route aliases", () => {
    expect(createSurahSlug(18, "Al-Kahf")).toBe("18-al-kahf");
    expect(parseSurahNumberFromSlug("18-al-kahf")).toBe(18);
    expect(parseSurahNumberFromSlug("999-invalid")).toBeNull();

    expect(isIndexablePath("/quran/18-al-kahf")).toBe(true);
    expect(isIndexablePath("/quran/114-an-naas")).toBe(true);
    expect(isIndexablePath("/quran/114-an-nas")).toBe(false);
    expect(isIndexablePath("/quran/999-unknown")).toBe(false);
    expect(isIndexablePath("/quran/1-wrong-slug")).toBe(false);
    expect(SITEMAP_PATHS.filter(p => p.startsWith("/quran/"))).toEqual(SURAH_META.map(s => "/quran/" + s.slug));

    expect(getDuaCategorySlug("أدعية الفرج والرزق")).toBe("relief-and-rizq");
    expect(getDuaCategorySlug("أدعية اليوم والعبادات")).toBe("daily-worship-duas");
    expect(isIndexablePath("/duas/relief-and-rizq")).toBe(true);
    expect(isIndexablePath("/duas/daily-worship-duas")).toBe(true);
    expect(isIndexablePath("/duas/unknown-category")).toBe(false);

    expect(getHadithCategorySlug("bukhari")).toBe("sahih-al-bukhari");
    expect(isIndexablePath("/hadith/sahih-al-bukhari")).toBe(true);
    expect(isIndexablePath("/hadith/al-arbaun-an-nawawiyyah")).toBe(true);
    expect(isIndexablePath("/hadith/unknown-book")).toBe(false);

    expect(normalizePath("/azkar-al-sabah")).toBe("/morning");
    expect(normalizePath("/azkar-al-masaa")).toBe("/evening");
    expect(normalizePath("/ahadith")).toBe("/hadith");
    expect(getCanonicalUrl("/azkar-al-sabah")).toBe("https://nooreleman.site/morning");
    expect(getCanonicalUrl("/quran/18-al-kahf/")).toBe("https://nooreleman.site/quran/18-al-kahf");
  });

  it("normalizes trailing slashes and query parameters so public routes are never marked noindex", () => {
    expect(normalizePath("/morning/")).toBe("/morning");
    expect(normalizePath("/morning/?utm_source=gsc")).toBe("/morning");
    expect(normalizePath("/")).toBe("/");
    expect(isIndexablePath("/morning/")).toBe(true);
    expect(isIndexablePath("/duas/")).toBe(true);
    expect(isIndexablePath("/hadith/")).toBe(true);
    expect(getCanonicalUrl("/morning/")).toBe("https://nooreleman.site/morning");
    expect(getCanonicalUrl("/")).toBe("https://nooreleman.site/");
  });

  it("provides dedicated SEO metadata for every indexable public route", () => {
    for (const path of PUBLIC_PATHS) {
      const meta = ROUTE_SEO_META[path];
      expect(meta).toBeDefined();
      expect(meta.title.length).toBeGreaterThan(15);
      expect(meta.description.length).toBeGreaterThan(50);
    }
  });

  it("keeps robots.txt, index.html, llms.txt, package.json, and vercel.json aligned with nooreleman.site and Google Search Console", () => {
    const robots = readFileSync("public/robots.txt", "utf8");
    const indexHtml = readFileSync("index.html", "utf8");
    const llmsTxt = readFileSync("public/llms.txt", "utf8");
    const pkgJson = readFileSync("package.json", "utf8");
    const vercelJson = readFileSync("vercel.json", "utf8");

    expect(robots).toContain(`Sitemap: ${SITE_URL}/sitemap.xml`);
    expect(robots).toContain(`Sitemap: ${SITE_URL}/sitemap.xml`);
    expect(robots.match(/^Sitemap: /gm)?.length ?? 0).toBe(1);
    expect(robots).not.toContain("Disallow: /admin");
    expect(robots).not.toContain("Disallow: /auth");
    expect(robots).not.toContain("Disallow: /profile");
    expect(robots).not.toContain("Disallow: /favorites");
    expect(robots).not.toContain("Host:");

    expect(indexHtml).toContain(`href="${SITE_URL}/"`);
    expect(indexHtml).toContain("نور الإيمان");
    expect(indexHtml).toContain("نور الايمان");
    expect(indexHtml).toContain('<div id="root">');
    expect(indexHtml).toContain('<p id="seo-route-description">');
    const { ignoreCommand } = JSON.parse(vercelJson);
    // https://openapi.vercel.sh/vercel.json caps ignoreCommand at 256 characters.
    expect(ignoreCommand.length).toBeLessThanOrEqual(256);
    expect(ignoreCommand).toContain("android-native/app/src/main/assets");
    expect(ignoreCommand).toContain("android-native/app/src/main/res/font");
    expect(vercelJson).not.toContain('"/index.html"');
    expect(JSON.parse(vercelJson).redirects).toContainEqual({
      source: "/quran/114-an-nas", destination:"/quran/114-an-naas", permanent:true
    });

    // Never send X-Robots-Tag: noindex on XML sitemaps
    expect(vercelJson).not.toContain('"X-Robots-Tag"');

    for (const content of [robots, indexHtml, llmsTxt, pkgJson]) {
      expect(content.toLowerCase()).not.toContain("lovable");
    }
  });
});

describe("Speculative loading", () => {
  it("respects data saving", () => {
    expect(allowsBackgroundPrefetch({ saveData: true, effectiveType: "4g" })).toBe(false);
  });
  it("avoids slow connections while allowing normal connections", () => {
    for (const effectiveType of ["slow-2g", "2g", "3g"]) expect(allowsBackgroundPrefetch({ effectiveType })).toBe(false);
    expect(allowsBackgroundPrefetch({ effectiveType: "4g" })).toBe(true);
    expect(allowsBackgroundPrefetch()).toBe(true);
  });
});

describe("Security hardening & RBAC policy", () => {
  it("never creates a local account or session when signup cannot reach Supabase", async () => {
    localStorage.clear();
    const { supabase } = await import("../integrations/supabase/client");

    const res = await supabase.auth.signUp({
      email: "securitytest@example.com",
      password: "MySuperSecretPass#2026",
      options: { data: { display_name: "فحص أمني" } },
    });

    expect(res.error).not.toBeNull();
    expect(res.data.session).toBeNull();

    // No account, no session, and no credentials may be written to the device.
    expect(localStorage.getItem("al_noor_local_db_accounts")).toBeNull();
    expect(localStorage.getItem("al_noor_local_db_session")).toBeNull();
    const stored = Object.keys(localStorage)
      .map((key) => localStorage.getItem(key) ?? "")
      .join("|");
    expect(stored).not.toContain("securitytest@example.com");
    expect(stored).not.toContain("MySuperSecretPass");

    // A visitor without a session cannot reach admin data or edit content.
    const adminRpcRes = await supabase.rpc("admin_get_questions");
    expect(adminRpcRes.error).not.toBeNull();
    expect(adminRpcRes.data).toBeNull();

    const insertRes = await supabase.from("azkar").insert({
      text: "محاولة غير مصرحة",
      category: "morning",
      repeat_count: 1,
    });
    expect(insertRes.error).not.toBeNull();
  });

  it("enforces HTTP security headers in vercel.json, the only deployment config", () => {
    const vercelJson = readFileSync("vercel.json", "utf8");

    expect(vercelJson).toContain('"X-Content-Type-Options"');
    expect(vercelJson).toContain('"Referrer-Policy"');
    expect(vercelJson).toContain('"Strict-Transport-Security"');
    // The site deploys on Vercel only; Netlify config files must stay out.
    expect(existsSync("netlify.toml")).toBe(false);
    expect(existsSync("public/_headers")).toBe(false);
    expect(existsSync("public/_redirects")).toBe(false);
  });

  it("serves a real 404 page instead of the app shell for unknown paths", () => {
    const notFound = readFileSync("public/404.html", "utf8");
    const vercelJson = JSON.parse(readFileSync("vercel.json", "utf8")) as {
      rewrites?: { source: string; destination: string }[];
    };

    expect(notFound).toContain("الصفحة دي مش موجودة");
    expect(notFound).toContain('href="/morning"');
    expect(notFound).toContain('name="robots" content="noindex');

    const sources = (vercelJson.rewrites ?? []).map((rewrite) => rewrite.source);
    // No catch-all rewrite: unmatched paths must fall through to 404.html.
    expect(sources).not.toContain("/(.*)");
    expect(sources.some((source) => source.includes(":categorySlug"))).toBe(false);
  });
});

describe("Quiz points migration", () => {
  it("moves points to one server-side function and keeps it authenticated-only", () => {
    const sql = readFileSync("supabase/migrations/20261212090000_quiz_points.sql", "utf8");

    // The guard must no longer block the server from crediting points.
    expect(sql).toContain("current_user IN ('authenticated', 'anon')");
    // Points are credited once per question, from the function only.
    expect(sql).toContain("DROP TRIGGER IF EXISTS on_quiz_attempt_insert");
    expect(sql).toContain("CREATE OR REPLACE FUNCTION public.submit_quiz_answer");
    expect(sql).toContain("SECURITY DEFINER");
    expect(sql).toContain("IF v_user IS NULL THEN");
    expect(sql).toContain("REVOKE ALL ON FUNCTION public.submit_quiz_answer(uuid, text) FROM PUBLIC, anon;");
    expect(sql).toContain("GRANT EXECUTE ON FUNCTION public.submit_quiz_answer(uuid, text) TO authenticated;");

    // The client and the generated types must agree on the call signature.
    const client = readFileSync("src/integrations/supabase/types.ts", "utf8");
    expect(client).toContain("submit_quiz_answer");
    expect(client).toContain("_question_id: string");
    expect(client).toContain("_selected_answer: string");
  });
});

describe("Legacy local accounts", () => {
  it("removes device-only accounts once and leaves favourites alone", async () => {
    localStorage.clear();
    localStorage.setItem("al_noor_local_db_accounts", JSON.stringify([{ email: "a@b.c" }]));
    localStorage.setItem("al_noor_local_db_session", "local-token-1");
    localStorage.setItem("al_noor_regular_signup_users_v1", "[]");
    // المفتاح الحقيقي اللي بيانات المستخدم بتتخزن فيه. لو التنظيف لمسه،
    // الاختبار ده بيفشل — قبل كده كان بيحمي اسم قديم ماحدش بيكتبه.
    localStorage.setItem(
      "al_noor_favorites_v1",
      JSON.stringify([{ id: "azkar:azkar-m-1", type: "azkar", sourceId: "azkar-m-1" }])
    );

    const { clearLegacyLocalAccounts } = await import("../lib/legacy-local-accounts");
    clearLegacyLocalAccounts();

    expect(localStorage.getItem("al_noor_local_db_accounts")).toBeNull();
    expect(localStorage.getItem("al_noor_local_db_session")).toBeNull();
    expect(localStorage.getItem("al_noor_regular_signup_users_v1")).toBeNull();
    expect(localStorage.getItem("al_noor_favorites_v1")).not.toBeNull();
    expect(localStorage.getItem("al_noor_legacy_local_auth_cleared_v1")).not.toBeNull();
  });

  it("never lists the real favourites key among the keys it deletes", () => {
    const source = readFileSync("src/lib/legacy-local-accounts.ts", "utf8");
    expect(source).not.toContain("al_noor_favorites_v1");
    expect(source).not.toContain("al_noor_bookmarks_v2");
  });
});

describe("Broken leaderboard", () => {
  it("drops the view nothing reads instead of exposing every display name", () => {
    const sql = readFileSync("supabase/migrations/20261212091000_drop_broken_leaderboard.sql", "utf8");
    expect(sql).toContain("DROP VIEW IF EXISTS public.leaderboard");
    expect(sql).not.toContain("GRANT EXECUTE");

    const types = readFileSync("src/integrations/supabase/types.ts", "utf8");
    expect(types).not.toContain("leaderboard: {");
  });
});

describe("Content source", () => {
  it("seeds the database from the same file the bundle reads", async () => {
    const script = readFileSync("scripts/export-content-sql.mjs", "utf8");
    expect(script).toContain("src/data/islamicData.ts");
    expect(script).toContain("where not exists");

    const pkg = JSON.parse(readFileSync("package.json", "utf8")) as { scripts: Record<string, string> };
    expect(pkg.scripts["content:sql"]).toContain("export-content-sql.mjs");

    // The local fallback reads the bundle, never a stale localStorage copy.
    const client = readFileSync("src/integrations/supabase/client.ts", "utf8");
    expect(client).not.toContain('readStore("azkar"');
    expect(client).not.toContain('readStore("duas"');
    expect(client).not.toContain('readStore("questions"');
  });
});

describe("Offline worker", () => {
  it("caches pages as a fallback, keeps install small, and never touches API hosts", () => {
    const config = readFileSync("vite.config.ts", "utf8");
    expect(config).toContain("VitePWA");
    expect(config).toContain('registerType: "autoUpdate"');
    // Only styles, fonts and icons are precached; JS and pages come on first use.
    expect(config).toContain('globPatterns: ["**/*.{css,woff2,png,svg,ico}"]');
    expect(config).not.toContain("globPatterns: [\"**/*.{js,css,woff2,png,svg,ico}\"]");
    // A navigation fallback bound to a page that is not precached answers every
    // navigation with that page, which takes the whole site offline. The plugin
    // defaults to index.html, so it must be disabled explicitly.
    expect(config).toContain("navigateFallback: null");
    expect(config).toContain("NetworkFirst");

    const offline = readFileSync("public/offline.html", "utf8");
    expect(offline).toContain("مفيش اتصال بالإنترنت");

    const registration = readFileSync("src/lib/service-worker.ts", "utf8");
    expect(registration).toContain("import.meta.env.PROD");
    expect(registration).toContain("virtual:pwa-register");

    // The hand-written worker is gone.
    expect(existsSync("public/sw.js")).toBe(false);
  });
});

describe("Quiz points migration", () => {
  it("moves points to one server-side function and keeps it authenticated-only", () => {
    const sql = readFileSync("supabase/migrations/20261212090000_quiz_points.sql", "utf8");

    // The guard must no longer block the server from crediting points.
    expect(sql).toContain("current_user IN ('authenticated', 'anon')");
    // Points are credited once per question, from the function only.
    expect(sql).toContain("DROP TRIGGER IF EXISTS on_quiz_attempt_insert");
    expect(sql).toContain("CREATE OR REPLACE FUNCTION public.submit_quiz_answer");
    expect(sql).toContain("SECURITY DEFINER");
    expect(sql).toContain("IF v_user IS NULL THEN");
    expect(sql).toContain("REVOKE ALL ON FUNCTION public.submit_quiz_answer(uuid, text) FROM PUBLIC, anon;");
    expect(sql).toContain("GRANT EXECUTE ON FUNCTION public.submit_quiz_answer(uuid, text) TO authenticated;");

    // The client and the generated types must agree on the call signature.
    const client = readFileSync("src/integrations/supabase/types.ts", "utf8");
    expect(client).toContain("submit_quiz_answer");
    expect(client).toContain("_question_id: string");
    expect(client).toContain("_selected_answer: string");
  });
});

describe("Legacy local accounts", () => {
  it("removes device-only accounts once and leaves favourites alone", async () => {
    localStorage.clear();
    localStorage.setItem("al_noor_local_db_accounts", JSON.stringify([{ email: "a@b.c" }]));
    localStorage.setItem("al_noor_local_db_session", "local-token-1");
    localStorage.setItem("al_noor_regular_signup_users_v1", "[]");
    localStorage.setItem("al_noor_favorites", JSON.stringify([{ id: "1" }]));

    const { clearLegacyLocalAccounts } = await import("../lib/legacy-local-accounts");
    clearLegacyLocalAccounts();

    expect(localStorage.getItem("al_noor_local_db_accounts")).toBeNull();
    expect(localStorage.getItem("al_noor_local_db_session")).toBeNull();
    expect(localStorage.getItem("al_noor_regular_signup_users_v1")).toBeNull();
    expect(localStorage.getItem("al_noor_favorites")).not.toBeNull();
    expect(localStorage.getItem("al_noor_legacy_local_auth_cleared_v1")).not.toBeNull();
  });
});

describe("Broken leaderboard", () => {
  it("drops the view nothing reads instead of exposing every display name", () => {
    const sql = readFileSync("supabase/migrations/20261212091000_drop_broken_leaderboard.sql", "utf8");
    expect(sql).toContain("DROP VIEW IF EXISTS public.leaderboard");
    expect(sql).not.toContain("GRANT EXECUTE");

    const types = readFileSync("src/integrations/supabase/types.ts", "utf8");
    expect(types).not.toContain("leaderboard: {");
  });
});

describe("Content source", () => {
  it("seeds the database from the same file the bundle reads", async () => {
    const script = readFileSync("scripts/export-content-sql.mjs", "utf8");
    expect(script).toContain("src/data/islamicData.ts");
    expect(script).toContain("where not exists");

    const pkg = JSON.parse(readFileSync("package.json", "utf8")) as { scripts: Record<string, string> };
    expect(pkg.scripts["content:sql"]).toContain("export-content-sql.mjs");

    // The local fallback reads the bundle, never a stale localStorage copy.
    const client = readFileSync("src/integrations/supabase/client.ts", "utf8");
    expect(client).not.toContain('readStore("azkar"');
    expect(client).not.toContain('readStore("duas"');
    expect(client).not.toContain('readStore("questions"');
  });
});


describe("Prerendered surah text", () => {
  it("writes the verses into the page instead of an empty shell", () => {
    const script = readFileSync("scripts/prerender-routes.mjs", "utf8");
    expect(script).toContain("loadQuranText");
    expect(script).toContain('id="prerendered-surah"');
    expect(script).toContain("escapeHtml");

    const data = readFileSync("scripts/mushaf-data.mjs", "utf8");
    expect(data).toContain("assets/quran.db");
    expect(data).not.toContain("fetch(");
  });
});

describe("Quiz attempts hardening", () => {
  it("lets only the server function write attempts, and indexes the lookup", () => {
    const sql = readFileSync("supabase/migrations/20261212092000_quiz_attempts_hardening.sql", "utf8");
    expect(sql).toContain('DROP POLICY IF EXISTS "Users can insert their own attempts"');
    expect(sql).toContain("idx_quiz_attempts_user_question");
    expect(sql).toContain("SECURITY DEFINER");
  });
});

describe("Content Security Policy", () => {
  it("blocks foreign scripts and framing while keeping the site's own media working", () => {
    const vercelJson = JSON.parse(readFileSync("vercel.json", "utf8")) as {
      headers: { source: string; headers: { key: string; value: string }[] }[];
    };
    const global = vercelJson.headers.find((block) => block.source === "/(.*)");
    const csp = global?.headers.find((header) => header.key === "Content-Security-Policy")?.value ?? "";

    // S2: السكربت المضمّن ممنوع — كل <script> في المخرجات إما external أو
    // بلوك بيانات (ld+json)، وبوابة scripts/check-inline-scripts.mjs بتمنع رجوعه.
    expect(csp).toContain("script-src 'self'");
    expect(csp).not.toContain("script-src 'self' 'unsafe-inline'");
    // الستايلات المضمّنة لسه مسموحة: Vite وReact بيحقنوا <style> في وقت التشغيل.
    expect(csp).toContain("style-src 'self' 'unsafe-inline'");
    expect(csp).toContain("frame-ancestors 'none'");
    expect(csp).toContain("object-src 'none'");
    expect(csp).toContain("base-uri 'self'");
    // Audio comes from several reciter hosts, so media lists them by name
    // instead of allowing every https origin (see csp-allowlist.test.ts).
    expect(csp).toContain("media-src 'self' blob: https://cdn.islamic.network");
    expect(global?.headers.some((header) => header.key === "X-Frame-Options" && header.value === "DENY")).toBe(true);
  });
});
