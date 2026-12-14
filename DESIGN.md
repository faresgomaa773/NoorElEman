---
version: "DESIGN.md 1.0"
name: NoorElEman Design System
analyzedBy: NoorElEman
license: "Project asset — same license as the NoorElEman repository"
description: "The design language of نور الإيمان — an Arabic, RTL, Islamic reading site. Warm paper instead of white, emerald as the single action color, gold as a marker that never fills a control, Amiri for scripture and Cairo/Fustat for everything you scan or tap, hairline rules instead of stacked cards, and generous vertical silence between sections."

informedBy:
  anthropic: "Editorial paper discipline: one canvas, hairline rules instead of shadows, an interface with no chromatic accent, serif reserved for reading and sans for anything you tap."
  oura: "Warm cream as the resting surface, thin display weights so scale carries hierarchy, earth tones kept off buttons, long vertical silences between sections."
  aljazeera: "Arabic-language publishing structure: flat paper, rules over elevation, and an identity color used as a marker pen rather than a control."

colors:
  canvas: "#fbf6ef"
  canvas-deep: "#f3ede2"
  surface: "#ffffff"
  surface-muted: "#f3efe7"
  primary: "#2d6c51"
  primary-hover: "#255a44"
  primary-soft: "#e7f0eb"
  on-primary: "#fbf6ef"
  accent: "#d4af35"
  accent-ink: "#755f15"
  accent-soft: "#faf4e1"
  accent-on-emerald: "#f5e2a3"
  ink: "#1a212d"
  ink-muted: "#4f5869"
  hairline: "#e6ddcd"
  hairline-strong: "#d8cbb4"
  success: "#358d67"
  destructive: "#c2352f"

typography:
  display:
    fontFamily: Fustat
    fontSize: 44px
    fontWeight: 700
    lineHeight: 1.25
  display-sm:
    fontFamily: Fustat
    fontSize: 32px
    fontWeight: 700
    lineHeight: 1.3
  heading:
    fontFamily: Fustat
    fontSize: 24px
    fontWeight: 700
    lineHeight: 1.4
  title:
    fontFamily: Fustat
    fontSize: 18px
    fontWeight: 700
    lineHeight: 1.5
  lead:
    fontFamily: Cairo
    fontSize: 18px
    fontWeight: 400
    lineHeight: 1.9
  body:
    fontFamily: Cairo
    fontSize: 16px
    fontWeight: 400
    lineHeight: 1.85
  body-sm:
    fontFamily: Cairo
    fontSize: 14px
    fontWeight: 400
    lineHeight: 1.75
  caption:
    fontFamily: Cairo
    fontSize: 13px
    fontWeight: 500
    lineHeight: 1.6
  eyebrow:
    fontFamily: Cairo
    fontSize: 12px
    fontWeight: 600
    lineHeight: 1.4
    letterSpacing: 0.04em
  quran:
    fontFamily: Amiri
    fontSize: 26px
    fontWeight: 400
    lineHeight: 2.1
  quran-sm:
    fontFamily: Amiri
    fontSize: 20px
    fontWeight: 400
    lineHeight: 2

spacing:
  xxs: 4px
  xs: 8px
  sm: 12px
  md: 16px
  lg: 24px
  xl: 32px
  section: 64px
  section-lg: 96px
  gutter: 20px
  container: 1100px

rounded:
  sm: 8px
  md: 12px
  lg: 16px
  xl: 24px
  full: 999px
---

# نور الإيمان — Design System

## Overview

The site is a reading room, not a dashboard. The canvas is warm paper (`{colors.canvas}`), never pure white; the ink is a soft near-black (`{colors.ink}`); the only saturated thing on the page is emerald (`{colors.primary}`), and it is reserved for the one action that matters on a screen. Gold (`{colors.accent}`) is a marker: a rule under an eyebrow, the frame of the daily-verse band, a small dot before a section label. It never fills a button and never colors a link.

Arabic sets the rhythm. Amiri (`{typography.quran}`) carries scripture and nothing else — ayah text, adhkar bodies, the daily verse — with line height above 2 so the diacritics breathe. Cairo (`{typography.body}`) carries everything you read as prose; Fustat (`{typography.display}`) carries headings. Hierarchy comes from size and space, not from weight or color: one display size per screen, one heading size per section, one body size for prose.

