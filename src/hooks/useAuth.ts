import { useCallback, useEffect, useState } from "react";
import { User, Session } from "@supabase/supabase-js";
import { supabase } from "@/integrations/supabase/client";

const AUTH_SYNC_EVENT = "al-noor-auth-sync";

export function useAuth() {
  const [user, setUser] = useState<User | null>(null);
  const [session, setSession] = useState<Session | null>(null);
  const [isAdmin, setIsAdmin] = useState(false);
  // The session lives in Supabase only, so we always start by asking it.
  const [loading, setLoading] = useState(true);

  const checkAdmin = useCallback(async (currentUser: User | null): Promise<boolean> => {
    if (!currentUser) {
      setIsAdmin((prev) => (prev ? false : prev));
      return false;
    }

    // Admin is decided by the user_roles table only. No email is trusted here,
    // and this check is advisory: RLS on the server is the real gate.
    try {
      const { data, error } = await supabase
        .from("user_roles")
        .select("role")
        .eq("user_id", currentUser.id)
        .eq("role", "admin")
        .maybeSingle();

      if (error || !data) {
        setIsAdmin((prev) => (prev ? false : prev));
        return false;
      }

      setIsAdmin((prev) => (prev ? prev : true));
      return true;
    } catch {
      setIsAdmin((prev) => (prev ? false : prev));
      return false;
    }
  }, []);

  const syncSession = useCallback(
    async (nextSession: Session | null) => {
      const nextUser = nextSession?.user ?? null;
      setSession((prev) => (prev?.access_token === nextSession?.access_token ? prev : nextSession));
      setUser((prev) => (prev?.id === nextUser?.id ? prev : nextUser));
      if (nextUser) {
        await checkAdmin(nextUser);
      } else {
        setIsAdmin((prev) => (prev ? false : prev));
      }
      setLoading((prev) => (prev ? false : prev));
    },
    [checkAdmin]
  );

  useEffect(() => {
    let mounted = true;

    const {
      data: { subscription },
    } = supabase.auth.onAuthStateChange((_event, newSession) => {
      if (!mounted) return;
      void syncSession(newSession);
    });

    supabase.auth.getSession().then(({ data: { session: currentSession } }) => {
      if (!mounted) return;
      void syncSession(currentSession);
    });

    const handleCustomSync = () => {
      if (!mounted) return;
      supabase.auth.getSession().then(({ data: { session: currentSession } }) => {
        if (!mounted) return;
        void syncSession(currentSession);
      });
    };

    window.addEventListener(AUTH_SYNC_EVENT, handleCustomSync);

    return () => {
      mounted = false;
      subscription.unsubscribe();
      window.removeEventListener(AUTH_SYNC_EVENT, handleCustomSync);
    };
  }, [syncSession]);

  const signOut = useCallback(async () => {
    setUser(null);
    setSession(null);
    setIsAdmin(false);
    await supabase.auth.signOut();
    if (typeof window !== "undefined") {
      window.dispatchEvent(new CustomEvent(AUTH_SYNC_EVENT));
    }
  }, []);

  return { user, session, isAdmin, loading, signOut };
}
