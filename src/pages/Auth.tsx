import { useState } from "react";
import { useNavigate } from "react-router-dom";
import * as v from "valibot";
import { Sparkles, Mail, Lock, User as UserIcon, Eye, EyeOff } from "lucide-react";
import { supabase } from "@/integrations/supabase/client";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { Layout } from "@/components/Layout";
import { SEO } from "@/components/SEO";
import { useToast } from "@/hooks/use-toast";
import { formatAuthError } from "@/lib/auth-messages";

const signUpSchema = v.object({
  displayName: v.pipe(
    v.string(),
    v.trim(),
    v.minLength(2, "الاسم قصير جداً (حرفان على الأقل)"),
    v.maxLength(50, "الاسم طويل جداً")
  ),
  email: v.pipe(
    v.string(),
    v.trim(),
    v.email("يرجى إدخال بريد إلكتروني صحيح"),
    v.maxLength(255)
  ),
  password: v.pipe(
    v.string(),
    v.minLength(6, "كلمة المرور يجب أن تكون 6 أحرف على الأقل"),
    v.maxLength(72)
  ),
});

const signInSchema = v.object({
  email: v.pipe(v.string(), v.trim(), v.email("يرجى إدخال بريد إلكتروني صحيح")),
  password: v.pipe(v.string(), v.minLength(1, "يرجى إدخال كلمة المرور")),
});

const GENERIC_AUTH_FAILURE =
  "مش قادرين نكمل الطلب ده دلوقتي. راجع البيانات وجرّب تاني بعد شوية.";
