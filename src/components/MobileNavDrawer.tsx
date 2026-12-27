import { useEffect, useRef, useState, type ReactNode, type RefObject } from "react";
import { createPortal } from "react-dom";
import { AnimatePresence, motion } from "framer-motion";
import { X } from "lucide-react";
import { DURATION, EASE, prefersReducedMotion } from "@/lib/motion";

/**
 * The phone menu, as a drawer that slides in from the left edge.
 *
 * Why a drawer instead of the panel that used to push the page down: on a
 * phone the list is taller than the header strip, and pushing the page made
 * the visitor lose their place. A drawer keeps the page still behind a
 * backdrop and gives the thumb one obvious way out.
 *
 * Behaviour that the visitor can feel, so it is spelled out here:
 * - it slides with the project's own motion tokens and stops moving entirely
 *   when the system asks for reduced motion;
 * - the backdrop, Escape, a leftward swipe and the close button all close it;
 * - focus moves into the drawer while it is open, Tab stays inside, and focus
 *   returns to the trigger when it closes;
 * - the page behind it does not scroll.
 */

/** The project's own reduced-motion check, kept live while the drawer is mounted. */
function useReducedMotionSetting(): boolean {
  const [reduced, setReduced] = useState(() => prefersReducedMotion());

  useEffect(() => {
    const query = window.matchMedia?.("(prefers-reduced-motion: reduce)");
    if (!query) return;
    const onChange = () => setReduced(query.matches);
    onChange();
    query.addEventListener?.("change", onChange);
    return () => query.removeEventListener?.("change", onChange);
  }, []);

  return reduced;
}

const SWIPE_CLOSE_PX = 64;
const SWIPE_CLOSE_VELOCITY = 500;

interface MobileNavDrawerProps {
  open: boolean;
  onClose: () => void;
  /** The header button that opens the drawer, so focus can go back to it. */
  triggerRef: RefObject<HTMLButtonElement>;
  title: string;
  children: ReactNode;
}

export function MobileNavDrawer({ open, onClose, triggerRef, title, children }: MobileNavDrawerProps) {
  const panelRef = useRef<HTMLDivElement>(null);
  const reduceMotion = useReducedMotionSetting();
  const surfaceDuration = reduceMotion ? 0 : DURATION.surface;
  const fadeDuration = reduceMotion ? 0 : DURATION.base;

  useEffect(() => {
    if (!open) return;
    const panel = panelRef.current;
    const previouslyFocused = document.activeElement as HTMLElement | null;
    // Copied now: by cleanup time the ref may point at a different node.
    const trigger = triggerRef.current;

    const focusable = (): HTMLElement[] =>
      Array.from(
        panel?.querySelectorAll<HTMLElement>(
          'a[href], button:not([disabled]), [tabindex]:not([tabindex="-1"])'
        ) ?? []
      );

    const first = focusable()[0];
    if (first) {
      first.focus();
    } else {
      panel?.focus();
    }

    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === "Escape") {
        event.preventDefault();
        onClose();
        return;
      }
      if (event.key !== "Tab") return;
      const items = focusable();
      if (items.length === 0) {
        event.preventDefault();
        panel?.focus();
        return;
      }
      const firstItem = items[0];
      const lastItem = items[items.length - 1];
      if (event.shiftKey && document.activeElement === firstItem) {
        event.preventDefault();
        lastItem.focus();
      } else if (!event.shiftKey && document.activeElement === lastItem) {
        event.preventDefault();
        firstItem.focus();
      }
    };

    const desktop = window.matchMedia?.("(min-width: 1280px)");
    const closeOnDesktop = () => { if (desktop?.matches) onClose(); };
    desktop?.addEventListener?.("change", closeOnDesktop);
    closeOnDesktop();
    document.addEventListener("keydown", onKeyDown);
    const previousOverflow = document.body.style.overflow;
    document.body.style.overflow = "hidden";

    return () => {
      desktop?.removeEventListener?.("change", closeOnDesktop);
      document.removeEventListener("keydown", onKeyDown);
      document.body.style.overflow = previousOverflow;
      const target = trigger ?? previouslyFocused;
      target?.focus();
    };
  }, [open, onClose, triggerRef]);

  if (typeof document === "undefined") return null;

  return createPortal(
    <AnimatePresence>
      {open && (
        <div className="fixed inset-0 z-[90] xl:hidden">
          <motion.div
            data-testid="mobile-nav-backdrop"
            className="absolute inset-0 bg-black/40"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            transition={{ duration: fadeDuration, ease: EASE.standard }}
            onClick={onClose}
            aria-hidden="true"
          />
          <motion.div
            ref={panelRef}
            id="mobile-nav-drawer"
            role="dialog"
            aria-modal="true"
            aria-label={title}
            tabIndex={-1}
            className="absolute inset-y-0 left-0 flex w-[86%] max-w-xs flex-col overflow-y-auto rounded-e-2xl bg-background shadow-medium focus:outline-none"
            initial={{ x: "-100%" }}
            animate={{ x: 0 }}
            exit={{ x: "-100%" }}
            transition={{ duration: surfaceDuration, ease: EASE.enter }}
            drag="x"
            dragConstraints={{ left: 0, right: 0 }}
            dragElastic={{ left: 0.5, right: 0 }}
            onDragEnd={(_, info) => {
              if (info.offset.x < -SWIPE_CLOSE_PX || info.velocity.x < -SWIPE_CLOSE_VELOCITY) {
                onClose();
              }
            }}
          >
            <div className="flex h-16 shrink-0 items-center justify-between border-b border-border/40 px-4">
              <span className="font-display text-lg font-bold text-primary">{title}</span>
              <button
                type="button"
                onClick={onClose}
                aria-label="إغلاق القائمة"
                className="inline-flex h-11 w-11 items-center justify-center rounded-lg hover:bg-muted"
              >
                <X className="h-5 w-5" />
              </button>
            </div>
            <div className="flex-1 px-4 py-4">{children}</div>
          </motion.div>
        </div>
      )}
    </AnimatePresence>,
    document.body
  );
}
