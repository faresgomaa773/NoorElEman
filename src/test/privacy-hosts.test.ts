import { describe, expect, it } from "vitest";
import { readFileSync, readdirSync, statSync } from "node:fs";
import { join, relative } from "node:path";
import { ENV_DERIVED_HOSTS, NON_NETWORK_HOSTS, PRIVACY_HOSTS } from "../lib/privacy-hosts";

/**
 * بوابة الخصوصية: صفحة الخصوصية وقائمة المضيفين لازم يطابقوا الكود بالحرف.
 *
 * السبب: سياسة بتذكر مضيف مش موجود، أو ناقصة مضيف الكود بيستخدمه، عيب بيتكرر
 * (mp3quran وjsDelivr كانوا ناقصين والكود بيستخدمهم للتلاوة والحديث).
 *
 * البوابة بتفحص الملفات الإنتاجية بس:
 *  - الويب: ملفات ts و tsx جوه src، ما عدا src/test
 *  - التطبيق: ملفات kt و xml جوه android-native/app/src/main
 */

const ROOT = join(__dirname, "..", "..");

const SCAN_ROOTS = [
  { dir: join(ROOT, "src"), extensions: [".ts", ".tsx"], skipDirs: ["test"] },
  { dir: join(ROOT, "android-native", "app", "src", "main"), extensions: [".kt", ".xml"], skipDirs: [] },
];

const HOST_PATTERN = /https?:\/\/([a-z0-9][a-z0-9.-]*\.[a-z]{2,})/gi;

function walk(dir: string, extensions: string[], skipDirs: string[], out: string[] = []): string[] {
  for (const entry of readdirSync(dir)) {
    const full = join(dir, entry);
    const info = statSync(full);
    if (info.isDirectory()) {
      if (skipDirs.includes(entry) || entry === "node_modules" || entry === "build") continue;
      walk(full, extensions, skipDirs, out);
      continue;
    }
    if (extensions.some((ext) => entry.endsWith(ext))) out.push(full);
  }
  return out;
}

function hostsInSource(): Map<string, string[]> {
  const found = new Map<string, string[]>();
  for (const root of SCAN_ROOTS) {
    for (const file of walk(root.dir, root.extensions, root.skipDirs)) {
      const text = readFileSync(file, "utf8");
      for (const match of text.matchAll(HOST_PATTERN)) {
        const host = match[1].toLowerCase();
        const where = relative(ROOT, file);
        const list = found.get(host) ?? [];
        if (!list.includes(where)) list.push(where);
        found.set(host, list);
      }
    }
  }
  return found;
}

const SOURCE_HOSTS = hostsInSource();
const POLICY_HOSTS = new Set(PRIVACY_HOSTS.map((item) => item.host));

/** `*.supabase.co` في الكود هو المشروع نفسه اللي جاي من متغير بيئة. */
const hostIsCovered = (host: string) =>
  POLICY_HOSTS.has(host) || [...POLICY_HOSTS].some((known) => host === known || host.endsWith(`.${known}`));

describe("privacy policy matches the code", () => {
  it("mentions every external host the web and the app actually contact", () => {
    const missing = [...SOURCE_HOSTS.keys()]
      .filter((host) => !hostIsCovered(host) && !(host in NON_NETWORK_HOSTS))
      .map((host) => `${host} (${SOURCE_HOSTS.get(host)!.slice(0, 2).join(", ")})`);

    expect(missing, `مضيفين في الكود ومش في سياسة الخصوصية:\n${missing.join("\n")}`).toEqual([]);
  });

  it("does not list a host the code never uses", () => {
    const phantom = PRIVACY_HOSTS
      .filter((item) => !SOURCE_HOSTS.has(item.host) && !(item.host in ENV_DERIVED_HOSTS))
      .map((item) => item.host);
    expect(phantom, `مضيفين في السياسة ومش في الكود: ${phantom.join(", ")}`).toEqual([]);
  });

  it("keeps env-derived hosts allowed in the deployed CSP", () => {
    const vercel = readFileSync(join(ROOT, "vercel.json"), "utf8");
    const missing = Object.keys(ENV_DERIVED_HOSTS).filter((host) => !vercel.includes(host));
    expect(missing, `مضيفين من متغيرات البيئة ومش في CSP: ${missing.join(", ")}`).toEqual([]);
  });

  it("keeps the prerendered policy in sync with the host list", () => {
    // بنقرا ملف المحتوى المسبق البناء كنص مش بنستورده: استيراد .mjs من
    // scripts بيكسر تحويل vitest في بيئة jsdom.
    const content = readFileSync(join(ROOT, "scripts", "site-content.mjs"), "utf8");
    const missing = PRIVACY_HOSTS.filter((item) => !content.includes(`"${item.host}"`)).map((item) => item.host);
    expect(missing, `مضيفين في القائمة ومش في النص المسبق البناء: ${missing.join(", ")}`).toEqual([]);
  });

  it("renders the policy from the shared host list", () => {
    const page = readFileSync(join(ROOT, "src", "pages", "Privacy.tsx"), "utf8");
    expect(page).toContain("PRIVACY_HOSTS");
    expect(page).toContain("HOST_KIND_LABELS");
  });

  it("has a purpose line for every host", () => {
    const empty = PRIVACY_HOSTS.filter((item) => item.purpose.trim().length < 10).map((item) => item.host);
    expect(empty).toEqual([]);
  });
});
