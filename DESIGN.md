---
name: PI-BOOM
description: Clean native Android Material 3 companion browser and manual bookmarklet dock for ponyisland.net
colors:
  ocean-primary: "#1a56db"
  ocean-container: "#dbeafe"
  forest-primary: "#1b6b4f"
  amber-primary: "#b45309"
  berry-primary: "#8b2e6b"
  teal-primary: "#0f766e"
  light-surface: "#ffffff"
  light-surface-container: "#f3f4f6"
  light-ink: "#111827"
  light-outline-variant: "#e5e7eb"
  dark-surface: "#111318"
  dark-surface-container: "#1c2028"
  dark-ink: "#e5e7eb"
  dark-outline-variant: "#2f3542"
  error-light: "#dc2626"
  error-dark: "#f87171"
typography:
  title-medium:
    fontFamily: "Roboto, sans-serif"
    fontSize: "16sp"
    fontWeight: 600
    lineHeight: 1.375
  body-medium:
    fontFamily: "Roboto, sans-serif"
    fontSize: "13.5sp"
    fontWeight: 400
    lineHeight: 1.48
  label-small:
    fontFamily: "Roboto, sans-serif"
    fontSize: "10.5sp"
    fontWeight: 500
    lineHeight: 1.24
rounded:
  badge: "8dp"
  slot: "12dp"
  pill: "18dp"
  drawer: "20dp"
spacing:
  tight: "6dp"
  dock-pad: "8dp"
  section: "16dp"
components:
  bookmarklet-slot:
    backgroundColor: "{colors.light-surface}"
    textColor: "{colors.light-ink}"
    rounded: "{rounded.slot}"
    height: "62dp"
    padding: "5dp 4dp"
  top-url-pill:
    backgroundColor: "{colors.light-surface}"
    textColor: "{colors.light-ink}"
    rounded: "{rounded.pill}"
    height: "38dp"
    padding: "0dp 12dp"
---

# Design System: PI-BOOM

## Overview
**Creative North Star: "Quiet Native Companion"**

PI-BOOM embraces the cleanest native Android Material Design 3 canon at the craft bar of Chrome for Android, Hermit, and Google's own Material 3 utilities. PonyIsland owns the canvas; app chrome stays calm, predictable, and thumb-reachable so players spend zero attention fighting the browser.

Light Mode pairs naturally with PonyIsland's native light web pages, while Dark Mode is a first-class dark tonal scheme with user-selectable accent color (Android 12+ Material You Dynamic Color plus five static presets down to Android 9 / API 28) and an optional page-background darkening filter that preserves pony artwork colors.

**Key Characteristics:**
- Native Material 3 color roles, Roboto type scale in `sp`, and standard Android components throughout.
- Full-bleed WebView framed by a 54dp top bar and a compact 1-row × 5-slot bottom bookmarklet dock.
- Per-bookmarklet tinted icon badges kept inside clean 30dp containers so five buttons side-by-side scan instantaneously.
- Edge-to-edge Window Insets and bounded gesture exclusion so swipe Quicklinks never clash with Android System Back.

## Colors
Material 3 semantic color roles drive Light and Dark themes automatically, with user-chosen accent presets and Dynamic Color on Android 12+.

### Primary
- **Ocean Primary** (`#1a56db`, container `#dbeafe`): Default Android Material 3 action ink for active row chips, active bookmarklet rings, and primary controls (fallback for Dynamic Color on Android 9–11).
- **Selectable User Accents:** Forest Green (`#1b6b4f`), Warm Amber (`#b45309`), Berry Plum (`#8b2e6b`), and Teal Slate (`#0f766e`), each paired with a full Dark Mode role pair.

### Neutral
- **Light Surface & Container** (`#ffffff` / `#f3f4f6`, ink `#111827`, hairline `#e5e7eb`): Crisp daylight framing around PonyIsland's native light pages.
- **Dark Surface & Container** (`#111318` / `#1c2028`, ink `#e5e7eb`, hairline `#2f3542`): Glare-free evening shell with optional CSS page-background dimming.