Structure is drawn with hairlines (`{colors.hairline}`), not with cards. A section is separated from the next by 64–96px of air and, where a boundary is genuinely needed, a single 1px rule. Cards exist only for things you can act on as a unit; they are white (`{colors.surface}`) with a hairline border and no shadow, and they never sit inside another card.

The page reads right to left. Every layout is authored in RTL first: the first item of a row is the rightmost, arrows point left, icons sit on the right of their label, and numbers inside Arabic sentences keep their own direction (`dir="ltr"` on the number only). Anything that looks correct in LTR and is then mirrored is wrong.

**Key characteristics**

- Warm paper canvas, white surfaces, hairline rules, no shadows on content.
- One action color (emerald) per screen; gold used only as a marker.
- Amiri for scripture, Cairo for prose, Fustat for headings; no fourth voice.
- Sections separated by air and rules, never by nested rounded cards.
- Motion is short, quiet and reversible; nothing moves that the user did not ask to move.
- 44px is the floor for anything tappable.

## Colors

### Brand & Action
- **Emerald** (`{colors.primary}` — #2d6c51): primary buttons, active navigation, the single link in a section, the verse band's ground. The only saturated color allowed to fill a surface.
- **Emerald Hover** (`{colors.primary-hover}` — #255a44): pressed and hover state of emerald fills. Never used as a resting color.
- **Emerald Soft** (`{colors.primary-soft}` — #e7f0eb): the tint behind a selected row, an icon well, or a quiet callout. Never a button fill.
- **Paper on Emerald** (`{colors.on-primary}` — #fbf6ef): text and icons on emerald.
- **Gold** (`{colors.accent}` — #d4af35): rules, dots, small frames, the accent on the verse band. A marker pen, not a control.
- **Gold Ink** (`{colors.accent-ink}` — #755f15): gold used as *text* on paper, darkened to stay above 5:1 contrast.
- **Gold on Emerald** (`{colors.accent-on-emerald}` — #f5e2a3): gold text and rules on the emerald band.

### Surface
- **Canvas** (`{colors.canvas}` — #fbf6ef): the page. Never replaced by white for a whole section.
- **Canvas Deep** (`{colors.canvas-deep}` — #f3ede2): a band that needs to sit slightly behind the page, such as the prayer-times strip.
- **Surface** (`{colors.surface}` — #ffffff): cards, inputs, popovers.
- **Surface Muted** (`{colors.surface-muted}` — #f3efe7): chips, tab tracks, secondary rows.
- **Hairline** (`{colors.hairline}` — #e6ddcd): every rule, card border and input border at rest.
- **Hairline Strong** (`{colors.hairline-strong}` — #d8cbb4): the same rule on hover, and dividers inside a card.

### Text
- **Ink** (`{colors.ink}` — #1a212d): headings, scripture, primary reading text.
- **Ink Muted** (`{colors.ink-muted}` — #4f5869): descriptions, metadata, secondary reading text. Never lighter than this for body copy.
- **Gold Ink** (`{colors.accent-ink}`): eyebrows and small labels where gold is wanted as text.

### Semantic
- **Success** (`{colors.success}` — #358d67): completed counts, saved state.
- **Destructive** (`{colors.destructive}` — #c2352f): errors and destructive actions only.

## Typography

### Font family
Three faces, three jobs, no exceptions:

- **Amiri** (`{typography.quran}`, `{typography.quran-sm}`) — scripture only: ayah text, adhkar and dua bodies, the daily verse. Line height 2.0–2.1 because Arabic diacritics need the room; never below 20px on phones.
- **Cairo** (`{typography.lead}` through `{typography.eyebrow}`) — prose, navigation, buttons, labels, metadata. The voice of the interface.
- **Fustat** (`{typography.display}` through `{typography.title}`) — headings and card titles only. Never for buttons, labels or metadata.

### Hierarchy

| Token | Family | Size | Weight | Line height | Use |
|---|---|---|---|---|---|
| `{typography.display}` | Fustat | 44px | 700 | 1.25 | The one headline a page opens with |
| `{typography.display-sm}` | Fustat | 32px | 700 | 1.3 | Section headline on phones |
| `{typography.heading}` | Fustat | 24px | 700 | 1.4 | Section titles |
| `{typography.title}` | Fustat | 18px | 700 | 1.5 | Card and item titles |
| `{typography.lead}` | Cairo | 18px | 400 | 1.9 | The paragraph under a headline |
| `{typography.body}` | Cairo | 16px | 400 | 1.85 | Default reading text |
| `{typography.body-sm}` | Cairo | 14px | 400 | 1.75 | Card descriptions, dense text |
| `{typography.caption}` | Cairo | 13px | 500 | 1.6 | Metadata, counts, helper text |
| `{typography.eyebrow}` | Cairo | 12px | 600 | 1.4 | Section overlines, tracked 0.04em |
| `{typography.quran}` | Amiri | 26px | 400 | 2.1 | Ayah, dhikr and dua text |
| `{typography.quran-sm}` | Amiri | 20px | 400 | 2.0 | Scripture inside a card or a list |

### Principles
- **One display per screen.** If a second thing needs to shout, it is a `{typography.heading}` with more space around it, not a bigger size.
- **Weight is constant.** Headings are 700, prose 400, labels 500–600. Contrast comes from size and air, not from pushing weight to 800.
- **Arabic line height is generous.** 1.85–1.9 for Cairo prose, 2.0+ for Amiri. Tight leading clips diacritics and reads as a mistake.
- **Numbers inside Arabic text stay LTR.** Wrap a numeral in `dir="ltr"` when it sits between Arabic words; do not let the bidi algorithm reorder it.
- **No italics, no faux-bold, no letter-spacing on Arabic.** Tracking is only for the Latin-free eyebrow label, where 0.04em is applied to a short uppercase-style label.

## Layout

### Spacing system
4px base with 8/12/16/24/32 steps inside components; 64px between sections on phones and 96px on desktop; 20px page gutter on phones, 32px from `md` up.

### Grid & container
One container: 1100px max, 20–32px gutters. Sections stack in a single column on phones and move to two or three columns at `md` (768px) and `lg` (1024px). The homepage's feature list is a hairline-ruled grid on desktop and a hairline-ruled list on phones — the same rules, fewer columns.

### Whitespace philosophy
Space is the primary separator. A section boundary is 64–96px of canvas plus, where a boundary must be explicit, one hairline rule that runs the container width. Nothing is boxed twice: a card inside a card is always a mistake.

### Responsive strategy
- **Breakpoints:** 640 / 768 / 1024 / 1280. Phone-first; the phone layout is the design, the desktop layout is the same design with more columns.
- **Touch targets:** 44×44px minimum for every control, including icon buttons, chips, list rows and the drawer's rows. A control that looks 32px tall gets 44px of hit area.
- **Collapsing:** grids collapse to one column; the header keeps its single menu trigger on the left edge of the header; nothing collapses into a carousel.

## Elevation & Depth

There is no shadow on content. Depth is expressed by surface tone and rules:

- Page on canvas (`{colors.canvas}`); a card is `{colors.surface}` with a 1px `{colors.hairline}` border.
- Hover raises a card by darkening its border to `{colors.hairline-strong}` and nothing else.
- Shadows (`--shadow-soft`, `--shadow-medium`) are reserved for things that float above the page: the mobile drawer, the audio mini-player, popovers and toasts.
- The emerald verse band may carry the pattern at ≤10% opacity; it is a texture, not a gradient wash.

## Shapes

| Token | Value | Use |
|---|---|---|
| `{rounded.sm}` | 8px | Inputs, small chips |
| `{rounded.md}` | 12px | Buttons, list rows |
| `{rounded.lg}` | 16px | Cards, panels |
| `{rounded.xl}` | 24px | The verse band, the drawer |
| `{rounded.full}` | 999px | Pills, counters, the hijri-date chip |

Radii do not mix inside one component: a card is `{rounded.lg}` and its inner rows are square with hairline separators.

## Components

### Buttons
- **`button-primary`** — emerald fill, paper text, `{rounded.md}`, 44px tall on phones, 16px/600 label. One per screen.
- **`button-secondary`** — transparent on canvas, 1px `{colors.hairline-strong}` border, ink label. The quiet partner to the primary.
- **`button-ghost`** — text only, ink-muted, underline on hover. Used for "the third option".
- **`button-icon`** — 44×44 hit area, 20px icon, no fill until hover (`{colors.surface-muted}`).

### Cards
White surface, 1px `{colors.hairline}`, `{rounded.lg}`, padding 20px (24px from `md`). A card holds one idea: an icon or eyebrow, a `{typography.title}`, a `{typography.body-sm}` description, and at most one action. No gradient fills, no colored icon tiles, no shadow.

### Rows & lists
Hairline-separated rows, 44px minimum height, `{typography.body-sm}` label on the right, a 16px chevron or count on the left. The row is the default way to list destinations on phones.

### Inputs
`{colors.surface}` fill, 1px `{colors.hairline}`, `{rounded.sm}`, 44px tall, `{typography.body}` text. Focus moves the border to `{colors.primary}` and shows the ring. Labels sit above the field, right-aligned, `{typography.caption}` in ink-muted.

### Scripture blocks
Amiri, `{typography.quran}` on the verse band and `{typography.quran-sm}` inside cards, centred or justified per context, with the ornament brackets kept as they are. A scripture block is never truncated with an ellipsis in a primary reading surface; it may clamp only in a search-result preview.

### Navigation
Header on canvas with a 1px hairline under it. On phones: brand on the right, one 44px menu trigger on the left edge of the header. The drawer is a 320px paper panel from the left edge with hairline-separated 44px rows, a focus trap, Escape to close and a backdrop.

## Motion

Motion exists to explain a change of state, never to decorate a page load.

- **Durations:** 150ms for a hover or a press, 220ms for a panel or a drawer, 320ms for a route-level reveal. Nothing longer.
- **Easing:** `cubic-bezier(0.4, 0, 0.2, 1)` for entrances and exits; no bounce, no spring on content.
- **What moves:** the drawer (slide from the left edge), the ayah sheet (slide up), a toast (fade + 8px), the arrow inside a link on hover (4px), a card border color.
- **What does not move:** text on first paint, sections on scroll beyond a single 12px fade-up, the header, anything that would delay reading.
- **Reduced motion:** every transition collapses to 0ms when `prefers-reduced-motion: reduce` is set, using the project's own `prefersReducedMotion()` helper in `src/lib/motion.ts`. Durations, distances and easings come from that file; do not hardcode new ones.

## Accessibility

- 44×44px minimum for every interactive target (the site's existing standard).
- Body text at 4.5:1 or better; `{colors.ink-muted}` on `{colors.canvas}` is the lightest allowed for prose.
- Focus is always visible: 2px `{colors.primary}` ring with a 2px offset. Never `outline: none` without a replacement.
- Every icon-only control carries an Arabic `aria-label`; state changes are announced through `aria-pressed` / `role="status"`.
- Arabic text is never letter-spaced and never below 13px; scripture never below 20px.
- Reduced motion is honoured everywhere, including the drawer and the ayah sheet.

## Do's and Don'ts

### Do
- Keep the page on `{colors.canvas}` and separate sections with air and hairline rules.
- Use one emerald action per screen and let gold mark, not fill.
- Set scripture in Amiri with 2.0+ line height; set prose in Cairo at 1.85.
- Author RTL first and check the mirrored result at 390px before calling it done.
- Reach for a row before a card, and a card before a panel.

### Don't
- Don't put a gradient on an icon tile, a card or a section background.
- Don't use more than one shadowed, floating surface at a time.
- Don't nest a card inside a card, or a border inside a bordered panel.
- Don't use Fustat for buttons or labels, or Cairo for scripture.
- Don't truncate scripture, and don't set Arabic below 13px.
- Don't animate anything the user did not trigger.

## Agent Prompt Guide

Quick reference for building a new page:

- Canvas `#fbf6ef` · surface `#ffffff` · hairline `#e6ddcd` · ink `#1a212d` · ink-muted `#4f5869`
- Action `#2d6c51` (one per screen) · marker gold `#d4af35` (rules only) · gold text `#755f15`
- Headline Fustat 44/700 · section Fustat 24/700 · prose Cairo 16/400 at 1.85 · scripture Amiri 26/400 at 2.1
- Section rhythm 64px (phone) / 96px (desktop), container 1100px, gutter 20–32px
- Every target 44px, focus ring 2px emerald, RTL first

Prompt: "Build the page on the NoorElEman design system: warm paper canvas, hairline rules, one emerald action, Amiri for scripture and Cairo for prose, RTL first, 44px targets, no gradients on cards and no shadows on content."
