# Car Browser

[![Download APK](https://img.shields.io/badge/Download_APK-v1.2.0-10B981?style=for-the-badge&logo=android&logoColor=white)](https://github.com/sandeep2410/CarBrowser/releases/latest)
[![License](https://img.shields.io/badge/License-GPLv3-blue.svg?style=for-the-badge)](LICENSE)

An **independent, ad-free, zero-telemetry WebView browser for car head units** inspired by [kododake/AABrowser](https://github.com/kododake/AABrowser) (GPL-3.0), built from scratch with built-in ad blocking, tracker protection, URL parameter stripping, Android Keystore AES-256-GCM encryption, and a responsive pure-black AMOLED Precision Cockpit interface.

## Download APK

- **Latest Release:** [CarBrowser-1.2.0.apk](https://github.com/sandeep2410/CarBrowser/releases/download/v1.2.0/CarBrowser-1.2.0.apk) (or browse all versions on [GitHub Releases](https://github.com/sandeep2410/CarBrowser/releases))
- **CI Builds:** Every push to `main` also uploads an APK artifact under [GitHub Actions](https://github.com/sandeep2410/CarBrowser/actions)

> **Safety Notice — Parked & Passenger Use Only**
> Never watch videos or browse the web while driving. This app is built strictly for **stationary/parked stops and passengers**. It intentionally does **not** set `distractionOptimized="true"`, does **not** register `geo:` or Maps link handlers, and contains **no** bypasses for host-enforced driving restrictions.

## Reference & What We Added / Changed

This project takes architectural inspiration from **[kododake/AABrowser](https://github.com/kododake/AABrowser)** (specifically the parked-activity launcher visibility approach, WebView fullscreen/Widevine L3 compatibility concept, Start Page quick links, and car-friendly theming) — while rewriting the codebase cleanly and addressing key gaps:

| Area | Reference (`kododake/AABrowser`) | `Car Browser` (This Repo) |
| --- | --- | --- |
| **Ad Blocking** | Listed as missing (`No Ad Blocking`) | Built-in `AdBlockEngine` with bundled `blocklist_hosts.txt`, URL path rules, Strict Mode, cosmetic CSS hiding, popup guard, and video ad-skipper |
| **Tracking Protection** | Not built-in | Strips `utm_*`, `fbclid`, `gclid`, `msclkid`, `igshid`, `si`, etc.; third-party cookie blocking ON by default |
| **Telemetry & Analytics** | Includes Umami analytics & sponsor links | Zero telemetry, zero analytics SDKs, zero ads, zero external trackers |
| **Local Data Encryption** | Plaintext preferences | **Android Keystore + AES-256-GCM** encrypted storage for bookmarks, history, custom block rules, and allowlisted domains (`SecurePrefs` / `AesGcmCipher` / `KeystoreManager`) |
| **Transport & WebView Security** | `usesCleartextTraffic="true"`, mixed content allowed, `allowBackup="true"`, `allowContentAccess=true` | **HTTPS-only** (`usesCleartextTraffic="false"`), `MIXED_CONTENT_NEVER_ALLOW`, `allowBackup="false"`, `allowFileAccess=false`, `allowContentAccess=false`, system CA trust only, strict TLS error rejection (`handler.cancel()`) |
| **Maps / Driving Separation** | `APP_MAPS` & `NAVIGATION` on both `MAIN` and `ACTION_VIEW`; sets `distractionOptimized="true"` | `ACTION_VIEW` restricted to `http`/`https` only (no Maps/geo link hijacking); **no** `distractionOptimized="true"`; no driving-lock bypass |
| **Minimum Android Version** | Android 15+ (`minSdk = 35`) | Android 10+ (`minSdk = 29`, `targetSdk = 35`) for broader device support |
| **Ad-Block Management** | None | Live per-tab & lifetime counters, per-site allowlist toggle, custom domain rule manager (plain / hosts-file / `||domain^`), recent blocked-host log |
| **Testing & CI** | No CI unit test suite for ad-blocking/crypto | JVM unit tests (`AdBlockEngineTest`, `TrackingParamStripperTest`, `UrlFormatterTest`, `AesGcmCipherTest`) + GitHub Actions CI & Release publishing |

## Security & Encryption Architecture

No browser or client app can guarantee it is 100% unhackable (especially on a rooted/compromised OS or against zero-day WebView bugs), so `Car Browser` applies layered defense-in-depth:

- **Authenticated Encryption at Rest (`AES-256-GCM`)**
  - Bookmarks, browsing history, custom ad-block rules, and allowlisted domains are encrypted via `SecurePrefs` using a hardware-backed (when supported by TEE/StrongBox) master key in the **Android Keystore** (`KeystoreManager`).
  - Every write uses a fresh random **96-bit IV** and a **128-bit GCM authentication tag** (`AesGcmCipher`). Any offline tampering or corruption fails decryption closed (`AEADBadTagException`).
  - Transparently upgrades legacy plaintext entries and fails closed rather than silently writing plaintext if encryption fails.
- **Strict Transport & TLS Hardening**
  - `android:usesCleartextTraffic="false"` and `res/xml/network_security_config.xml` enforce HTTPS-only traffic with **system certificate anchors only**.
  - `MIXED_CONTENT_NEVER_ALLOW` prevents HTTPS pages from loading insecure HTTP subresources.
  - `onReceivedSslError` always calls `handler.cancel()` — invalid/intercepted certificates are never silently bypassed.
- **WebView & Sandbox Hardening**
  - `allowBackup="false"` and `data_extraction_rules.xml` prevent ADB, cloud backup, or device-transfer extraction of app data and session cookies.
  - `allowFileAccess = false` and `allowContentAccess = false` block local file exfiltration.
  - Remote WebView debugging disabled (`setWebContentsDebuggingEnabled(false)`).
  - Google Safe Browsing enabled.
  - Omnibox and URL loading restrict navigation to safe schemes (`http`/`https`), rejecting `javascript:`, `file:`, `content:`, `intent:`, `geo:`, and `tel:` hijacks.
- **Privacy by Default**
  - Third-party cookies blocked by default, zero telemetry, zero analytics SDKs, and one-tap wipe of cookies, cache, WebStorage, and browsing history.
  - Optional daily **Auto-check for updates** makes a single HTTPS GET request to GitHub's public `releases/latest` API for this repo only (can be turned off in Settings).

## Key Features

- **Built-in Ad & Tracker Blocker** (`AdBlockEngine`): bundled domain/subdomain blocklist (ads, VAST/VPAID video ad networks, analytics, popunders, cryptominers), URL pattern rules, Strict Mode, cosmetic CSS hiding, popup guard, video ad-skipper helper, tracking query parameter stripper, per-site allowlist, custom domain rules, and live per-tab/lifetime blocked counters.
- **In-App Update Checker & Auto-Check (`update/`):** Automatically checks GitHub Releases once every 24 hours (toggleable in Settings) plus a manual **Check for Updates** button and release-notes dialog. Only trusts HTTPS download URLs strictly under `https://github.com/sandeep2410/CarBrowser/releases/` and lets Android prompt you before installing (no silent background installs).
- **Original Precision Cockpit AMOLED UI (`ui/`):** Pure **`#000000` AMOLED** black with crisp **`#FFFFFF`** text and brushed obsidian-glass beveled cards. Includes a **WCAG 2.1 `AdaptiveContrast` engine** that automatically switches foreground fonts between white and deep ink based on background luminance, a **dual-mode responsive shell** (EV-style left vertical instrument rail on wide car head units / tablets, floating bottom glass command dock on phones), **1–4 column adaptive Quick Launch grid**, live digital clock, pulsing Shield & AES-256 telemetry pills, and Page Text Scale slider (75%–140%).
- **Multi-Tab Browsing, Bookmarks & History**: isolated per-tab `WebView` instances, close & restore last closed tab, pinned start-page shortcuts, and `ShareBookmarkActivity` to send links from your phone into bookmarks.
- **Media & DRM Compatibility**: HTML5 fullscreen video overlay and optional **Widevine L3** robustness fallback (`SW_SECURE_DECODE`) for DRM playback while parked.

## Note on Launcher Categories

Head-unit projection platforms do not allow general web browsers directly. On Android 15+ devices with Developer Mode **Unknown Sources** enabled, the host only lists a sideloaded non-template `Activity` when the `MAIN` launcher filter includes `CAR_LAUNCHER`, `androidx.car.app.category.NAVIGATION`, and `android.intent.category.APP_MAPS` alongside `automotive_app_desc.xml`.

- **No Maps Link Hijacking:** `ACTION_VIEW` only handles `http://` and `https://` URLs — never `geo:` or navigation links.
- **No Driving Bypass:** Driving-restriction overlays are enforced at the system level by the host, not inside apps. Removing those launcher categories does **not** unlock video while driving; it only prevents the browser UI from launching on the display.

## Enabling Unknown Sources

1. Open **Settings** on your phone and search for **Android Auto**.
2. Scroll to **Version** and tap it **10 times** to unlock Developer Mode.
3. Tap **⋮** (top-right) → **Developer settings**.
4. Enable **Unknown sources**.

## Building & Testing

Requirements: JDK 17+, Android SDK 35, Gradle 8.8+.

```bash
gradle testDebugUnitTest   # Run JVM unit tests (ad-blocker, crypto, updater, contrast, URL formatter)
gradle assembleRelease     # Build R8-shrunk release APK
gradle lintDebug           # Run Android Lint checks
```

APK output: `app/build/outputs/apk/release/app-release.apk` (~2.1 MB, R8-shrunk; published in CI/Releases as `CarBrowser-1.2.0.apk`).

## Project Structure

```text
app/src/main/java/com/carbrowser/app/
├── CarBrowserApp.kt             # App initialization & blocklist loader
├── MainActivity.kt              # Tabs, WebView lifecycle, intents, updater, fullscreen, Compose sheets
├── ShareBookmarkActivity.kt     # Receive shared URLs into encrypted bookmarks
├── adblock/
│   ├── AdBlockEngine.kt         # Thread-safe host/pattern matcher & stats
│   ├── AdBlockRules.kt          # Path rules, tracking param stripper, rule parser
│   └── AdBlockState.kt          # UI state snapshot
├── update/
│   ├── UpdateChecker.kt         # Lightweight HTTPS GitHub Releases update checker
│   └── VersionComparator.kt     # Semantic version comparator & trusted URL validator
├── security/
│   ├── AesGcmCipher.kt          # Authenticated AES-256-GCM encrypt/decrypt helper
│   ├── KeystoreManager.kt       # Hardware-backed Android Keystore master key manager
│   └── SecurePrefs.kt           # Encrypted key-value storage wrapper
├── data/
│   ├── BookmarkRepository.kt    # Encrypted JSON bookmarks + default shortcuts
│   ├── BrowserPreferences.kt    # Settings, update prefs & encrypted domain rules/allowlist
│   ├── HistoryRepository.kt     # Encrypted JSON browsing history
│   └── UrlFormatter.kt          # Safe URL normalization & search fallback
├── model/
│   └── BrowserModels.kt         # Data classes & enums
├── web/
│   ├── AdBlockWebViewClient.kt  # Request interception, CSS/JS injection, SSL & error handling
│   ├── BrowserChromeClient.kt   # Fullscreen video, DRM permission, popup suppression
│   ├── WebScripts.kt            # Cosmetic CSS, video ad-skipper, popup guard, Widevine L3
│   └── WebViewFactory.kt        # Hardened WebView factory
└── ui/
    ├── AppIcons.kt              # Lightweight inline vector icons (replaces material-icons-extended)
    ├── CockpitComponents.kt     # Beveled glass cards, live clock, telemetry pills, tactile dock buttons
    ├── ResponsiveLayout.kt      # Adaptive breakpoint helper (phones, foldables, tablets, ultrawide)
    ├── BrowserScreen.kt         # Dual-mode EV side rail & floating bottom glass command dock
    ├── MenuSheet.kt             # Precision Cockpit Control Deck sheet
    ├── StartPage.kt             # Responsive 1–4 col AMOLED Quick Launch dashboard
    ├── Sheets.kt                # Address bar, Tabs, Bookmarks/History, Ad-Block, Settings & Update dialog
    └── theme/
        ├── AdaptiveContrast.kt  # WCAG 2.1 luminance & auto black/white font selector
        └── Theme.kt             # Pure #000000 AMOLED, Car Dark, Daylight Material 3 themes
```

## Disclaimers & Trademarks

- This is an **independent, unofficial open-source project** and is **not affiliated with, endorsed by, or sponsored by Google LLC**.
- "Android" and "Android Auto" are trademarks of Google LLC.
- Provided **"AS IS"** without warranty of any kind under the terms of the GPL-3.0 license. Use responsibly and only when parked or by passengers.

## Acknowledgments & License

- Architectural inspiration: [kododake/AABrowser](https://github.com/kododake/AABrowser) (GPL-3.0).
- Licensed under the **GNU General Public License v3.0 (GPL-3.0)** — see [LICENSE](LICENSE).
