---
version: 1
slug: "app-src-main-java-com-sicdub-piboom-ui"
primary_target: "app/src/main/java/com/sicdub/piboom/ui"
related_targets: []
---

# Surface Brief: PI-BOOM Android Core Flow

- **Target:** `app/src/main/java/com/sicdub/piboom/ui/`
- **Mode:** `operate`
- **Platform:** `android` (Kotlin, Jetpack Compose, Material 3, minSdk 28 / Android 9)
- **Audience & Job:** PonyIsland (`ponyisland.net`) community players on Android phones needing fast cached/preloaded browsing, secure multi-account switching, swipe-accessible PI quicklinks, and one-tap manual execution of user-imported bookmarklets in configurable 5-button rows.
- **Proof & Constraints:** Strict ToS compliance (user-triggered bookmarklets only, zero botting), single-site `ponyisland.net` WebView (external links open in OS default browser), Apache-2.0 open-source, 48x48 dp touch targets, edge-to-edge insets, predictive Back preserved, Light + Dark Mode + user theme color (Dynamic Color on Android 12+ with selectable static palettes for Android 9+) + optional PI page dark-background toggle.

## Direction contract

- **THESIS:** PonyIsland owns the full viewport while a quiet, native Material 3 shell puts a configurable 5-slot bookmarklet dock, edge-swipe quicklinks, and multi-account switching under one thumb — refusing cluttered general-browser chrome and automated bot overlays.
- **OWN-WORLD:** Native Android Material Design 3 canon at Chrome/Hermit/Google-apps craft level: Material 3 tonal surfaces, user-selectable theme color (with Android 12+ Dynamic Color support), first-class Light and Dark schemes plus an optional PI WebView dark-background filter, standard Roboto type scale in `sp`, crisp 1dp structural dividers, and per-bookmarklet tinted icon badges inside uniform 5-column cells.
- **STORY:** Players open PI-BOOM directly onto their chosen PonyIsland Home page, see fast cached loading and their active account in the compact top bar, swipe from the dedicated quicklinks handle to jump between PI sections, tap any of 5 clearly iconed bookmarklets at the bottom (swiping or tapping chips to change rows), and paste new bookmarklets with name, icon/color, and row placement in seconds.
- **FIRST VIEWPORT:** Edge-to-edge phone layout (`390x844` baseline): compact Material 3 top app bar (Quicklinks trigger, current `ponyisland.net` path & active account chip, reload/home/settings), full-bleed PonyIsland WebView with linear progress bar and a non-conflicting right-edge Quicklinks swipe handle, and a docked bottom bar holding row selector chips + `+ Import` above one fixed 5-column equal-width bookmarklet row (`48dp+` targets).
- **FORM:** Material Design 3 Canon ("The usual"), standing exit chosen intentionally with user steer (user-theme-color dark mode + optional PI page background adaptation) and reference craft bar (Chrome for Android, Hermit, Google Material 3 apps); chosen sketch `.impeccable/mocks/decision/canon-r1.html`; `seed:f88709dfc92c91d2`.
- **FINISH:** "unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance"
