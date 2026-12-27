import { describe, it, expect } from "vitest";
import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import { HelmetProvider } from "react-helmet-async";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { MemoryRouter } from "react-router-dom";
import { QuranAudioProvider } from "@/contexts/QuranAudioContext";
import Quiz from "@/pages/Quiz";

// S1 in docs/security-audit-pass-2.md. The answer key is no longer in the
// bundle, so an anonymous visitor cannot be scored or told the right answer.
// The rule that matters is that this must never look like a real result: no
// "correct", no "wrong", no silent zero. It says it is practice and points at
// sign-in.

function renderQuiz() {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <HelmetProvider>
      <QueryClientProvider client={queryClient}>
        <QuranAudioProvider>
          <MemoryRouter initialEntries={["/quiz"]}>
            <Quiz />
          </MemoryRouter>
        </QuranAudioProvider>
      </QueryClientProvider>
    </HelmetProvider>
  );
}

describe("anonymous quiz play", () => {
  it("answers as practice and never claims the answer was right or wrong", async () => {
    renderQuiz();

    const options = await screen.findAllByRole("button", { name: /^[A-D]\s/ });
    expect(options.length).toBeGreaterThanOrEqual(4);
    fireEvent.click(options[0]);

    await waitFor(() => {
      expect(screen.getByText(/تدريب من غير حساب/)).toBeInTheDocument();
    });
    expect(options[0].querySelector(".lucide-x, .bg-destructive")).toBeNull();
    expect(options[0]).toHaveAttribute("aria-pressed", "true");
    expect(screen.queryByText(/إجابة صحيحة/)).toBeNull();
    expect(screen.queryByText(/إجابة خاطئة/)).toBeNull();
    expect(screen.getByText(/سجّل دخول وكمّل بنقاط/)).toBeInTheDocument();
  });

  it("ends guest practice without a fabricated score", async () => {
    renderQuiz();
    for (let n = 1; n <= 10; n++) {
      const choice = await waitFor(() => {
        const button = screen.getByRole("button", { name: /^A\s/ });
        expect(button).toBeEnabled();
        expect(button).toHaveAttribute("aria-pressed", "false");
        return button;
      });
      fireEvent.click(choice);
      fireEvent.click(await screen.findByRole("button", { name: n === 10 ? "إنهاء الاختبار" : "السؤال التالي" }));
    }
    expect(await screen.findByText("أكملت 10 أسئلة تدريبية")).toBeInTheDocument();
    expect(screen.queryByText(/الدقة|أطول سلسلة|0%/)).toBeNull();
  }, 15000);
});
