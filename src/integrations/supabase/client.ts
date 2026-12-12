import { createClient, type SupabaseClient, type Session } from "@supabase/supabase-js";
import type { Database } from "./types";
import { supabaseConfigProblem } from "./config";
import { DEFAULT_AZKAR, DEFAULT_DUAS, DEFAULT_QUESTIONS } from "@/data/islamicData";

const SUPABASE_URL = import.meta.env.VITE_SUPABASE_URL as string | undefined;
const SUPABASE_PUBLISHABLE_KEY = import.meta.env.VITE_SUPABASE_PUBLISHABLE_KEY as string | undefined;

type TableName = keyof Database["public"]["Tables"];

const STORAGE_PREFIX = "al_noor_local_db_";

/**
 * Content (azkar, duas, questions) has a static copy in the bundle so a visitor
 * can read the site even when Supabase is not configured. Accounts, sessions
 * and points are never stored on the device: they live in Supabase only.
 */
function readStore<T>(key: string, fallback: T): T {
  if (typeof window === "undefined") return fallback;
  try {
    const raw = localStorage.getItem(STORAGE_PREFIX + key);
    if (!raw) return fallback;
    return JSON.parse(raw) as T;
  } catch {
    return fallback;
  }
}

function writeStore<T>(key: string, value: T): void {
  if (typeof window === "undefined") return;
  try {
    localStorage.setItem(STORAGE_PREFIX + key, JSON.stringify(value));
  } catch {
    // Ignore storage quota errors
  }
}

function makeId(): string {
  if (typeof crypto !== "undefined" && typeof crypto.randomUUID === "function") {
    return crypto.randomUUID();
  }
  return "id-" + Math.random().toString(36).slice(2) + "-" + Date.now().toString(36);
}

/**
 * Content has one authored source: src/data/islamicData.ts. Supabase holds a
 * copy that the admin panel edits, and scripts/export-content-sql.mjs seeds the
 * database from that same file. The local fallback reads the bundle directly,
 * so a stale copy in localStorage can never win.
 */
function getTableRows(table: TableName): Record<string, unknown>[] {
  switch (table) {
    case "azkar":
      return DEFAULT_AZKAR as unknown as Record<string, unknown>[];
    case "duas":
      return DEFAULT_DUAS as unknown as Record<string, unknown>[];
    case "questions":
      return DEFAULT_QUESTIONS as unknown as Record<string, unknown>[];
    default:
      return [];
  }
}

function setTableRows(table: TableName, rows: Record<string, unknown>[]): void {
  writeStore(table, rows);
}

/** Editing content is an admin action and needs a real signed-in session. */
const ADMIN_ONLY_TABLES = new Set<TableName>(["azkar", "duas", "questions", "user_roles"]);

const NOT_AVAILABLE = "تسجيل الدخول غير متاح في هذه النسخة، والمحتوى بيتقرأ من نسخة ثابتة.";

