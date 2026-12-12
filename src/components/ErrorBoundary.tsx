import { Component, type ErrorInfo, type ReactNode } from "react";

interface Props {
  children: ReactNode;
}

interface State {
  hasError: boolean;
}

/**
 * A crash in any page used to leave the visitor with a blank screen. This keeps
 * the shell and offers a reload, so a bad render is recoverable.
 */
export class ErrorBoundary extends Component<Props, State> {
  state: State = { hasError: false };

  static getDerivedStateFromError(): State {
    return { hasError: true };
  }

  componentDidCatch(error: Error, info: ErrorInfo): void {
    // Keep the detail in the console for debugging; nothing is sent anywhere.
    console.error("Unhandled render error", error, info.componentStack);
  }

  private reload = (): void => {
    if (typeof window !== "undefined") window.location.reload();
  };

  render(): ReactNode {
    if (!this.state.hasError) return this.props.children;

    return (
      <div dir="rtl" lang="ar" className="min-h-screen flex items-center justify-center bg-gradient-hero px-6 text-center text-primary-foreground">
        <div className="max-w-md">
          <h1 className="font-display text-2xl font-bold mb-3">حصلت مشكلة في الصفحة</h1>
          <p className="text-sm leading-relaxed mb-6 opacity-90">
            حاجة غلط حصلت وانت بتفتح الصفحة دي. جرّب تحديث الصفحة، ولو المشكلة كملت ارجع للرئيسية.
          </p>
          <div className="flex flex-wrap items-center justify-center gap-3">
            <button
              type="button"
              onClick={this.reload}
              className="inline-flex h-11 items-center rounded-xl bg-accent px-5 text-sm font-bold text-primary"
            >
              تحديث الصفحة
            </button>
            <a href="/" className="inline-flex h-11 items-center rounded-xl border border-white/40 px-5 text-sm font-medium text-primary-foreground">
              الرئيسية
            </a>
          </div>
        </div>
      </div>
    );
  }
}
