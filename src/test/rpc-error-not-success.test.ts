import { describe, it, expect } from "vitest";
import { readFileSync } from "node:fs";
import path from "node:path";

// S5: طبقة الـrpc كانت بتحوّل خطأ السيرفر لنتيجة محلية ناجحة. النتيجة إن
// المستخدم يشوف «تم» والعملية مش حصلت على السيرفر (نقاط مش متسجّلة، إجابة
// مش محفوظة). الخطأ لازم يوصل كخطأ.

const client = readFileSync(path.resolve(__dirname, "../integrations/supabase/client.ts"), "utf8");

describe("S5: خطأ الـrpc بيفضل خطأ", () => {
  it("مفيش تحويل لنتيجة محلية عند وجود error", () => {
    expect(client).not.toMatch(/if\s*\(\s*res\.error\s*\)\s*return\s+executeLocalRpc/);
  });

  it("النتيجة البعيدة بترجع زي ما هي", () => {
    expect(client).toMatch(/return await rawRemoteClient\.rpc\(fnName, args as never\);/);
  });

  it("الوضع المحلي (من غير سيرفر) لسه بيشتغل", () => {
    expect(client).toMatch(/if \(!rawRemoteClient\) return executeLocalRpc\(fnName, args\);/);
  });
});
