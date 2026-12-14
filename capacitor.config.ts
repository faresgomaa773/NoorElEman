import type { CapacitorConfig } from "@capacitor/cli";

/**
 * إعداد كاباسيتور: نفس تطبيق الويب بيتغلّف في تطبيق أندرويد،
 * من غير أي نسخة تانية من الشاشات.
 *
 * appId مش بيتغير بعد أول نشر على جوجل بلاي، فمختار على الدومين
 * المملوك للموقع (nooreleman.site).
 */
const config: CapacitorConfig = {
  appId: "site.nooreleman.app",
  appName: "نور الإيمان",
  webDir: "dist",
  // ملفات الـPWA اللي بتتولد للويب مش محتاجة تشتغل جوه التطبيق،
  // والـWebView بيخدم الملفات من https://localhost افتراضيًا.
  server: {
    androidScheme: "https",
  },
};

export default config;
