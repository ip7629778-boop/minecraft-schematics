---
name: ip762 Studio — Editorial Studio Print
description: Archival bone paper, carbon print ink, 1px hairline drafting rules, and industrial vermilion reserved strictly for live interaction and active states.
colors:
  paper: "#F5F2EB"
  paper-raised: "#FAF8F3"
  paper-surface: "#ECE7DC"
  ink: "#161616"
  ink-secondary: "#524E46"
  rule: "#D8D2C5"
  rule-strong: "#B9B1A0"
  accent: "#B83514"
  accent-hover: "#96290E"
  on-accent: "#F5F2EB"
  selection: "#EBD2C7"
typography:
  display:
    fontFamily: '"Instrument Serif", Georgia, "Times New Roman", serif'
    fontWeight: 400
    lineHeight: 1.04
    letterSpacing: "-0.025em"
  body:
    fontFamily: '"Space Grotesk", -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif'
    fontSize: "16px"
    fontWeight: 400
    lineHeight: 1.55
  mono:
    fontFamily: '"IBM Plex Mono", ui-monospace, SFMono-Regular, Menlo, Consolas, monospace'
    fontSize: "13px"
    fontWeight: 400
    lineHeight: 1.45
  scale:
    xs: "0.75rem"
    sm: "0.875rem"
    base: "1rem"
    md: "1.125rem"
    lg: "1.25rem"
    xl: "1.5rem"
    2xl: "1.75rem"
    3xl: "2.25rem"
    4xl: "3rem"
    display: "clamp(2.75rem, 5.6vw, 4.75rem)"
spacing:
  unit: "8px"
  gutter: "24px"
  section-y: "clamp(4.5rem, 8vw, 7rem)"
  max-width: "1280px"
rounded:
  none: "0px"
  xs: "2px"
  sm: "4px"
components:
  button-primary:
    backgroundColor: "{colors.ink}"
    textColor: "{colors.paper}"
    rounded: "{rounded.xs}"
    height: "44px"
  button-accent:
    backgroundColor: "{colors.accent}"
    textColor: "{colors.on-accent}"
    rounded: "{rounded.xs}"
    height: "44px"
  button-secondary:
    backgroundColor: "transparent"
    textColor: "{colors.ink}"
    borderColor: "{colors.rule-strong}"
    rounded: "{rounded.xs}"
    height: "44px"
  plate:
    backgroundColor: "{colors.paper-raised}"
    borderColor: "{colors.rule}"
    rounded: "{rounded.none}"
---

# DESIGN.md — ip762 Studio

## Visual World & Rationale
**Editorial Studio Print** — rooted in Swiss print monographs, Teenage Engineering technical manuals, and Panic software craft. The site behaves like a physical drafting sheet and studio specimen book rather than a SaaS landing page.

## Color Roles & Contrast
- **Canvas (`#F5F2EB`):** Warm archival bone paper — comfortable in daylight and long reading sessions, never harsh `#FFFFFF`.
- **Drafting Surface (`#ECE7DC`):** Secondary paper band for alternating studio plates, table headers, and instrument docks.
- **Raised Plate (`#FAF8F3`):** Crisp bright-bone surface for interactive canvas plates so carbon ink and vermilion marks read with high precision.
- **Carbon Ink (`#161616`):** Primary typography, active borders, and primary buttons.
- **Warm Graphite (`#524E46`):** Secondary prose, table metadata, and instrument readouts. Always warm-tinted from the paper, never cool gray.
- **Hairline Rules (`#D8D2C5` / `#B9B1A0`):** 1px architectural grid dividers separating columns, bands, and ledger rows instead of drop-shadow boxes.
- **Industrial Vermilion (`#B83514`, hover `#96290E`):** Sole chromatic accent. Reserved strictly for live recording/growth states, active focus indicators, and key tactile interactions. Passes WCAG AA (`>= 4.5:1`) across every paper surface (`#F5F2EB`, `#FAF8F3`, `#ECE7DC`) and behind `#F5F2EB` button text.

## Typography
- **Display (`Instrument Serif`):** Large editorial headlines (`clamp(2.75rem, 6vw, 5.25rem)`), regular weight, tight leading (`1.04`), subtle negative tracking (`-0.025em`). No fake bolding, no gradient fill.
- **Structure & Body (`Space Grotesk`):** Navigation, section prose, buttons, and descriptions. Measure capped at `62ch–70ch`. Never `Inter`.
- **Technical Data (`IBM Plex Mono`):** Used strictly for real measurements, timestamps, loop counters, Minecraft versions, and loader tags with `font-variant-numeric: tabular-nums`. Never used as decorative "techy" body copy.

## Layout & Spacing
- **Equal content edges:** Every band aligns to one `.container` (`max-width: 1280px`, `padding-inline: clamp(1.25rem, 4vw, 3rem)`).
- **One focus per viewport:** Hero occupies the opening screen with the studio statement and live harmonic drafting grid; each browser lab instrument and the mod ledger sit in clearly separated architectural bands bounded by `1px` rules.
- **Zero nested boxes:** Drafting plates sit directly on the paper grid via `1px solid var(--rule)`. No cards-inside-cards, no decorative rounded-square icon wrappers.

## Motion & Browser Surfaces
- **Restrained motion:** One crisp hero entrance on load; subtle `1px` press/step feedback on buttons and links; continuous canvas instruments always provide an explicit **Pause / Resume** control and honor `prefers-reduced-motion`.
- **Themed browser chrome:** Custom `::selection` (vermilion wash with carbon ink), `caret-color`, `:focus-visible` `2px solid #B83514` outline with `2px` offset, custom hairline scrollbars, and `text-underline-offset: 4px`.

## Hard Bans
- No dark-mode neon gradients, violet/purple accents, glassmorphism, or blurry colored glow shadows.
- No kickers or eyebrows above headings. Let every heading speak on its own.
- No decorative section numbers (`01 / 02 / 03`) where sequence adds no meaning.
- No emoji or raw Unicode glyphs standing in for icons.
- No fake download counters, invented testimonials, or placeholder marketing metrics.
