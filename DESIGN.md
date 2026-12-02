---
name: ip762 Mods — Obsidian & Torchlight
description: Deep obsidian and deepslate surfaces, warm chalk typography, 1px slate rules, and torchlight amber strictly for primary actions and active states.
colors:
  bg: "#0D0F10"
  bg-elevated: "#14171A"
  bg-panel: "#1A1E22"
  ink: "#F2F0EA"
  ink-secondary: "#A6A39B"
  border: "#262B30"
  border-strong: "#394048"
  accent: "#E09F3E"
  accent-hover: "#EDB257"
  on-accent: "#0D0F10"
  status-ok: "#6DD19C"
  selection: "#3D2E16"
typography:
  display:
    fontFamily: '"Space Grotesk", -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif'
    fontWeight: 600
    lineHeight: 1.04
    letterSpacing: "-0.03em"
  body:
    fontFamily: '"IBM Plex Sans", -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif'
    fontSize: "16px"
    fontWeight: 400
    lineHeight: 1.55
  mono:
    fontFamily: '"JetBrains Mono", ui-monospace, SFMono-Regular, Menlo, Consolas, monospace'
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
    2xl: "2rem"
    3xl: "2.75rem"
    display: "clamp(2.5rem, 5.2vw, 4.25rem)"
spacing:
  unit: "8px"
  gutter: "24px"
  section-y: "clamp(4rem, 7vw, 6rem)"
  max-width: "1240px"
rounded:
  xs: "3px"
  sm: "6px"
  md: "8px"
components:
  button-primary:
    backgroundColor: "{colors.accent}"
    textColor: "{colors.on-accent}"
    rounded: "{rounded.xs}"
    height: "44px"
  button-secondary:
    backgroundColor: "transparent"
    textColor: "{colors.ink}"
    borderColor: "{colors.border-strong}"
    rounded: "{rounded.xs}"
    height: "44px"
  panel:
    backgroundColor: "{colors.bg-panel}"
    borderColor: "{colors.border}"
    rounded: "{rounded.sm}"
---

# DESIGN.md — ip762 Mods

## Visual World & Rationale
**Obsidian & Torchlight** — a dark, architectural Minecraft mod studio surface grounded in the materials of the game (obsidian `#0D0F10`, basalt `#14171A`, deepslate `#1A1E22`, warm chalk `#F2F0EA`, and torchlight amber `#E09F3E`) without ever slipping into generic AI neon, purple gradients, or blurry glassmorphism.

## Color Roles & Contrast
- **Obsidian Canvas (`#0D0F10`):** Primary background — crisp, deep, low-glare for desktop gaming setups.
- **Basalt Band (`#14171A`):** Alternating section background separating Downloads and Install sections cleanly.
- **Deepslate Panel (`#1A1E22`):** Structured containers for the compatibility matrix, mod spreads, code paths, and table surfaces.
- **Warm Chalk (`#F2F0EA`) & Weathered Stone (`#A6A39B`):** High-contrast warm-neutral text (never sterile pure `#FFFFFF` or muddy cool gray).
- **Torchlight Amber (`#E09F3E`, hover `#EDB257`):** Primary CTA buttons, active tabs, and focus outlines. Dark obsidian text (`#0D0F10`) on amber delivers >8.5:1 AAA contrast.
- **Emerald Support (`#6DD19C`):** Reserved strictly for verified target support indicators in the compatibility matrix.

## Typography
- **Display & Headings (`Space Grotesk`):** Architectural, bold geometric display with tight `-0.03em` tracking.
- **Body (`IBM Plex Sans`):** High-legibility technical prose capped at `64ch`. Never `Inter`.
- **Technical Data (`JetBrains Mono`):** Minecraft versions (`1.21.5`), mod loader names, `.minecraft/mods` paths, Java requirements, and SHA-256 hashes with `font-variant-numeric: tabular-nums`.

## Layout & Anti-Slop Rules
- **Single `.container` edge (`1240px`)** across header, hero, mod spreads, ledger, install guide, and footer.
- **Zero kickers/eyebrows** above headings. Headings stand on their own.
- **Zero neon glows, purple gradients, glassmorphism, or fake download counters.**
- **Themed browser chrome:** `::selection`, `caret-color`, `:focus-visible`, custom dark scrollbars, and `text-underline-offset: 4px`.
