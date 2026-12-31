import { ReadingGuide } from "@/components/ReadingGuide";
import { SEO } from "@/components/SEO";
import { PageBreadcrumb } from "@/components/PageBreadcrumb";
import {
  deduplicateQuestions,
  loadSeenQuestionIds,
  saveSeenQuestionIds,
  selectNonRepeatingQuestions,
} from "@/lib/quranAndQuizUtils";
import { useCallback, useEffect, useRef, useState } from "react";
import { Link } from "react-router-dom";
import { motion, AnimatePresence } from "framer-motion";
import { Trophy, Check, X, Sparkles, LogIn, BookOpen, Award, Target } from "lucide-react";
import { supabase } from "@/integrations/supabase/client";
import { DEFAULT_QUESTIONS, type PublicQuestion } from "@/data/quizQuestions";
import { fetchPublicQuestions } from "@/lib/quizQuestions";
import { useAuth } from "@/hooks/useAuth";
import { Layout } from "@/components/Layout";
import { Button } from "@/components/ui/button";
import { Badge } from "@/components/ui/badge";
import { useToast } from "@/hooks/use-toast";

/**
 * What the browser is allowed to know about a question. `correct_answer` and
 * `explanation` are not here: they live on the server (src/data/quizAnswers.ts
 * and public.questions) and arrive only in the response to an answer.
 */
type Question = PublicQuestion;

const QUIZ_ROUND_SIZE = 10;
/** أكتر عدد أسئلة بنحمّله في الجولة الواحدة — يكفي لعدة جولات من غير تكرار. */
const QUIZ_POOL_LIMIT = 200;