const Auth = () => {
  const navigate = useNavigate();
  const { toast } = useToast();
  const [activeTab, setActiveTab] = useState<"signin" | "signup">("signin");
  const [loading, setLoading] = useState(false);
  const [showSignInPass, setShowSignInPass] = useState(false);
  const [showSignUpPass, setShowSignUpPass] = useState(false);
  const [sharedEmail, setSharedEmail] = useState("");

  const notifyAuthChanged = () => {
    if (typeof window !== "undefined") {
      window.dispatchEvent(new CustomEvent("al-noor-auth-sync"));
    }
  };

  const handleSignUp = async (e: React.FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    const fd = new FormData(e.currentTarget);
    const rawName = String(fd.get("displayName") ?? "");
    const rawEmail = String(fd.get("email") ?? "").trim().toLowerCase();
    const rawPassword = String(fd.get("password") ?? "");

    const parsed = v.safeParse(signUpSchema, {
      displayName: rawName,
      email: rawEmail,
      password: rawPassword,
    });
    if (!parsed.success) {
      toast({ title: "بيانات غير مكتملة", description: parsed.issues[0].message, variant: "destructive" });
      return;
    }

    setLoading(true);
    const { data, error } = await supabase.auth.signUp({
      email: parsed.output.email,
      password: parsed.output.password,
      options: {
        emailRedirectTo: `${window.location.origin}/`,
        // `display_name` بس. الدور مش مكانه هنا: `user_metadata` المستخدم
        // نفسه يقدر يعدّله، فأي حاجة بتتحكم في الصلاحيات لازم تبقى في
        // `user_roles` (وهي اللي `useAuth` بيقرا منها).
        data: { display_name: parsed.output.displayName },
      },
    });

    if (error) {
      setLoading(false);
      // One message for every signup failure. Saying "this email is already
      // registered" tells anyone with a script which addresses have accounts,
      // and switching to the sign-in tab says the same thing without words.
      toast({ title: "تعذر إنشاء الحساب", description: formatAuthError(error.message), variant: "destructive" });
      return;
    }

    // No session means Supabase is waiting for the confirmation email.
    // Say so instead of pretending the visitor is signed in.
    if (!data?.session) {
      setLoading(false);
      setSharedEmail(parsed.output.email);
      setActiveTab("signin");
      toast({
        title: "تم إنشاء الحساب",
        description: "بعتنالك إيميل تأكيد، افتحه الأول وبعد كده سجّل الدخول.",
      });
      return;
    }

    setLoading(false);
    notifyAuthChanged();
    toast({
      title: "تم إنشاء حسابك بنجاح",
      description: `أهلاً بك يا ${parsed.output.displayName} في نور الإيمان`,
    });
    navigate("/");
  };

  const handleSignIn = async (e: React.FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    const fd = new FormData(e.currentTarget);
    const rawEmail = String(fd.get("email") ?? "").trim().toLowerCase();
    const rawPassword = String(fd.get("password") ?? "");

    const parsed = v.safeParse(signInSchema, { email: rawEmail, password: rawPassword });
    if (!parsed.success) {
      toast({ title: "بيانات غير مكتملة", description: parsed.issues[0].message, variant: "destructive" });
      return;
    }

    setLoading(true);
    const { error } = await supabase.auth.signInWithPassword({
      email: parsed.output.email,
      password: parsed.output.password,
    });
    setLoading(false);

    if (error) {
      toast({ title: "تعذر تسجيل الدخول", description: formatAuthError(error.message), variant: "destructive" });
    } else {
      notifyAuthChanged();
      toast({ title: "مرحباً بعودتك", description: "تم تسجيل دخولك بنجاح" });
      navigate("/");
    }
  };

  return (
    <Layout>
      <SEO
        title="تسجيل الدخول أو إنشاء حساب | نور الإيمان"
        description="سجّل دخولك إلى نور الإيمان لحفظ نقاطك في الاختبارات الدينية ومتابعة تقدمك."
        keywords="تسجيل دخول, إنشاء حساب, نور الإيمان"
        noindex
      />
      <div className="min-h-[calc(100vh-200px)] flex items-center justify-center py-12 px-4">
        <div className="w-full max-w-md">
          <div className="reading-banner mb-4 rounded-3xl px-4 py-5 text-center text-panel-foreground">
            <div className="inline-flex h-14 w-14 items-center justify-center rounded-2xl bg-gradient-emerald shadow-glow mb-4">
              <Sparkles className="h-7 w-7 text-primary-foreground" />
            </div>
            <h1 className="font-display text-3xl font-bold text-panel-foreground">تسجيل الدخول إلى نور الإيمان</h1>
            <p className="text-panel-foreground text-sm mt-2">سجّل دخولك لحفظ نقاطك ومتابعة تقدمك</p>
          </div>

          <div className="bg-gradient-card border border-border rounded-2xl p-6 shadow-medium">
            <Tabs value={activeTab} onValueChange={(v) => setActiveTab(v as "signin" | "signup")}>
              <TabsList className="w-full grid grid-cols-2 mb-6">
                <TabsTrigger value="signin">تسجيل الدخول</TabsTrigger>
                <TabsTrigger value="signup">حساب جديد</TabsTrigger>
              </TabsList>

              <TabsContent value="signin">
                <form onSubmit={handleSignIn} className="space-y-4">
                  <div>
                    <Label htmlFor="email-in">البريد الإلكتروني</Label>
                    <div className="relative mt-1">
                      <Mail className="absolute right-3 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground" />
                      <Input
                        id="email-in"
                        dir="ltr"
                        name="email"
                        type="email"
                        required
                        autoComplete="email"
                        defaultValue={sharedEmail}
                        onChange={(e) => setSharedEmail(e.target.value)}
                        className="pr-10"
                        placeholder="example@mail.com"
                      />
                    </div>
                  </div>
                  <div>
                    <Label htmlFor="pass-in">كلمة المرور</Label>
                    <div className="relative mt-1">
                      <Lock className="absolute right-3 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground" />
                      <Input
                        id="pass-in"
                        dir="ltr"
                        name="password"
                        type={showSignInPass ? "text" : "password"}
                        required
                        autoComplete="current-password"
                        className="pr-10 pl-10"
                      />
                      <button
                        type="button"
                        onClick={() => setShowSignInPass((v) => !v)}
                        aria-label={showSignInPass ? "إخفاء كلمة المرور" : "إظهار كلمة المرور"}
                        className="absolute left-1 top-1/2 flex h-11 w-11 -translate-y-1/2 items-center justify-center rounded-lg text-muted-foreground hover:text-foreground"
                      >
                        {showSignInPass ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
                      </button>
                    </div>
                  </div>
                  <Button type="submit" variant="emerald" size="lg" className="w-full" disabled={loading}>
                    {loading ? "جاري الدخول..." : "دخول"}
                  </Button>
                </form>
              </TabsContent>

              <TabsContent value="signup">
                <form onSubmit={handleSignUp} className="space-y-4">
                  <div>
                    <Label htmlFor="name-up">الاسم</Label>
                    <div className="relative mt-1">
                      <UserIcon className="absolute right-3 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground" />
                      <Input
                        id="name-up"
                        name="displayName"
                        required
                        autoComplete="name"
                        className="pr-10"
                        placeholder="اسمك الكريم"
                      />
                    </div>
                  </div>
                  <div>
                    <Label htmlFor="email-up">البريد الإلكتروني</Label>
                    <div className="relative mt-1">
                      <Mail className="absolute right-3 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground" />
                      <Input
                        id="email-up"
                        dir="ltr"
                        name="email"
                        type="email"
                        required
                        autoComplete="email"
                        defaultValue={sharedEmail}
                        onChange={(e) => setSharedEmail(e.target.value)}
                        className="pr-10"
                        placeholder="example@mail.com"
                      />
                    </div>
                  </div>
                  <div>
                    <Label htmlFor="pass-up">كلمة المرور</Label>
                    <div className="relative mt-1">
                      <Lock className="absolute right-3 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground" />
                      <Input
                        id="pass-up"
                        dir="ltr"
                        name="password"
                        type={showSignUpPass ? "text" : "password"}
                        required
                        minLength={6}
                        autoComplete="new-password"
                        className="pr-10 pl-10"
                      />
                      <button
                        type="button"
                        onClick={() => setShowSignUpPass((v) => !v)}
                        aria-label={showSignUpPass ? "إخفاء كلمة المرور" : "إظهار كلمة المرور"}
                        className="absolute left-1 top-1/2 flex h-11 w-11 -translate-y-1/2 items-center justify-center rounded-lg text-muted-foreground hover:text-foreground"
                      >
                        {showSignUpPass ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
                      </button>
                    </div>
                    <p className="text-xs text-muted-foreground mt-1">6 أحرف على الأقل</p>
                  </div>
                  <Button type="submit" variant="emerald" size="lg" className="w-full" disabled={loading}>
                    {loading ? "جاري إنشاء الحساب..." : "إنشاء حساب"}
                  </Button>
                </form>
              </TabsContent>
            </Tabs>
          </div>

          <p className="text-center text-xs text-muted-foreground mt-6">
            بإنشاء حسابك توافق على استخدام المنصة لخدمة دينية فقط
          </p>
        </div>
      </div>
    </Layout>
  );
};

export default Auth;
