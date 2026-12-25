# PonyIsland (`ponyisland.net`) Technical & Bookmarklet Reference

This document captures verified URLs, DOM patterns, game mechanics, and bookmarklet conventions for `ponyisland.net` to serve as shared context for PI-BOOM features and future user-triggered bookmarklets.

> **ToS Note:** All bookmarklets and PI-BOOM features must remain strictly user-triggered (manual tap). Never add unattended loops, background bots, or automated gameplay scripts.

---

## 1. Verified App & Navigation URLs

Confirmed directly against live `ponyisland.net`:

| Section | URL |
|---|---|
| Home / Welcome | `https://ponyisland.net/#!/?src=main&sub=welcome` |
| User / Presentation | `https://ponyisland.net/#!/?src=user&sub=presentation` |
| Stable | `https://ponyisland.net/#!/?src=ponies&sub=stables` |
| Newborns | `https://ponyisland.net/#!/?src=main&sub=newborns` |
| Messages (DMs) | `https://ponyisland.net/#!/?src=contact&sub=messages` |
| Notifications | `https://ponyisland.net/#!/?src=contact&sub=notifications` |
| Contests | `https://ponyisland.net/#!/?src=contests&sub=contests` |
| Forums | `https://ponyisland.net/#!/?src=community&sub=forums` |
| Market (Items) | `https://ponyisland.net/#!/?src=store&sub=items` |
| Pony Market | `https://ponyisland.net/#!/?src=store&sub=pony_market` |
| Auctions | `https://ponyisland.net/#!/?src=auctions&sub=auctions` |
| Search Ponies | `https://ponyisland.net/#!/?src=search&sub=ponies` |
| Trading Overview | `https://ponyisland.net/#!/?src=trading&sub=overview` |

---

## 1b. SPA Shell Architecture & Header Selectors (Verified from Live HTML)

PonyIsland (`IO|HAZE` UI engine) is a **hash-routed Single-Page App (SPA)** running jQuery `3.6.0`, jQuery UI `1.12.1`, `jquery.ui-render.min.js`, and `jquery.pi.js`:
- Initial HTML only contains `<header class="logged_in">`, an empty `<div id="content"><div id="src"><div id="src_empty"></div></div></div>`, and `<footer id="footer">`.
- Route views (e.g., pony profiles, stables, pony market) are loaded dynamically via AJAX into `#src` (so browser "View Source" only shows the empty shell; live DOM inspection of `#src` is required).
- **Unread Counters in `<nav id="main">`:** Every top nav item has a `<span class="counter"></span>` sibling right before its link:
  - Unread Messages / Contact counter: `header #main-nav .contact .counter`
  - Notifications indicator: `#acc-notifications a[href*="src=contact&sub=notifications"]`
- **Account Header & Balance:**
  - Balance: `#acc-balance .bp` and `#acc-balance .pg`
  - Built-in Account/Sub Picker: `#acc-picker` toggles `#acc-overview` (loads subs via `ui_action_secLoad('global', 'header', 'picker')`)
- **Theme Colorizer Stylesheet:** `<link id="theme_colorize" rel="stylesheet" href="/colorize.php?..." />`
- **Static & Media Asset Prefixes:** `//ponyisland.net/static/...` (CSS, JS, avatars) and `//ponyisland.net/img/...` (user & pony images).

*(Unverified route to confirm on live PI: `Quests` — currently placeholder `#!/?src=quests`.)*

---

## 2. Pony Image URLs & Parameters

- Pony profile images appear on `img.pny` with URLs matching `/pony/([0-9]+)\?` (or `/img/pony/<ID>?modified=<Timestamp>&size=400`).
- **Image state query parameters** (commonly used in preview bookmarklets):
  - `&state=a` — forces adult appearance preview.
  - `&state=baby` — forces baby appearance preview.
  - `size=400` — full-size pony preview.

---

## 3. Verified Pony Profile DOM & jQuery Patterns

Verified directly from live rendered `#main_content` HTML on a PonyIsland pony profile (jQuery `3.6.0` `$` is globally available):

### Profile Sections (`#profile`, `#pony`, `#overview`)
- **Pony ID:**
  ```js
  $('#overview .attr:contains("PonyID") + .value').text().trim()
  // or from portrait image:
  $('img.pny').attr('src')?.match(/pony\/([0-9]+)\?/)?.[1]
  ```
