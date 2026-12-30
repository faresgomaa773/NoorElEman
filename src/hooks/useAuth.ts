import { useCallback, useEffect, useRef, useState } from "react";
import { User, Session } from "@supabase/supabase-js";
import { supabase } from "@/integrations/supabase/client";

const AUTH_SYNC_EVENT = "al-noor-auth-sync";

export function useAuth() {
  const [user, setUser] = useState<User | null>(null);
  const [session, setSession] = useState<Session | null>(null);
  const [isAdmin, setIsAdmin] = useState(false);
  // The session lives in Supabase only, so we always start by asking it.
  const [loading, setLoading] = useState(true);

  const revision = useRef(0);
  const syncSession = useCallback(async (next: Session | null) => {
    const ticket = ++revision.current;
    setUser(next?.user ?? null);
    setSession(next);
    setIsAdmin(false);
    setLoading(!!next);
    if (!next) return;
    // Leave the auth callback before making another Supabase request.
    await Promise.resolve();
    if (ticket !== revision.current) return;
    try {
      const { data, error } = await supabase.from("user_roles").select("role")
        .eq("user_id", next.user.id).eq("role", "admin").maybeSingle();
      if (ticket === revision.current) setIsAdmin(!error && data?.role === "admin");
    } catch {
      // Keep the default non-admin state on network failure.
    } finally {
      if (ticket === revision.current) setLoading(false);
    }
  }, []);

  useEffect(() => {
    let mounted = true;

    const {
      data: { subscription },
    } = supabase.auth.onAuthStateChange((_event, newSession) => {
      if (!mounted) return;
      void syncSession(newSession);
    });

    const handleCustomSync = () => {
      const ticket = ++revision.current;
      void supabase.auth.getSession().then(({ data }) => {
        if (mounted && ticket === revision.current) void syncSession(data.session);
      }).catch(() => {
        if (mounted && ticket === revision.current) void syncSession(null);
      });
    };
    handleCustomSync();

    window.addEventListener(AUTH_SYNC_EVENT, handleCustomSync);

    return () => {
      mounted = false;
      ++revision.current;
      subscription.unsubscribe();
      window.removeEventListener(AUTH_SYNC_EVENT, handleCustomSync);
    };
  }, [syncSession]);

  const signOut = useCallback(async () => {
    ++revision.current;
    setLoading(false);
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