function createLocalQueryBuilder(table: TableName) {
  let op: "select" | "insert" | "update" | "delete" = "select";
  let payloadData: Record<string, unknown> | Record<string, unknown>[] | null = null;
  const filters: Array<(row: Record<string, unknown>) => boolean> = [];
  let orderCol: string | null = null;
  let orderAsc = true;
  let singleMode = false;

  const execute = async (): Promise<{ data: unknown; error: null | { message: string } }> => {
    if (op !== "select" && ADMIN_ONLY_TABLES.has(table)) {
      return { data: null, error: { message: "غير مصرح لك بتنفيذ هذه العملية (للمدراء فقط)." } };
    }

    const nowIso = new Date().toISOString();
    let rows = [...getTableRows(table)];

    if (op === "insert" && payloadData) {
      const items = Array.isArray(payloadData) ? payloadData : [payloadData];
      const inserted = items.map((item) => ({
        id: (item.id as string) || makeId(),
        created_at: nowIso,
        updated_at: nowIso,
        ...item,
      }));
      rows.push(...inserted);
      setTableRows(table, rows);
      return { data: singleMode ? inserted[0] ?? null : inserted, error: null };
    }

    if (op === "update" && payloadData && !Array.isArray(payloadData)) {
      const updated: Record<string, unknown>[] = [];
      rows = rows.map((row) => {
        if (filters.every((fn) => fn(row))) {
          const next = { ...row, ...payloadData, updated_at: nowIso };
          updated.push(next);
          return next;
        }
        return row;
      });
      setTableRows(table, rows);
      return { data: singleMode ? updated[0] ?? null : updated, error: null };
    }

    if (op === "delete") {
      const remaining = rows.filter((row) => !filters.every((fn) => fn(row)));
      setTableRows(table, remaining);
      return { data: null, error: null };
    }

    let result = rows.filter((row) => filters.every((fn) => fn(row)));
    if (orderCol) {
      const col = orderCol;
      result = [...result].sort((a, b) => {
        const va = a[col];
        const vb = b[col];
        if (typeof va === "number" && typeof vb === "number") {
          return orderAsc ? va - vb : vb - va;
        }
        return orderAsc
          ? String(va ?? "").localeCompare(String(vb ?? ""))
          : String(vb ?? "").localeCompare(String(va ?? ""));
      });
    }

    if (singleMode) {
      return { data: result[0] ?? null, error: null };
    }
    return { data: result, error: null };
  };

  const builder = {
    select: (_columns?: string) => {
      if (op === "select") op = "select";
      return builder;
    },
    insert: (values: Record<string, unknown> | Record<string, unknown>[]) => {
      op = "insert";
      payloadData = values;
      return builder;
    },
    update: (values: Record<string, unknown>) => {
      op = "update";
      payloadData = values;
      return builder;
    },
    delete: () => {
      op = "delete";
      return builder;
    },
    eq: (column: string, value: unknown) => {
      filters.push((row) => row[column] === value);
      return builder;
    },
    order: (column: string, opts?: { ascending?: boolean }) => {
      orderCol = column;
      orderAsc = opts?.ascending ?? true;
      return builder;
    },
    abortSignal: (_signal?: AbortSignal) => builder,
    maybeSingle: () => {
      singleMode = true;
      return builder;
    },
    single: () => {
      singleMode = true;
      return builder;
    },
    then: <TResult1 = { data: unknown; error: null | { message: string } }, TResult2 = never>(
      onfulfilled?: ((value: { data: unknown; error: null | { message: string } }) => TResult1 | PromiseLike<TResult1>) | null,
      onrejected?: ((reason: unknown) => TResult2 | PromiseLike<TResult2>) | null
    ) => execute().then(onfulfilled, onrejected),
  };

  return builder;
}

/**
 * Scoring for the quiz runs here only when there is no Supabase project
 * configured (or the server has no submit function yet). Nothing is stored:
 * without an account there is nowhere to keep points.
 */
function scoreAnswerLocally(questionId: string, selectedAnswer: string) {
  const normalized = selectedAnswer.toLowerCase();
  if (!["a", "b", "c", "d"].includes(normalized)) {
    return { data: null, error: { message: "خيار غير صالح." } };
  }
  const questions = getTableRows("questions") as unknown as Database["public"]["Tables"]["questions"]["Row"][];
  const question = questions.find((q) => q.id === questionId);
  if (!question) {
    return { data: null, error: { message: "السؤال مش موجود." } };
  }
  const isCorrect = question.correct_answer.toLowerCase() === normalized;
  return {
    data: [
      {
        is_correct: isCorrect,
        points_earned: isCorrect ? question.points : 0,
        correct_answer: question.correct_answer,
        explanation: question.explanation ?? "",
      },
    ],
    error: null,
  };
}

