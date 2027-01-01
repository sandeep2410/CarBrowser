# Car Browser

[![Download APK](https://img.shields.io/badge/Download_APK-v1.3.2-2563EB?style=for-the-badge&logo=android&logoColor=white)](https://github.com/sandeep2410/CarBrowser/releases/latest)
[![License](https://img.shields.io/badge/License-GPLv3-blue.svg?style=for-the-badge)](LICENSE)

An **independent, ad-free, zero-telemetry WebView browser for car head units** inspired by [kododake/AABrowser](https://github.com/kododake/AABrowser) (GPL-3.0), built from scratch with built-in ad blocking, tracker protection, URL parameter stripping, Android Keystore AES-256-GCM encryption, YouTube high-quality & widescreen fit/fill video modes, and a responsive pure-black AMOLED **Electric Sapphire Blue** Precision Cockpit interface.

## Download APK

- **Latest Release:** [CarBrowser-1.3.2.apk](https://github.com/sandeep2410/CarBrowser/releases/download/v1.3.2/CarBrowser-1.3.2.apk) (or browse all versions on [GitHub Releases](https://github.com/sandeep2410/CarBrowser/releases))
- **CI Builds:** Every push to `main` also uploads an APK artifact under [GitHub Actions](https://github.com/sandeep2410/CarBrowser/actions) (plus R8 `mapping.txt` archived on release tags)
- **Privacy Policy:** See [PRIVACY.md](PRIVACY.md) for exact data handling, network requests, and user deletion controls.

> **Safety Notice — Parked & Passenger Use Only**
> Never watch videos or browse the web while driving. This app is built strictly for **stationary/parked stops and passengers**. It intentionally does **not** set `distractionOptimized="true"`, does **not** register `geo:` or Maps link handlers, and contains **no** bypasses for host-enforced driving restrictions.

## Reference & What We Added / Changed

This project takes architectural inspiration from **[kododake/AABrowser](https://github.com/kododake/AABrowser)** (specifically the parked-activity launcher visibility approach, WebView fullscreen/Widevine L3 compatibility concept, Start Page quick links, and car-friendly theming) — while rewriting the codebase cleanly and addressing key gaps:

| Area | Reference (`kododake/AABrowser`) | `Car Browser` (This Repo) |
| --- | --- | --- |
| **Ad Blocking** | Listed as missing (`No Ad Blocking`) | Built-in `AdBlockEngine` with bundled `blocklist_hosts.txt`, URL path rules, Strict Mode, cosmetic CSS hiding, popup guard, and video ad-skipper |
| **Tracking Protection** | Not built-in | Strips `utm_*`, `fbclid`, `gclid`, `msclkid`, `igshid`, `si`, etc.; third-party cookie blocking ON by default |
| **Telemetry & Analytics** | Includes Umami analytics & sponsor links | Zero telemetry, zero analytics SDKs, zero ads, zero external trackers |
| **Local Data Encryption** | Plaintext preferences | **Android Keystore + AES-256-GCM** encrypted storage for bookmarks, history, custom block rules, allowlisted domains, and saved tab session (`SecurePrefs` / `AesGcmCipher` / `KeystoreManager`) |
| **Transport & WebView Security** | `usesCleartextTraffic="true"`, mixed content allowed, `allowBackup="true"`, `allowContentAccess=true` | **HTTPS-only** (`usesCleartextTraffic="false"`), incoming `http://` links upgraded to `https://`, `MIXED_CONTENT_NEVER_ALLOW`, `allowBackup="false"`, `allowFileAccess=false`, `allowContentAccess=false`, system CA trust only, strict TLS error rejection (`handler.cancel()`) |
| **Video & Car Displays** | Standard WebView playback | YouTube **high-quality only** selector (default ON), **widescreen fit/fill** adapting to any aspect ratio (`max_aspect = 10.0`), live `FILL WIDE` / `FIT RATIO` fullscreen pill |
| **Maps / Driving Separation** | `APP_MAPS` & `NAVIGATION` on both `MAIN` and `ACTION_VIEW`; sets `distractionOptimized="true"` | `ACTION_VIEW` restricted to `http`/`https` only (no Maps/geo link hijacking); **no** `distractionOptimized="true"`; no driving-lock bypass |
| **Minimum Android Version** | Android 15+ (`minSdk = 35`) | Android 10+ (`minSdk = 29`, `targetSdk = 35`) for broader device support |
| **Permissions & Privacy** | Broader manifest permissions | Zero unused runtime permissions (no mic/location permissions requested); optional `FLAG_SECURE` screen lock; first-launch disclosure dialog; [PRIVACY.md](PRIVACY.md); one-tap **Reset All App Data & Keys** |
| **Ad-Block Management** | None | Live per-tab & lifetime counters, per-site allowlist toggle, custom domain rule manager (plain / hosts-file / `||domain^`), recent blocked-host log |
| **Testing & CI** | No CI unit test suite for ad-blocking/crypto | JVM unit tests (`AdBlockEngineTest`, `TrackingParamStripperTest`, `UrlFormatterTest`, `AesGcmCipherTest`, `AdaptiveContrastTest`, `VersionComparatorTest`) + GitHub Actions CI, R8 mapping archiving & Release publishing |

## Security & Encryption Architecture

No browser or client app can guarantee it is 100% unhackable (especially on a rooted/compromised OS or against zero-day WebView bugs), so `Car Browser` applies layered defense-in-depth:

- **Authenticated Encryption at Rest (`AES-256-GCM`)**
  - Bookmarks, browsing history, custom ad-block rules, allowlisted domains, and saved tab sessions are encrypted via `SecurePrefs` using a hardware-backed (when supported by TEE/StrongBox) master key in the **Android Keystore** (`KeystoreManager`).
  - Every write uses a fresh random **96-bit IV** and a **128-bit GCM authentication tag** (`AesGcmCipher`). Any offline tampering or corruption fails decryption closed (`AEADBadTagException`).
  - Transparently upgrades legacy plaintext entries and fails closed without crashing (never silently falling back to plaintext) if encryption fails.
  - All Keystore and disk I/O runs off the main thread on a shared background executor (`CarBrowserApp.ioExecutor`).
- **Strict Transport & TLS Hardening**
  - `android:usesCleartextTraffic="false"` and `res/xml/network_security_config.xml` enforce HTTPS-only traffic with **system certificate anchors only**.
  - Incoming `http://` links are upgraded to `https://` before loading; `MIXED_CONTENT_NEVER_ALLOW` prevents insecure subresources.
  - `onReceivedSslError` always calls `handler.cancel()` and displays a local error page (`error.html?code=SSL_ERROR`); main-frame HTTP 5xx responses also show a clean retry page.
  - `UpdateChecker` disables automatic redirects and manually validates every redirect hop stays `https://` on `api.github.com` or `github.com` (max 5 hops), and supports optional `min-version: X.Y.Z` release-note markers for critical security force-updates.
- **WebView, Input & Sandbox Hardening**
  - `allowBackup="false"` and `data_extraction_rules.xml` prevent ADB, cloud backup, or device-transfer extraction of app data and session cookies.
  - `allowFileAccess = false` and `allowContentAccess = false` block local file exfiltration.
  - Unused `RECORD_AUDIO`, `ACCESS_FINE_LOCATION`, and `ACCESS_COARSE_LOCATION` manifest permissions removed.
  - `ShareBookmarkActivity` enforces strict input length caps (`4096` shared text / `2048` URL / `200` title), upgrades `http://` to `https://`, and writes off the main thread.
  - Remote WebView debugging disabled (`setWebContentsDebuggingEnabled(false)`), Google Safe Browsing enabled, and optional **`FLAG_SECURE`** privacy screen lock in Settings.
  - Omnibox and URL loading restrict navigation to safe schemes (`http`/`https`), rejecting `javascript:`, `file:`, `content:`, `intent:`, `geo:`, and `tel:` hijacks.
- **Privacy by Default**
  - Third-party cookies blocked by default, zero telemetry, zero analytics SDKs, first-launch disclosure dialog with direct [Privacy Policy](PRIVACY.md) access, one-tap wipe of cookies/cache/history, and **Reset All App Data & Keys** (deletes cookies, cache, WebStorage, bookmarks, history, rules, settings, and the Android Keystore master key).
  - Optional daily **Auto-check for updates** makes a single HTTPS GET request to GitHub's public `releases/latest` API for this repo only (can be turned off in Settings).

## Key Features

- **Automotive Electric Sapphire Blue Theme & Car+Globe Icon**: Pure **`#000000` AMOLED** black with crisp **`#FFFFFF`** text and **Electric Sapphire Blue** (`#3B82F6` / `#2563EB`) accents via semantic `CarBrowserTokens` (`LocalCarBrowserTokens`). Adaptive app icon features a sculpted white car silhouette topped by an electric-blue browser globe on a midnight obsidian-blue backdrop. Supports **AMOLED**, **Car Dark**, **Daylight**, **System Default**, and **Material You Dynamic Color** (Android 12+).
- **YouTube High Quality & Widescreen Video Fit**: Automatically selects the highest available YouTube quality (HD/4K, default ON) and adapts fullscreen `<video>` playback to any car display aspect ratio (`android.max_aspect = 10.0`), with a live **`FILL WIDE` / `FIT RATIO`** pill in fullscreen mode and toggles in both the Control Deck and Settings.
- **Built-in Ad & Tracker Blocker** (`AdBlockEngine`): bundled domain/subdomain blocklist (ads, VAST/VPAID video ad networks, analytics, popunders, cryptominers), URL pattern rules, Strict Mode, cosmetic CSS hiding, popup guard, video ad-skipper helper, tracking query parameter stripper, per-site allowlist, custom domain rules, and live per-tab/lifetime blocked counters.
- **Hardened In-App Update Checker (`update/`):** Automatically checks GitHub Releases once every 24 hours (toggleable in Settings) plus a manual **Check for Updates** button with loading spinner and release-notes dialog. Validates HTTPS redirect hops, trusts downloads strictly under `https://github.com/sandeep2410/CarBrowser/releases/`, supports optional `min-version:` force-update notices, and asks before installing.
- **Resilient, Accessible Precision Cockpit UI (`ui/`):** **WCAG 2.1 `AdaptiveContrast` engine** automatically switches foreground fonts between white and deep ink based on background luminance; dual-mode responsive shell (EV left vertical rail on wide car displays / tablets, floating bottom glass command dock on phones); **48dp+ touch targets**; **1–4 column adaptive Quick Launch grid**; **empty states** across Start Page, Bookmarks, and History; **`rememberSaveable`** form/tab state + encrypted tab session restore; live digital clock; and Page Text Scale slider (75%–140%).
- **Multi-Tab Browsing, Bookmarks & History**: isolated per-tab `WebView` instances, close & restore last closed tab, pinned start-page shortcuts, and `ShareBookmarkActivity` to send links from your phone into encrypted bookmarks.
- **Media & DRM Compatibility**: HTML5 fullscreen video overlay and optional **Widevine L3** robustness fallback (`SW_SECURE_DECODE`) for DRM playback while parked.

## Note on Launcher Categories

Head-unit projection platforms do not allow general web browsers directly. On Android 15+ devices with Developer Mode **Unknown Sources** enabled, the host only displays a sideloaded non-template `Activity` on the car app grid when `<application>` sets `android:appCategory="game"` (Games is currently the only parked Activity category exposed on Android Auto) and the `MAIN` launcher filter includes `CAR_LAUNCHER`, `androidx.car.app.category.NAVIGATION`, and `android.intent.category.APP_MAPS` alongside `automotive_app_desc.xml`.

- **Sideload-Only Notice:** `android:appCategory="game"` and the car launcher categories are strictly for personal parked sideloading (matching `kododake/AABrowser`). Remove them before any Google Play Store submission.
- **No Maps Link Hijacking:** `ACTION_VIEW` only handles `http://` and `https://` URLs — never `geo:` or navigation links.
- **No Driving Bypass:** Driving-restriction overlays are enforced at the system level by the host, not inside apps. Removing those launcher categories does **not** unlock video while driving; it only prevents the browser UI from launching on the display.

## Enabling Unknown Sources & Troubleshooting

1. Open **Settings** on your phone and search for **Android Auto**.
2. Scroll to **Version** and tap it **10 times** to unlock Developer Mode.
3. Tap **⋮** (top-right) → **Developer settings**.
4. Set **Application mode** to **Developer** and enable **Unknown sources**.
5. Open **Customize launcher** and ensure **Car Browser** is checked.

**Checked in Customize launcher but missing or failing to launch on the car screen?**
- **Android 15+ required:** Car Browser installs on Android 10+, but Activity-based projection on Android Auto requires **Android 15+**.
- **Refresh Android Auto:** Force stop **Android Auto** → **Storage → Clear cache** (not Clear storage) → restart your phone → reconnect in **Park** with the parking brake engaged.
- **Launch tip (from `kododake/AABrowser`):** If it appears but fails to launch, open a non-Google Maps navigation app (like **Waze**) first, then tap **Car Browser**.
- **Unrestricted battery:** Set **Settings → Apps → Car Browser → Battery → Unrestricted**, and open Car Browser once on the phone so it isn't put to sleep.
- **Touchscreen requirement:** Head units that do not report touch input (e.g., rotary-dial-only displays) may still hide Activity-based sideloaded apps even with `required="false"` declared.
- **Upgrading CI-signed builds:** If no custom `RELEASE_STORE_*` keystore is configured, each GitHub Actions runner signs with a fresh debug key — uninstall the previous APK before installing a newer release.

## Building & Testing

Requirements: JDK 17+, Android SDK 35, Gradle 8.8+.

```bash
gradle testDebugUnitTest   # Run JVM unit tests (ad-blocker, crypto, updater, contrast, URL formatter)
gradle assembleRelease     # Build R8-shrunk release APK
gradle lintDebug           # Run Android Lint checks
```

APK output: `app/build/outputs/apk/release/app-release.apk` (~2.2 MB, R8-shrunk; published in CI/Releases as `CarBrowser-1.3.2.apk`).

To sign releases with your own keystore, export `RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, and `RELEASE_KEY_PASSWORD` before running `assembleRelease` (otherwise Gradle falls back to the debug keystore so local/CI builds remain installable).

## Project Structure

```text
PRIVACY.md                         # Privacy policy & data-handling disclosure
app/src/main/java/com/carbrowser/app/
├── CarBrowserApp.kt             # App initialization & async blocklist loader (ioExecutor)
├── MainActivity.kt              # Tabs, encrypted session restore, FLAG_SECURE, updater, fullscreen, Compose sheets
├── ShareBookmarkActivity.kt     # Receive shared URLs (bounded, HTTPS-upgraded) into encrypted bookmarks
├── adblock/
│   ├── AdBlockEngine.kt         # Thread-safe host/pattern matcher & stats
│   ├── AdBlockRules.kt          # Path rules, tracking param stripper, rule parser
│   └── AdBlockState.kt          # UI state snapshot
├── update/
│   ├── UpdateChecker.kt         # HTTPS redirect-validated GitHub Releases checker + force-update support
│   └── VersionComparator.kt     # Semantic version comparator & trusted URL validator
├── security/
│   ├── AesGcmCipher.kt          # Authenticated AES-256-GCM encrypt/decrypt helper
│   ├── KeystoreManager.kt       # Hardware-backed Android Keystore master key manager (+ deleteMasterKey)
│   └── SecurePrefs.kt           # Fail-safe encrypted key-value storage wrapper
├── data/
│   ├── BookmarkRepository.kt    # Encrypted JSON bookmarks + default shortcuts
│   ├── BrowserPreferences.kt    # Settings, update prefs, encrypted rules/allowlist/tab session, resetAll
│   ├── HistoryRepository.kt     # Encrypted JSON browsing history
│   └── UrlFormatter.kt          # Safe URL normalization & search fallback
├── model/
│   └── BrowserModels.kt         # Data classes & enums (incl. BrowserTheme.SYSTEM)
├── web/
│   ├── AdBlockWebViewClient.kt  # Request interception, CSS/JS injection, SSL & HTTP 5xx handling
│   ├── BrowserChromeClient.kt   # Fullscreen video, DRM permission, popup suppression
│   ├── WebScripts.kt            # YouTube HQ, widescreen fit/fill, cosmetic CSS, ad-skipper, popup guard, Widevine L3
│   └── WebViewFactory.kt        # Hardened WebView factory
└── ui/
    ├── AppIcons.kt              # Lightweight inline vector icons (replaces material-icons-extended)
    ├── CockpitComponents.kt     # Token-driven beveled glass cards, live clock, pills, 48dp+ dock buttons
    ├── ResponsiveLayout.kt      # Adaptive breakpoint helper (phones, foldables, tablets, ultrawide)
    ├── BrowserScreen.kt         # Dual-mode EV side rail, floating dock & fullscreen widescreen pill
    ├── MenuSheet.kt             # Precision Cockpit Control Deck sheet
    ├── StartPage.kt             # Responsive 1–4 col AMOLED Quick Launch dashboard + empty state
    ├── Sheets.kt                # Address bar, Tabs, Bookmarks/History, Ad-Block, Settings, Disclosure & Update dialogs
    └── theme/
        ├── AdaptiveContrast.kt  # WCAG 2.1 luminance & auto black/white font selector
        └── Theme.kt             # Electric Sapphire Blue AMOLED, Car Dark, Daylight, System & Material You tokens
```

## Disclaimers & Trademarks

- This is an **independent, unofficial open-source project** and is **not affiliated with, endorsed by, or sponsored by Google LLC**.
- "Android" and "Android Auto" are trademarks of Google LLC.
- Provided **"AS IS"** without warranty of any kind under the terms of the GPL-3.0 license. Use responsibly and only when parked or by passengers.

## Acknowledgments & License

- Architectural inspiration: [kododake/AABrowser](https://github.com/kododake/AABrowser) (GPL-3.0).
- Licensed under the **GNU General Public License v3.0 (GPL-3.0)** — see [LICENSE](LICENSE).
