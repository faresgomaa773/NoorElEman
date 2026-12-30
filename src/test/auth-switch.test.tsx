import { it, expect, vi } from "vitest";
import { act, renderHook, waitFor } from "@testing-library/react";
import { useAuth } from "@/hooks/useAuth";

const mock = vi.hoisted(() => ({
  listener: (_event: string, _session: unknown) => { return; },
  role: vi.fn()
}));
vi.mock("@/integrations/supabase/client", () => ({
  supabase: {
    auth: {
      onAuthStateChange(fn: typeof mock.listener) {
        mock.listener = fn;
        return { data: { subscription: { unsubscribe: vi.fn() } } };
      },
      getSession: async () => ({ data: { session: null } })
    },
    from: () => ({ select() { return this; }, eq() { return this; }, maybeSingle: mock.role })
  }
}));

it("ignores late admin results after switching accounts", async () => {
  let finish!: (value: unknown) => void;
  mock.role.mockReturnValueOnce(new Promise(resolve => { finish = resolve; })).mockResolvedValueOnce({ data: null });
  const { result } = renderHook(useAuth);
  await waitFor(() => expect(result.current.loading).toBe(false));
  await act(async () => mock.listener("SIGNED_IN", { user: { id: "a" } }));
  await act(async () => mock.listener("SIGNED_IN", { user: { id: "b" } }));
  await act(async () => finish({ data: { role: "admin" } }));
  expect(mock.role).toHaveBeenCalledTimes(2);
  expect(result.current.user?.id).toBe("b");
  expect(result.current.isAdmin).toBe(false);
});