- **Birthdate & Relative Age (Adult Detection — 20 days = Adult):**
  ```html
  <li>
    <div class="attr"><p>Birthdate</p></div>
    <div class="value"><p title="2 months">2026-10-18</p></div>
  </li>
  ```
  - Relative age string: `$('#overview .attr:contains("Birthdate") + .value p').attr('title')` (e.g. `"5 hours"`, `"19 days"`, `"20 days"`, `"2 months"`, `"1 year"`)
  - Exact ISO date: `$('#overview .attr:contains("Birthdate") + .value p').text().trim()` (e.g. `"2026-10-18"`)
- **Gender / Breed / For Trade price:**
  - `$('#overview .attr:contains("Gender") + .value').text().trim()`
  - `$('#overview .attr:contains("Breed") + .value').text().trim()`
  - `$('#overview .attr:contains("For Trade") + .value .pg').text().replaceAll(',', '').trim()` (also `#main_content .pg`)
- **Level & Maxed Stats (`#profile`):**
  - Level: `$('#profile .level .value').text().trim()`
  - Experience progress: `$('#profile .experience .ui-progressbar-title').text()`
  - Maxed stats list: `$('#profile .maxed li').length` (`0` = not maxed)
  - Skills: `$('#profile .skills li')` (`Agility`, `Charisma`, `Intelligence`, `Strength`)
  - Status bars: `$('#profile .status .mood / .food / .health')`
  - Colors table: `$('#profile .colors tr#Eyes / #Hair / #Body / #Extra')`
  - Icons fieldset: `$('#profile fieldset.icons li img')`
- **Buy button (`#profile fieldset.actions`):**
  ```js
  $('button:has(span:contains("Buy"))').length > 0
  ```
- **Profile Tabs (`ul[role="tablist"]`):**
  - `Overview` (loaded inline in `#overview`)
  - `Inventory` (`?src=ponies&sub=profile&sec=inventory&pny=<ID>`)
  - `Breeding` (`?src=ponies&sub=profile&sec=breeding&pny=<ID>`)
  - `Contests` (`?src=ponies&sub=profile&sec=contests&pny=<ID>`)
  - `Pedigree` (`?src=ponies&sub=profile&sec=pedigree&pny=<ID>`) — loaded via JSONP (`jsonp: "!"`), rendered with `$(data.output).ui_render()`, inbreeding value at `.attr:contains("Inbreeding") + .value`
- **Built-in PI action executor:**
  ```js
  ui_action_cmdExec(actionName, paramString, formElementOrNull, callback)
  ```
  Known action names:
  - `'pony_buy'` — params: `'PonyID=' + id + '&PonyGold=' + pg`, form: `null` (or `self.form`)
  - `'pony_favorite'` — params: `'PonyID=' + id`
  - `'pony_name'`, `'pony_rename'`, `'pony_stable'` — params: `'PonyID=' + id`

---

## 4. Game Mechanics Relevant to Bookmarklets

- **Currencies:** `PG` (Pony Gold) and `BP` (Bonus Points).
- **Adult transition:** Ponies automatically transition from baby to adult at **20 days** of age.
- **Quests:** Easy (5–10 levels), Medium (10–20 levels), Hard (30–40 levels), Extreme/Impossible; Mass Questing under Quests → Non-Questing Ponies.

---

## 5. Open / To Verify on Live DOM

- **Exact Unread DM DOM value inside `.contact .counter`:** Confirm exact format when unread Messages > 0 (e.g., plain number `3` vs `(3)`), and whether background checks should hit the AJAX endpoint rather than the empty shell HTML!
- **Exact Quests URL:** Confirm `#!/?src=...&sub=...` for the Quests tab.
- **Baby Profile differences (optional nice-to-have):** Confirm whether baby ponies also show a specific icon inside `#profile fieldset.icons` in addition to `Birthdate` < 20 days.

---

## 6. Bookmarklet Authoring Pitfalls (Discord / Mobile)

1. **Backticks stripped by Discord:** Pasting code containing JS template literals (`` `...` ``) through Discord can strip backticks and cause `SyntaxError: Unexpected token '<'`. Prefer single/double quotes + `+` concatenation when sharing bookmarklets via Discord!
2. **Raw `%` inside URL-encoded bookmarklets:** Strings like `.replace("%","")` sometimes get copied as `.replace(%22%%22,%22%22)` (partially encoded with a stray unencoded `%`), which breaks naive `URLDecoder.decode()`. Use `String.fromCharCode(37)` or plain unencoded JS with quotes when sharing.
