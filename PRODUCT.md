# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Stack

delegated: Native Android (Kotlin, Jetpack Compose, Material 3, Android WebView), distributed as sideloadable APKs via GitHub Releases / Discord — accepted as the plain native default for an Android-only community app requiring deep WebView control, local asset caching/preloading, and Android Credential Manager / Keystore integration.

## Users

- **Primary users:** PonyIsland (`ponyisland.net`) players on Android devices who know each other personally or through Discord communities (no commercial or legal relationship).
- **Situation & job:** Playing PonyIsland on mobile — including work, mini-games, questing, stable management, and householding — where current Android browsers no longer support running JavaScript bookmarklets reliably and international connections suffer from slow page and image loading.

## Product Purpose

- **What it does:** A dedicated single-site Android browser that opens `ponyisland.net` automatically, securely stores and switches between one or more PonyIsland accounts, aggressively caches and preloads images and links for fast international play, and provides a native Bookmarklet Enabler plus swipe-accessible quicklinks.
- **Why it exists:** To let Android players participate fully in PonyIsland community workflows (questing, games, householding) that rely on user-triggered bookmarklets, without violating PonyIsland's Terms of Service.
- **What success means:** A player on Android can open the app, stay logged in (or switch between main and sub-accounts cleanly), navigate PI with minimal wait time even on international connections, and trigger their imported bookmarklets with a single tap.

## Positioning

A single-purpose, ToS-respecting, Apache-2.0 open-source Android companion browser built specifically for PonyIsland's bookmarklet-driven workflows and heavy image/link latency — rather than a general-purpose browser or an automated bot.

## Operating Context

- **Core daily loop:**
  1. Launch the app -> `ponyisland.net` loads automatically with cached/preloaded images and links.
  2. Switch or log into a main or sub-account via secure local/system credential storage when needed.
  3. Swipe from the screen edge to open the customizable Quicklinks bar and jump directly to key PI destinations (e.g., Stable, Forum, Quests).
  4. Tap bookmarklets in the bottom bar (5 icon buttons side-by-side per row) to execute user-chosen helper scripts on the current page; swipe or toggle between configured bookmarklet rows for different tasks (e.g., questing, householding, games).
  5. Open Settings / Bookmarklet Manager to paste new bookmarklets as text, name them, assign an icon/symbol, inspect their save date and code, and organize them into rows.
- **Distribution:** Direct APK downloads shared via GitHub Releases (`https://github.com/sicdub/p-i-boom`) and Discord.

## Capabilities and Constraints

- **Confirmed capabilities:**
  - Single-site browser exclusively locked to `ponyisland.net` (opens configurable Home page on launch, defaulting to `https://ponyisland.net/`).
  - External links outside `ponyisland.net` open in the Android OS default browser rather than inside the app.
  - Minimum supported Android version: **Android 9 (API 28)** so older community devices remain supported.
  - Settings cover: Dark / Light / System theme + user theme color (and optional PI dark-page toggle), Bookmarklet Settings (rows, order, import, icon assignment), "Set Home" (saves the currently displayed `ponyisland.net` page as startup Home, with reset to PI Home), Quicklinks editor, and Credentials management (add, switch, delete saved accounts).
  - Secure multi-account credential storage (Main + Sub-Accounts) using Android Credential Manager / Android Keystore with convenient account switching.
  - Performant image and link caching plus preloading optimized for international users with higher latency.
  - Bookmarklet Enabler: text-based bookmarklet import; each bookmarklet is stored with user-assigned **name**, **date saved**, **JavaScript code**, **icon/symbol** (curated icon library plus optional emoji/short text label and per-bookmarklet color badge), and **row assignment**.
  - Typical scale: ~10–30 bookmarklets organized across 2–6 rows.
  - Bottom bookmarklet bar displaying **5 bookmarklets side-by-side** in 1 visible row at a time, with swipe/switcher navigation across user-configured rows.
  - Settings screen to configure which bookmarklets belong to which row and their order.
  - Swipe-revealed Quicklinks bar with customizable PonyIsland shortcuts (e.g., Stable, Forum, Quests).
  - User-selectable theme color / Material You Dynamic Color with first-class Light and Dark Mode support, plus an optional toggle to adapt `ponyisland.net`'s native light page background when Dark Mode is enabled.
- **Hard constraints:**
  - **Strict ToS compliance / no botting:** Bookmarklets and actions must only execute on explicit user tap — never autonomous background automation, scraping bots, or unattended gameplay loops.
  - **Open-source license:** Apache License 2.0 (free to use, copy, modify, and redistribute).
  - **Single-site scope:** Only `ponyisland.net` is browsed inside the app.
- **Open / undecided decisions:**
  - Exact default set of PonyIsland Quicklink URLs to pre-populate on first launch (editable by the user; defaults to be refined against live `ponyisland.net` routes).
  - Whether bookmarklet collections can also be exported/shared as text/JSON bundles between Discord friends (nice-to-have, not yet decided).

## Brand Commitments

- **Working name:** Pony Island Bookmarklet Enabler (`p-i-boom`).
- **License & ethos:** Free, community-built, open-source under Apache-2.0 (`https://github.com/sicdub/p-i-boom`).
- **No commercial framing:** Built by and for friends/community members, no accounts/telemetry/monetization.
- **Visual direction preference (standing):** Cleanest native Android Material 3 standard executed at full craft alongside Chrome for Android, Hermit (Lite Apps Browser), and Google Material 3 apps (e.g., Google Keep / Pixel Settings) — supporting Dynamic Color / user-chosen theme color, Light Mode (matching PonyIsland's native light appearance), Dark Mode, and optional PonyIsland page background adaptation when Dark Mode is enabled.

## Evidence on Hand

- Repository initialized at `D:\code\p-i-boom` with Apache 2.0 `LICENSE`, `.gitignore`, and Impeccable skill configuration.
- No existing Android source code, sample bookmarklet scripts, custom icon packs, or verified PonyIsland URL lists are in the repository yet (do not fabricate sample bookmarklets as "official" or invent user quotes/benchmarks).

## Product Principles

1. **User-triggered only, never a bot:** Every bookmarklet runs strictly on explicit player action; respect PonyIsland's Terms of Service in every feature and caching strategy.
2. **Playfield first, chrome on demand:** PonyIsland is the main canvas; keep the bottom bookmarklet bar compact (1 row of 5) and tuck Quicklinks behind an effortless edge swipe.
3. **Speed for international players:** Prioritize aggressive, safe caching and smart preloading of PonyIsland images and links so every tap feels immediate despite distance to the server.
4. **Zero-friction multi-account & bookmarklet organization:** Switching accounts, pasting a new bookmarklet from Discord, assigning a recognizable icon, and grouping 5-button rows by task should take seconds.
5. **Community-owned & transparent:** Open-source under Apache-2.0, local-only credential storage via Android security primitives, no hidden tracking or bloat.

## Accessibility & Inclusion

- Must support international users on slower or higher-latency mobile connections.
- Bottom bar with 5 bookmarklets side-by-side on compact Android phone screens must still respect comfortable touch ergonomics (48×48 dp targets, clear icon differentiation, legible labels/tooltips) and avoid clashing with Android's system navigation gestures (predictive Back / edge swipe).
