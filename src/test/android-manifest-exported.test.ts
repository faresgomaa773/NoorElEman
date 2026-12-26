import { readFileSync } from "node:fs";
import path from "node:path";
import { describe, expect, it } from "vitest";

/**
 * S6: مفيش receiver بيتفتح لتطبيقات تانية من غير داعي.
 *
 * `BootReceiver` بيستقبل بثّ من النظام (BOOT_COMPLETED / TIME_SET /
 * TIMEZONE_CHANGED / MY_PACKAGE_REPLACED)، فمش محتاج يبقى `exported="true"`.
 * المفتوح معناه أي تطبيق تاني على الجهاز يقدر يبعته.
 */
const manifest = readFileSync(
  path.resolve(__dirname, "../../android-native/app/src/main/AndroidManifest.xml"),
  "utf8"
);

function receiverBlock(name: string): string {
  const start = manifest.indexOf(`android:name="${name}"`);
  if (start === -1) return "";
  const open = manifest.lastIndexOf("<receiver", start);
  const close = manifest.indexOf("</receiver>", start);
  return manifest.slice(open, close === -1 ? start + 400 : close);
}

describe("AndroidManifest — receivers", () => {
  it("BootReceiver مش مفتوح لتطبيقات تانية", () => {
    const block = receiverBlock(".notifications.BootReceiver");
    expect(block).not.toBe("");
    expect(block).toContain('android:exported="false"');
    expect(block).not.toContain('android:exported="true"');
  });

  it("BootReceiver لسه بيستقبل بثّ النظام المطلوب", () => {
    const block = receiverBlock(".notifications.BootReceiver");
    for (const action of [
      "android.intent.action.BOOT_COMPLETED",
      "android.intent.action.TIME_SET",
      "android.intent.action.TIMEZONE_CHANGED",
      "android.intent.action.MY_PACKAGE_REPLACED",
    ]) {
      expect(block, action).toContain(action);
    }
  });
});
