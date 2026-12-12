/**
 * The motion system, as code.
 *
 * Four durations, two curves, nothing else. Anything that animates picks one of
 * these so the whole app moves at the same tempo, and so a reviewer can tell a
 * deliberate motion from an arbitrary one.
 *
 * Only transform and opacity are animated. Never width, height, top or
 * box-shadow: those force layout and repaint on a mid-range Android phone.
 */
export const DURATION = {
  /** A tap: button press, counter, toggle. */
  fast: 0.12,
  /** A state change: highlight, selection, revealing detail. */
  base: 0.18,
  /** A surface arriving or leaving: sheet, page, menu. */
  surface: 0.26,
  /** Movement to a target: ring, progress bar. */
  move: 0.4,
} as const;

export const EASE = {
  /** Default: quick out, calm settle. */
  standard: [0.2, 0, 0, 1] as const,
  /** Surfaces that rise from the bottom. */
  enter: [0.05, 0.7, 0.1, 1] as const,
} as const;

/** Distance moved, in pixels. Anything larger reads as a jump. */
export const DISTANCE = {
  small: 8,
  page: 16,
  surface: 24,
} as const;

/** Stagger between list items, and how many items may stagger at most. */
export const STAGGER = { step: 0.04, max: 5 } as const;

/** True when the visitor asked their system to reduce motion. */
export function prefersReducedMotion(): boolean {
  if (typeof window === "undefined" || !window.matchMedia) return false;
  return window.matchMedia("(prefers-reduced-motion: reduce)").matches;
}

/** A duration that collapses to zero when motion is reduced. */
export function motionDuration(seconds: number): number {
  return prefersReducedMotion() ? 0 : seconds;
}