function executeLocalRpc(fnName: string, args?: Record<string, unknown>) {
  if (fnName === "get_public_questions") {
    const questions = getTableRows("questions") as unknown as Database["public"]["Tables"]["questions"]["Row"][];
    const publicQuestions = questions.map((q) => ({
      id: q.id,
      category: q.category,
      question_text: q.question_text,
      option_a: q.option_a,
      option_b: q.option_b,
      option_c: q.option_c,
      option_d: q.option_d,
      points: q.points,
      explanation: q.explanation ?? "",
    }));
    return { data: publicQuestions, error: null };
  }

  if (fnName === "submit_quiz_answer") {
    return scoreAnswerLocally(String(args?._question_id ?? ""), String(args?._selected_answer ?? ""));
  }

  if (fnName === "admin_get_questions") {
    return { data: null, error: { message: "غير مصرح بالوصول إلى بيانات الإدارة." } };
  }

  return { data: null, error: { message: NOT_AVAILABLE } };
}

function createHybridClient(rawRemoteClient: SupabaseClient<Database> | null): SupabaseClient<Database> {
  type AuthListener = (event: string, session: Session | null) => void;
  const listeners = new Set<AuthListener>();

  if (rawRemoteClient) {
    rawRemoteClient.auth.onAuthStateChange((event, remoteSession) => {
      listeners.forEach((cb) => {
        try {
          cb(event, remoteSession);
        } catch {
          // Ignore callback errors
        }
      });
    });
  }

  const noRemote = async () => ({ data: { user: null, session: null }, error: { message: NOT_AVAILABLE } });

  const client = {
    from: (table: TableName) => {
      if (!rawRemoteClient) return createLocalQueryBuilder(table);
      return rawRemoteClient.from(table);
    },
    rpc: async (fnName: keyof Database["public"]["Functions"], args?: Record<string, unknown>) => {
      if (!rawRemoteClient) return executeLocalRpc(fnName, args);
      const res = await rawRemoteClient.rpc(fnName, args as never);
      if (res.error) return executeLocalRpc(fnName, args);
      return res;
    },
    auth: {
      getSession: async () => {
        if (!rawRemoteClient) return { data: { session: null }, error: null };
        return rawRemoteClient.auth.getSession();
      },
      onAuthStateChange: (callback: AuthListener) => {
        listeners.add(callback);
        return {
          data: {
            subscription: {
              unsubscribe: () => {
                listeners.delete(callback);
              },
            },
          },
        };
      },
      signUp: async (credentials: {
        email: string;
        password: string;
        options?: { emailRedirectTo?: string; data?: { display_name?: string } };
      }) => {
        if (!rawRemoteClient) return noRemote();
        return rawRemoteClient.auth.signUp({
          email: credentials.email.trim().toLowerCase(),
          password: credentials.password,
          options: credentials.options,
        });
      },
      signInWithPassword: async (credentials: { email: string; password: string }) => {
        if (!rawRemoteClient) return noRemote();
        return rawRemoteClient.auth.signInWithPassword({
          email: credentials.email.trim().toLowerCase(),
          password: credentials.password,
        });
      },
      signOut: async () => {
        if (!rawRemoteClient) return { error: null };
        return rawRemoteClient.auth.signOut();
      },
    },
  };

  return client as unknown as SupabaseClient<Database>;
}

/**
 * A bad environment variable used to throw out of createClient and take the
 * whole app down with it, leaving a blank page. Instead the site falls back to
 * the bundle (readable, read-only) and the reason is logged loudly, so a
 * misconfiguration is visible in the console and in the deploy logs rather than
 * silently papered over.
 */
function createRemoteClient(): SupabaseClient<Database> | null {
  const problem = supabaseConfigProblem(SUPABASE_URL, SUPABASE_PUBLISHABLE_KEY);
  if (problem) {
    console.error(`[supabase] ${problem}`);
    return null;
  }

  try {
    return createClient<Database>(SUPABASE_URL!.trim(), SUPABASE_PUBLISHABLE_KEY!.trim(), {
      auth: {
        storage: typeof window !== "undefined" ? window.localStorage : undefined,
        persistSession: true,
        autoRefreshToken: true,
      },
    });
  } catch (error) {
    console.error(
      "[supabase] createClient failed, so the site is running read-only from the bundle.",
      error
    );
    return null;
  }
}

const rawRemoteSupabase: SupabaseClient<Database> | null = createRemoteClient();

export const supabase: SupabaseClient<Database> = createHybridClient(rawRemoteSupabase);