const Quiz = () => {
  const { user, loading: authLoading } = useAuth();
  const { toast } = useToast();
  const questionPoolRef = useRef<Question[]>(deduplicateQuestions(DEFAULT_QUESTIONS));
  const [questions, setQuestions] = useState<Question[]>(() => {
    const initialSeen = loadSeenQuestionIds();
    const { selected, updatedSeenIds } = selectNonRepeatingQuestions({
      pool: DEFAULT_QUESTIONS,
      count: QUIZ_ROUND_SIZE,
      seenIds: initialSeen,
    });
    saveSeenQuestionIds(updatedSeenIds);
    return selected;
  });
  const [idx, setIdx] = useState(0);
  const [selected, setSelected] = useState<string | null>(null);
  const [revealed, setRevealed] = useState(false);
  /** true when the current answer was played without an account (practice). */
  const [practiceRound, setPracticeRound] = useState(false);
  const [practice, setPractice] = useState(false);
  const [correctAnswer, setCorrectAnswer] = useState<string | null>(null);
  const [revealedExplanation, setRevealedExplanation] = useState<string | null>(null);
  const [lastEarned, setLastEarned] = useState(0);
  const [score, setScore] = useState(0);
  const [streak, setStreak] = useState(0);
  const [bestStreak, setBestStreak] = useState(0);
  const [correctCount, setCorrectCount] = useState(0);
  const [done, setDone] = useState(false);
  const [loading, setLoading] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const isMountedRef = useRef(true);

  useEffect(() => {
    isMountedRef.current = true;
    return () => {
      isMountedRef.current = false;
    };
  }, []);

  const pickFreshRound = useCallback((pool: Question[]) => {
    if (!isMountedRef.current) return;
    const seenIds = loadSeenQuestionIds();
    const { selected: nextRound, updatedSeenIds } = selectNonRepeatingQuestions({
      pool,
      count: QUIZ_ROUND_SIZE,
      seenIds,
    });
    saveSeenQuestionIds(updatedSeenIds);
    setQuestions(nextRound);
  }, []);

  const loadQuestions = useCallback(
    async (forceNewRound = false) => {
      try {
        // سقف صريح: الجدول بيكبر، ومش محتاجين ننزّل كل الأسئلة عشان نلعب
        // جولة من ١٠. الدالة على السيرفر بتقصّ على ٥٠٠ برضه. ولو القاعدة لسه
        // على النسخة القديمة (من غير الوسيط) النداء بيرجع للنسخة القديمة
        // تلقائيًا — الكويز بيشتغل قبل ووضع الـmigration.
        const { data, error } = await fetchPublicQuestions<Question>(QUIZ_POOL_LIMIT);
        if (!isMountedRef.current) return;
        if (!error && Array.isArray(data) && data.length > 0) {
          const mergedPool = deduplicateQuestions([
            ...(data as Question[]),
            ...DEFAULT_QUESTIONS,
          ]);
          questionPoolRef.current = mergedPool;
          if (forceNewRound) {
            pickFreshRound(mergedPool);
          }
        } else {
          const fallbackPool = deduplicateQuestions(DEFAULT_QUESTIONS);
          questionPoolRef.current = fallbackPool;
          if (forceNewRound) {
            pickFreshRound(fallbackPool);
          }
        }
      } catch {
        if (!isMountedRef.current) return;
        const fallbackPool = deduplicateQuestions(DEFAULT_QUESTIONS);
        questionPoolRef.current = fallbackPool;
        if (forceNewRound) {
          pickFreshRound(fallbackPool);
        }
      } finally {
        if (isMountedRef.current && typeof window !== "undefined") {
          setLoading(false);
        }
      }
    },
    [pickFreshRound]
  );

  useEffect(() => {
    void loadQuestions(false);
  }, [loadQuestions]);

  const current = questions[idx];

  const handleSelect = async (opt: string) => {
    if (revealed || submitting || !current) return;
    setSelected(opt);
    setSubmitting(true);

    // The answer key lives on the server (src/data/quizAnswers.ts never reaches
    // the bundle), so a signed-in player is scored by submit_quiz_answer and
    // nothing is decided here.
    if (!user || practiceRound) {
      setPracticeRound(true);
      // Practice: playable, but nothing here can say what is right, and there
      // is no account to keep points on. Say that instead of pretending.
      setPractice(true);
      setRevealed(true);
      setSubmitting(false);
      return;
    }

    const { data, error } = await supabase.rpc("submit_quiz_answer", {
      _question_id: current.id,
      _selected_answer: opt,
    });
    const result = !error && Array.isArray(data) ? data[0] : null;

    if (!result) {
      toast({
        title: "تعذر تصحيح الإجابة",
        description:
          error?.message ??
          "محتاج اتصال بالنت عشان نصحح ونحسب النقاط. حاول تاني بعد شوية.",
        variant: "destructive",
      });
      setSelected(null);
      setSubmitting(false);
      return;
    }

    setPractice(false);
    setCorrectAnswer(result.correct_answer);
    setRevealedExplanation(result.explanation ?? null);
    setLastEarned(result.points_earned ?? 0);
    if (result.is_correct) {
      setScore((s) => s + (result.points_earned ?? 0));
      setCorrectCount((c) => c + 1);
      setStreak((st) => {
        const nextStreak = st + 1;
        setBestStreak((b) => Math.max(b, nextStreak));
        if (nextStreak === 3) toast({ title: "🔥 سلسلة رائعة!", description: "ثلاث إجابات صحيحة متتالية" });
        if (nextStreak === 5) toast({ title: "⚡ مذهل!", description: "خمس إجابات صحيحة متتالية" });
        return nextStreak;
      });
    } else {
      setStreak(0);
    }
    setRevealed(true);
    setSubmitting(false);
  };

  const next = () => {
    if (idx + 1 >= questions.length) {
      setDone(true);
      toast({
        title: "أتممت الاختبار!",
        description: user && !practiceRound ? `حصلت على ${score} نقطة` : "الجولة دي كانت تدريب من غير نقاط",
      });
    } else {
      setIdx((i) => i + 1);
      setSelected(null);
      setPractice(false);
      setRevealed(false);
      setCorrectAnswer(null);
      setRevealedExplanation(null);
      setLastEarned(0);
    }
  };

  const restart = () => {
    setPracticeRound(false);
    setIdx(0);
    setSelected(null);
    setPractice(false);
    setRevealed(false);
    setCorrectAnswer(null);
    setRevealedExplanation(null);
    setLastEarned(0);
    setScore(0);
    setStreak(0);
    setBestStreak(0);
    setCorrectCount(0);
    setDone(false);
    pickFreshRound(questionPoolRef.current);
  };


  const options = current
    ? [
        { key: "a", label: current.option_a },
        { key: "b", label: current.option_b },
        { key: "c", label: current.option_c },
        { key: "d", label: current.option_d },
      ]
    : [];

  const totalPossible = questions.reduce((s, q) => s + q.points, 0);
  const accuracy = totalPossible > 0 ? Math.round((score / totalPossible) * 100) : 0;
  const isCorrectSelection = revealed && selected !== null && selected === correctAnswer;

  return (
    <Layout>
      <SEO />
      <section className="reading-banner relative overflow-hidden text-panel-foreground">
        <div className="absolute inset-0 pattern-arabesque opacity-20" />
        <div className="container relative text-center">
          <PageBreadcrumb items={[{ label: "الاختبار الديني" }]} className="mb-5 text-panel-foreground/80" />
          <Trophy className="h-12 w-12 mx-auto mb-4 text-accent" />
          <h1 className="mb-3 font-display text-3xl font-bold sm:text-4xl md:text-5xl">الاختبار الديني</h1>
          <p className="text-panel-foreground/85">اختبر معلوماتك واجمع النقاط لتتصدر القائمة</p>
        </div>
      </section>

      <section className="container py-4 max-w-2xl">
        {!user && (
          <div className="mb-6 bg-accent-soft border border-accent/30 rounded-xl p-4 flex items-center justify-between gap-3 flex-wrap">
            <p className="text-sm text-foreground">
              <Sparkles className="ml-1 inline h-4 w-4 text-gold-ink" />
              سجّل دخولك عشان إجاباتك تتصحح وتتحسب لك نقاط
            </p>
            <Button asChild size="sm" variant="gold">
              <Link to="/auth">
                <LogIn className="h-4 w-4" /> دخول
              </Link>
            </Button>
          </div>
        )}

        {loading ? (
          <div className="text-center text-muted-foreground py-12">جاري تحضير الأسئلة...</div>
        ) : questions.length === 0 ? (
          <div className="text-center text-muted-foreground py-12">لا توجد أسئلة متاحة.</div>
        ) : done ? (
          <motion.div
            initial={{ opacity: 0, scale: 0.9 }}
            animate={{ opacity: 1, scale: 1 }}
            className="text-center bg-gradient-card border border-border rounded-2xl p-10 shadow-medium"
          >
            <div className="inline-flex h-20 w-20 items-center justify-center rounded-full bg-gradient-gold shadow-gold mb-4">
              <Trophy className="h-10 w-10 text-accent-foreground" />
            </div>
            <h2 className="font-display text-3xl font-bold mb-2">أحسنت!</h2>
            {!practiceRound ? (
              <>
                <p className="text-muted-foreground mb-6">حصلت على</p>
                <p className="font-display text-6xl font-bold text-primary mb-2">{score}</p>
                <p className="text-sm text-muted-foreground mb-4">نقطة من أصل {totalPossible}</p>
              </>
            ) : (
              <>
                <p className="text-muted-foreground mb-6">الجولة دي كانت تدريب من غير نقاط</p>
                <p className="text-sm text-muted-foreground mb-4">
                  سجّل دخول عشان إجاباتك تتصحح على السيرفر وتتحسب لك نقاط.
                </p>
              </>
            )}
            {practiceRound ? (
              <p role="status" className="my-6 font-bold text-primary">أكملت {questions.length} أسئلة تدريبية</p>
            ) : (
            <div className="grid grid-cols-3 gap-3 max-w-md mx-auto mb-8">
              <div className="bg-accent-soft border border-accent/30 rounded-xl p-3">
                <Target className="mx-auto mb-1 h-4 w-4 text-gold-ink" />
                <p className="text-xs text-muted-foreground">الدقة</p>
                <p className="font-display font-bold text-foreground">{accuracy}%</p>
              </div>
              <div className="bg-success/10 border border-success/30 rounded-xl p-3">
                <Check className="h-4 w-4 text-success mx-auto mb-1" />
                <p className="text-xs text-muted-foreground">صحيحة</p>
                <p className="font-display font-bold text-foreground">{correctCount} / {questions.length}</p>
              </div>
              <div className="bg-primary/10 border border-primary/30 rounded-xl p-3">
                <Sparkles className="h-4 w-4 text-primary mx-auto mb-1" />
                <p className="text-xs text-muted-foreground">أطول سلسلة</p>
                <p className="font-display font-bold text-foreground">🔥 {bestStreak}</p>
              </div>
            </div>)}
            <div className="flex gap-3 justify-center flex-wrap">
              <Button variant="emerald" size="lg" onClick={restart}>
                اختبار جديد
              </Button>
              <Button asChild variant="outline" size="lg">
                <Link to="/profile">حسابي ونقاطي</Link>
              </Button>
            </div>
          </motion.div>
        ) : current ? (
          <div>
            <div className="flex items-center justify-between mb-6 flex-wrap gap-3">
              <div className="flex items-center gap-2">
                <Badge variant="secondary">{current.category}</Badge>
                {user && !practiceRound && <Badge variant="outline" className="gap-1 text-accent-ink">
                  <Award className="h-3 w-3" /> {current.points} نقطة
                </Badge>}
              </div>
              <div className="flex items-center gap-3 text-sm text-muted-foreground">
                {streak >= 2 && (
                  <motion.span
                    key={streak}
                    initial={{ scale: 0.5, opacity: 0 }}
                    animate={{ scale: 1, opacity: 1 }}
                    className="inline-flex items-center gap-1 rounded-full border border-gold-500/35 bg-gold-50 px-2.5 py-0.5 text-gold-ink font-bold"
                  >
                    🔥 {streak}
                  </motion.span>
                )}
                <span>
                  سؤال {idx + 1} / {questions.length} •{" "}
                  <span className="text-gold-ink font-bold">{user && !practiceRound ? score + " نقطة" : "تدريب"}</span>
                </span>
              </div>
            </div>
            <div className="h-2 rounded-full bg-muted overflow-hidden mb-8">
              <div
                className="h-full bg-gradient-gold transition-smooth"
                style={{ width: `${(idx / questions.length) * 100}%` }}
              />
            </div>

            <AnimatePresence mode="wait">
              <motion.div
                key={current.id}
                initial={{ opacity: 0, y: 10 }}
                animate={{ opacity: 1, y: 0 }}
                exit={{ opacity: 0, y: -10 }}
                className="bg-gradient-card border border-border rounded-2xl p-6 md:p-8 shadow-medium"
              >
                <h2 className="font-display text-xl md:text-2xl font-bold mb-6 leading-relaxed text-foreground">
                  {current.question_text}
                </h2>

                <div className="grid gap-3 mb-6">
                  {options.map((opt) => {
                    const isSelected = selected === opt.key;
                    const isCorrect = correctAnswer !== null && opt.key === correctAnswer;
                    let cls =
                      "border-border bg-card hover:border-primary/40 hover:bg-primary/5";
                    if (revealed && practice) {
                      cls = isSelected
                        ? "border-primary bg-primary/5 text-foreground"
                        : "border-border bg-card opacity-60";
                    } else if (revealed) {
                      if (isCorrect)
                        cls = "border-success bg-success/10 text-foreground shadow-soft";
                      else if (isSelected)
                        cls = "border-destructive bg-destructive/10 text-foreground";
                      else cls = "border-border bg-card opacity-50";
                    } else if (isSelected) {
                      cls = "border-primary bg-primary/5";
                    }
                    return (
                      <motion.button
                        key={opt.key}
                        whileTap={{ scale: revealed ? 1 : 0.98 }}
                        onClick={() => handleSelect(opt.key)}
                        aria-pressed={isSelected}
                        aria-label={`${opt.key.toUpperCase()} ${opt.label}`}
                        disabled={authLoading || revealed || submitting}
                        className={`w-full text-right border-2 rounded-xl p-4 transition-smooth flex items-center justify-between gap-3 ${cls}`}
                      >
                        <div className="flex items-center gap-3 flex-1">
                          <span
                            className={`inline-flex h-8 w-8 shrink-0 items-center justify-center rounded-lg font-display font-bold text-sm ${
                              revealed && isCorrect
                                ? "bg-success text-success-foreground"
                                : revealed && !practice && isSelected
                                  ? "bg-destructive text-destructive-foreground"
                                  : "bg-muted text-muted-foreground"
                            }`}
                          >
                            {opt.key.toUpperCase()}
                          </span>
                          <span className="font-medium text-right flex-1">{opt.label}</span>
                        </div>
                        {revealed && isCorrect && (
                          <Check className="h-5 w-5 text-success shrink-0" />
                        )}
                        {revealed && !practice && isSelected && !isCorrect && (
                          <X className="h-5 w-5 text-destructive shrink-0" />
                        )}
                      </motion.button>
                    );
                  })}
                </div>

                {revealed && practice && (
                  <motion.div
                    initial={{ opacity: 0, y: 10 }}
                    animate={{ opacity: 1, y: 0 }}
                    className="mb-4 bg-accent-soft border border-accent/30 rounded-xl p-4"
                  >
                    <p className="font-display font-bold text-foreground mb-1 flex items-center gap-2">
                      <Sparkles className="h-4 w-4 text-accent" /> تدريب من غير حساب
                    </p>
                    <p className="text-sm text-foreground/80 leading-relaxed">
                      تم تسجيل اختيارك. سجّل الدخول قبل بدء جولة جديدة لتصحيح الإجابات وجمع النقاط.
                    </p>
                    <Button asChild size="sm" variant="gold" className="mt-3">
                      <Link to="/auth">
                        <LogIn className="h-4 w-4" /> سجّل دخول وكمّل بنقاط
                      </Link>
                    </Button>
                  </motion.div>
                )}

                {revealed && !practice && (
                  <motion.div
                    initial={{ opacity: 0, y: 10 }}
                    animate={{ opacity: 1, y: 0 }}
                    className="space-y-4 mb-4"
                  >
                    <div
                      className={`rounded-xl p-4 border-2 flex items-start gap-3 ${
                        isCorrectSelection
                          ? "bg-success/10 border-success/30"
                          : "bg-destructive/10 border-destructive/30"
                      }`}
                    >
                      <div
                        className={`shrink-0 inline-flex h-10 w-10 items-center justify-center rounded-full ${
                          isCorrectSelection ? "bg-success" : "bg-destructive"
                        }`}
                      >
                        {isCorrectSelection ? (
                          <Check className="h-5 w-5 text-success-foreground" />
                        ) : (
                          <X className="h-5 w-5 text-destructive-foreground" />
                        )}
                      </div>
                      <div className="flex-1">
                        <p className="font-display font-bold text-foreground mb-1">
                          {isCorrectSelection ? "إجابة صحيحة!" : "إجابة خاطئة"}
                        </p>
                        <p className="text-sm text-foreground/80">
                          {isCorrectSelection
                            ? `حصلت على ${lastEarned} نقطة`
                            : `الإجابة الصحيحة هي: ${correctAnswer?.toUpperCase()}`}
                        </p>
                      </div>
                    </div>

                    {revealedExplanation && (
                      <div className="bg-accent-soft border border-accent/30 rounded-xl p-4 flex items-start gap-3">
                        <BookOpen className="mt-0.5 h-5 w-5 shrink-0 text-gold-ink" />
                        <div className="text-sm text-foreground/90 leading-relaxed">
                          <span className="font-display font-semibold block mb-1 text-foreground">
                            الشرح
                          </span>
                          {revealedExplanation}
                        </div>
                      </div>
                    )}
                  </motion.div>
                )}

                {revealed && (
                  <Button variant="emerald" size="lg" className="w-full" onClick={next}>
                    {idx + 1 >= questions.length ? "إنهاء الاختبار" : "السؤال التالي"}
                  </Button>
                )}
              </motion.div>
            </AnimatePresence>
          </div>
        ) : null}
        <ReadingGuide path="/quiz" />
      </section>
    </Layout>
  );
};

export default Quiz;