### Named Rules
**The Badge Quarantine Rule.** Chrome stays strictly in Material 3 neutral and theme roles; user-chosen bookmarklet hues (Blue, Emerald, Amber, Rose, Violet, Teal, Coral, Slate) live solely inside each 30dp icon badge so five neighbors stay scannable without visual noise.

## Typography
**System UI Face:** Android Roboto (`FontFamily.SansSerif`) scaled exclusively in `sp` so system font-size preferences work reliably; monospace is reserved strictly for JavaScript bookmarklet code inputs and previews.

### Hierarchy
- **Title Medium** (600, `16sp`, line-height `22sp`): Sheet headers, row card titles, top-bar section headers.
- **Body Medium** (400, `13.5sp`, line-height `20sp`): URL pill display, account lists, settings descriptions.
- **Label Small** (500, `10.5sp`, line-height `13sp`): Single-line ellipsized bookmarklet slot captions and compact status badges.

## Layout
Edge-to-edge portrait-first phone layout (`390dp` baseline) respecting `statusBarsPadding`, `navigationBarsPadding`, and `adjustResize` IME insets. Every interactive control meets or exceeds `48×48 dp` touch targets (`62dp` tall equal-width 5-column bookmarklet slots with `6dp` gaps).

## Elevation & Depth
Tonal surface layering (`surface` vs `surfaceContainer` vs `surfaceContainerHigh`) paired with crisp `1dp` `outlineVariant` borders separates browser chrome from the WebView; only floating overlays (Quicklinks drawer and edge swipe handle) add subtle `3–8dp` elevation.

## Shapes
Consistent Material 3 geometry: `8dp` icon badges, `12dp` bookmarklet slots and cards, `18dp` top bar URL pill, and `20dp` leading corners on the Quicklinks side drawer.

## Components
- **Bookmarklet Slot (`BookmarkletSlotButton`):** Equal-width `1/5` column cell (`62dp` height, `12dp` radius, `1dp` outlineVariant border) holding a `30dp` tinted icon or 1–2 char/emoji badge above a single-line caption; active execution animates border to `1.5dp` primary (`180ms`), long-press opens editor.
- **Bookmarklet Dock (`BookmarkletDock`):** Persistent `surfaceContainer` bottom dock combining horizontally scrollable `FilterChip` row tabs, `+ Import`, and a swipeable 5-slot row (or inline empty-state CTA).
- **Quicklinks Swipe Handle & Drawer (`QuicklinksEdgeSwipeHandle`, `QuicklinksDrawerOverlay`):** `24×72dp` right-edge handle with `systemGestureExclusionRects` opening a `292dp` Material 3 side panel with editable PI shortcuts and "Aktuelle Seite als Home".
- **Bookmarklet Importer Sheet (`BookmarkletImporterSheet`):** `ModalBottomSheet` featuring a live `BookmarkletSlotButton` preview, clipboard paste, automatic `javascript:`/URL-decode cleanup, syntax balance warning, 18 curated icons + optional emoji/text badge, 8 badge colors, and row selector.

## Do's and Don'ts
### Do:
- **Do** keep all `ponyisland.net` navigation inside the WebView and route every external link to Android's default browser.
- **Do** use Material 3 color roles and `sp` units so Light Mode, Dark Mode, Dynamic Color, and `1.3×` font scale remain legible.
- **Do** execute bookmarklets strictly on explicit user tap with immediate visual confirmation and Snackbar error reporting.

### Don't:
- **Don't** add automated timers, loops, or background gameplay actions that could violate PonyIsland's Terms of Service.
- **Don't** hijack Android's outer-edge System Back gesture for the Quicklinks drawer; keep gesture exclusion bounded to the handle.
- **Don't** hardcode raw light-only colors on chrome surfaces or invert PonyIsland `<img>`/`<canvas>` artwork in dark mode.
