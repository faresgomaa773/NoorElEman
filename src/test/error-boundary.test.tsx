import { describe, expect, it, vi } from "vitest";
import { render, screen } from "@testing-library/react";
import { ErrorBoundary } from "../components/ErrorBoundary";

function Boom(): JSX.Element {
  throw new Error("render failed");
}

describe("ErrorBoundary", () => {
  it("shows a recoverable message instead of a blank page", () => {
    const spy = vi.spyOn(console, "error").mockImplementation(() => {});
    render(
      <ErrorBoundary>
        <Boom />
      </ErrorBoundary>
    );
    expect(screen.getByText("حصلت مشكلة في الصفحة")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "تحديث الصفحة" })).toBeInTheDocument();
    spy.mockRestore();
  });

  it("renders children when nothing throws", () => {
    render(
      <ErrorBoundary>
        <p>تمام</p>
      </ErrorBoundary>
    );
    expect(screen.getByText("تمام")).toBeInTheDocument();
  });
});
