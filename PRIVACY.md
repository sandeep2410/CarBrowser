# Privacy Policy — Car Browser

*Effective date: December 29, 2026*

Car Browser is an independent, open-source, zero-telemetry web browser designed for parked stops and passengers.

## 1. Data We Collect
**None.** Car Browser does not operate any backend server, user accounts, analytics SDKs, crash-tracking SDKs, or advertising SDKs. Your browsing data is never sent to the app developer.

## 2. Data Stored Locally on Your Device
- **Encrypted with Android Keystore (`AES-256-GCM`):** Bookmarks, browsing history, custom ad-block domain rules, allowlisted sites, and restored tab URLs.
- **Stored in standard app preferences:** Non-sensitive UI settings (theme, search engine, text scale, update preferences, blocked-request counter, disclosure acceptance).
- **Managed by Android WebView:** Website cookies, cache, and site storage (you can block third-party cookies by default and wipe everything in **Settings**).

## 3. Third Parties That May Receive Standard Web Data
- **Websites you visit** receive your IP address, browser User-Agent, requested URLs, and anything you submit on those pages.
- **Your chosen search engine** (DuckDuckGo by default; optionally Brave Search, Startpage, or Google) receives the queries you enter.
- **Google Safe Browsing (Android WebView)** may check URLs against phishing/malware lists via the system WebView.
- **GitHub Releases API** receives a single HTTPS GET request to `api.github.com/repos/sandeep2410/CarBrowser/releases/latest` at most once every 24 hours when **Auto-check for updates** is enabled (or when you tap **Check for Updates**). You can disable this anytime in **Settings**.
- **Ad & tracker domains** are blocked by default unless you pause the shield or allowlist a site.

## 4. Permissions
Car Browser only requests standard network permissions (`INTERNET`, `ACCESS_NETWORK_STATE`). It does not request microphone, camera, contacts, SMS, or location permissions.

## 5. Deleting Your Data
Car Browser has no cloud accounts. To delete all local data, open **Settings → Reset All App Data** (wipes cookies, cache, WebStorage, browsing history, bookmarks, custom rules, preferences, and the Android Keystore encryption key).

## 6. Contact & Source Code
You can inspect the full open-source code or report issues at [github.com/sandeep2410/CarBrowser](https://github.com/sandeep2410/CarBrowser).
