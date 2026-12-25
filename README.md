# PI-BOOM — Pony Island Bookmarklet Enabler

Open-source native Android companion browser exclusively for **[ponyisland.net](https://ponyisland.net/)**, built for community players who want fast international image/asset loading and reliable one-tap manual bookmarklet execution on Android.

## Core Features

- **Single-site `ponyisland.net` Browser:** Automatically opens your configured PonyIsland Home page (`https://ponyisland.net/` by default, changeable via **Settings → Set Home**). External links open in Android's default browser.
- **Bookmarklet Enabler (5-Slot Dock + Configurable Rows):**
  - Import bookmarklets by pasting text (`javascript:...`, URL-encoded, or raw JS).
  - Saved with user-defined **name**, **save date**, **JavaScript code**, **icon / emoji / short badge**, and **badge color**.
  - Bottom dock displays **5 bookmarklets side-by-side** per row; swipe across the dock or tap row chips to switch between configured rows.
  - **Strict ToS compliance:** Bookmarklets run **only on explicit user tap** — no botting, no background automation.
- **Swipe-Accessible Quicklinks:** Drag the side handle (or tap the menu icon) to jump to editable PonyIsland destinations (`Home`, `Stable`, `Quests`, `Forum`, `Mail`, `Market`, or custom PI URLs).
- **International Performance Caching & Preloading:** Disk-backed OkHttp asset cache (120 MB) for static PonyIsland images/CSS/JS plus read-only background image preloading.
- **Secure Multi-Account Credentials:** Main and Sub-Accounts encrypted locally with Android Keystore (`AES-256-GCM`) plus Android Credential Manager integration.
- **Material Design 3 Theme:** System / Light / Dark Mode, user-selectable theme color (Material You Dynamic Color on Android 12+ and static palettes down to Android 9 / API 28), plus an optional PI dark-background adaptation toggle.

## Install on Android (via GitHub Releases)

1. Open [GitHub Releases](https://github.com/sicdub/p-i-boom/releases/latest) on your Android phone (Android 9 / API 28+).
2. Tap **`PI-BOOM-latest.apk`** (or the versioned `.apk` asset) to download it.
3. Open the downloaded file and allow *"Install unknown apps"* for your browser once when prompted.

## Requirements & Build

- **Min SDK:** Android 9 (API 28)
- **Target / Compile SDK:** Android 15 (API 35)
- **JDK:** 17

```bash
./gradlew testDebugUnitTest assembleDebug
```

Every push to `main` automatically runs unit tests, builds the APK via GitHub Actions, and publishes it to the `latest` GitHub Release. Pushing a version tag (e.g. `v0.1.0`) publishes a permanent versioned release.

## License

Licensed under the [Apache License, Version 2.0](LICENSE).
