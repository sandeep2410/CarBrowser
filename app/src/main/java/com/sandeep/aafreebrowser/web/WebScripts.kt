package com.sandeep.aafreebrowser.web

/**
 * Injected JavaScript helpers:
 * - Cosmetic CSS ad/banner/popup hiding
 * - Optional HTML5 video ad-skipping helper (e.g., auto-clicks "Skip Ad" buttons on web players)
 * - Optional Widevine L3 robustness fallback for DRM video playback while parked
 * - Popup/window.open guard
 */
object WebScripts {

    val COSMETIC_AD_BLOCK_JS = """
        (function() {
            if (window.__aafb_cosmetic_applied__) return;
            window.__aafb_cosmetic_applied__ = true;
            var css = [
                'ins.adsbygoogle',
                '.adsbygoogle',
                'iframe[src*="doubleclick"]',
                'iframe[src*="googlesyndication"]',
                'iframe[src*="adservice"]',
                'iframe[id^="google_ads_iframe"]',
                'div[id^="google_ads_"]',
                'div[id^="div-gpt-ad"]',
                '[data-ad-slot]',
                '[data-ad-client]',
                '[data-google-query-id]',
                '.taboola-placeholder',
                '#taboola-below-article-thumbnails',
                '.OUTBRAIN',
                '.outbrain-widget',
                '.ad-banner',
                '.ad-container',
                '.ad-wrapper',
                '.ad-slot',
                '.ad-unit',
                '.sponsored-content',
                '.promoted-tweet',
                'ytd-ad-slot-renderer',
                'ytd-display-ad-renderer',
                'ytd-banner-promo-renderer',
                'ytd-promoted-sparkles-web-renderer',
                'ytd-in-feed-ad-layout-renderer',
                'ytd-statement-banner-renderer',
                'ytd-masthead-ad-v3-renderer',
                'ytm-promoted-sparkles-web-renderer',
                'ytm-promoted-video-renderer',
                'ytm-companion-ad-renderer',
                '.video-ads',
                '.ytp-ad-overlay-container',
                '.ytp-ad-message-container',
                '.ytp-ad-player-overlay-instream-info',
                'ad-slot-renderer'
            ].join(', ') + ' { display: none !important; visibility: hidden !important; height: 0 !important; min-height: 0 !important; overflow: hidden !important; pointer-events: none !important; }';

            var style = document.createElement('style');
            style.id = '__aafb_cosmetic_css__';
            style.textContent = css;
            (document.head || document.documentElement).appendChild(style);
        })();
    """.trimIndent()

    val VIDEO_AD_SKIP_JS = """
        (function() {
            if (window.__aafb_video_skip_active__) return;
            window.__aafb_video_skip_active__ = true;

            function skipIfAd() {
                try {
                    var skipSelectors = [
                        '.ytp-ad-skip-button',
                        '.ytp-ad-skip-button-modern',
                        '.ytp-skip-ad-button',
                        'button.ytp-skip-ad-button',
                        '[class*="skip-ad"]',
                        '[aria-label="Skip ad"]',
                        '[aria-label="Skip Ad"]'
                    ];
                    for (var i = 0; i < skipSelectors.length; i++) {
                        var btn = document.querySelector(skipSelectors[i]);
                        if (btn && btn.offsetParent !== null) {
                            btn.click();
                        }
                    }

                    var player = document.querySelector('.html5-video-player');
                    if (player && player.classList.contains('ad-showing')) {
                        var video = player.querySelector('video');
                        if (video && isFinite(video.duration) && video.duration > 0 && video.duration < 180) {
                            video.muted = true;
                            video.currentTime = video.duration;
                        }
                    }
                } catch (_) {}
            }

            setInterval(skipIfAd, 650);
            try {
                var observer = new MutationObserver(skipIfAd);
                if (document.documentElement) {
                    observer.observe(document.documentElement, { childList: true, subtree: true });
                }
            } catch (_) {}
        })();
    """.trimIndent()

    val POPUP_GUARD_JS = """
        (function() {
            if (window.__aafb_popup_guard__) return;
            window.__aafb_popup_guard__ = true;
            var originalOpen = window.open;
            window.open = function(url, target, features) {
                try {
                    if (!url) return null;
                    var u = String(url).toLowerCase();
                    if (u.indexOf('doubleclick') !== -1 ||
                        u.indexOf('popads') !== -1 ||
                        u.indexOf('popcash') !== -1 ||
                        u.indexOf('propellerads') !== -1 ||
                        u.indexOf('adsterra') !== -1 ||
                        u.indexOf('exoclick') !== -1) {
                        return null;
                    }
                } catch (_) {
                    return null;
                }
                return originalOpen.call(window, url, target, features);
            };
        })();
    """.trimIndent()

    /**
     * Falls back from HW_SECURE_* Widevine robustness requests to SW_SECURE_DECODE (L3)
     * so DRM-protected web video plays reliably on head units / WebViews without L1.
     */
    val DRM_L3_ENFORCER_JS = """
        (function() {
            try {
                var host = window.location.hostname || '';
                if (host === 'youtube.com' || host.endsWith('.youtube.com') ||
                    host === 'googlevideo.com' || host.endsWith('.googlevideo.com') ||
                    host === 'youtube-nocookie.com' || host.endsWith('.youtube-nocookie.com')) {
                    return;
                }
            } catch (_) {}

            if (typeof navigator === 'undefined' || !navigator.requestMediaKeySystemAccess) return;
            if (navigator.__aafb_drm_l3__) return;

            var original = navigator.requestMediaKeySystemAccess;
            var patched = function(keySystem, configs) {
                if (keySystem === 'com.widevine.alpha' && configs) {
                    try {
                        var rewritten = Array.from(configs).map(function(cfg) {
                            var copy = Object.assign({}, cfg);
                            if (cfg.videoCapabilities) {
                                copy.videoCapabilities = Array.from(cfg.videoCapabilities).map(function(cap) {
                                    var c = Object.assign({}, cap);
                                    if (typeof c.robustness === 'string' && c.robustness.indexOf('HW_SECURE') === 0) {
                                        c.robustness = 'SW_SECURE_DECODE';
                                    }
                                    return c;
                                });
                            }
                            if (cfg.audioCapabilities) {
                                copy.audioCapabilities = Array.from(cfg.audioCapabilities).map(function(cap) {
                                    var c = Object.assign({}, cap);
                                    if (typeof c.robustness === 'string' && c.robustness.indexOf('HW_SECURE') === 0) {
                                        c.robustness = 'SW_SECURE_DECODE';
                                    }
                                    return c;
                                });
                            }
                            return copy;
                        });
                        return original.call(navigator, keySystem, rewritten).catch(function() {
                            return original.call(navigator, keySystem, configs);
                        });
                    } catch (_) {
                        return original.call(navigator, keySystem, configs);
                    }
                }
                return original.call(navigator, keySystem, configs);
            };

            try {
                Object.defineProperty(navigator, '__aafb_drm_l3__', { value: true, enumerable: false });
                Object.defineProperty(navigator, 'requestMediaKeySystemAccess', {
                    value: patched,
                    writable: true,
                    configurable: true
                });
            } catch (_) {
                navigator.requestMediaKeySystemAccess = patched;
            }
        })();
    """.trimIndent()
}
