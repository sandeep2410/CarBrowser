package com.carbrowser.app.web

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

    /**
     * Requests the highest available video quality on YouTube (e.g. 2160p/1440p/1080p/720p)
     * across initial load, SPA video switches, and fullscreen transitions.
     */
    val YOUTUBE_HIGH_QUALITY_JS = """
        (function() {
            var host = (window.location.hostname || '').toLowerCase();
            var isYouTube = host === 'youtube.com' || host.endsWith('.youtube.com') ||
                host === 'youtube-nocookie.com' || host.endsWith('.youtube-nocookie.com');
            if (!isYouTube) return;

            var QUALITY_ORDER = ['highres', 'hd2160', 'hd1440', 'hd1080', 'hd720', 'large', 'medium'];

            try {
                var now = Date.now();
                var expiry = now + (30 * 24 * 60 * 60 * 1000);
                var payload = JSON.stringify({ data: 'hd1080', expiration: expiry, creation: now });
                if (window.localStorage) {
                    window.localStorage.setItem('yt-player-quality', payload);
                }
            } catch (_) {}

            function enforceHighestQuality() {
                try {
                    var player = document.getElementById('movie_player') ||
                        document.querySelector('.html5-video-player');
                    if (!player) return;

                    var levels = (typeof player.getAvailableQualityLevels === 'function')
                        ? player.getAvailableQualityLevels()
                        : [];
                    if (!levels || !levels.length) return;

                    var best = null;
                    for (var i = 0; i < QUALITY_ORDER.length; i++) {
                        if (levels.indexOf(QUALITY_ORDER[i]) !== -1) {
                            best = QUALITY_ORDER[i];
                            break;
                        }
                    }
                    if (!best) best = levels[0];

                    var current = (typeof player.getPlaybackQuality === 'function')
                        ? player.getPlaybackQuality()
                        : '';
                    if (best && current !== best) {
                        if (typeof player.setPlaybackQualityRange === 'function') {
                            player.setPlaybackQualityRange(best, best);
                        }
                        if (typeof player.setPlaybackQuality === 'function') {
                            player.setPlaybackQuality(best);
                        }
                    }
                } catch (_) {}
            }

            if (window.__cb_yt_hq_active__) {
                enforceHighestQuality();
                return;
            }
            window.__cb_yt_hq_active__ = true;

            enforceHighestQuality();
            window.addEventListener('yt-navigate-finish', function() {
                setTimeout(enforceHighestQuality, 400);
                setTimeout(enforceHighestQuality, 1400);
            });
            document.addEventListener('fullscreenchange', function() {
                setTimeout(enforceHighestQuality, 250);
            });
            document.addEventListener('playing', enforceHighestQuality, true);
            document.addEventListener('loadedmetadata', enforceHighestQuality, true);
            setInterval(enforceHighestQuality, 2500);
        })();
    """.trimIndent()

    /**
     * Generates CSS/JS that adapts fullscreen and HTML5 video players to any widescreen
     * car display aspect ratio (16:9, 18:9, 21:9, 32:9, etc.).
     * When [fillScreen] is true, uses object-fit: cover to remove black bars on ultrawide displays;
     * when false, uses object-fit: contain to preserve the original uncropped frame.
     */
    fun buildVideoFitJs(fillScreen: Boolean): String {
        val fitMode = if (fillScreen) "cover" else "contain"
        return """
            (function() {
                var css = '' +
                    'video:fullscreen, :fullscreen video, ' +
                    '.html5-video-player.ytp-fullscreen, ' +
                    '.html5-video-player.ytp-fullscreen .html5-video-container, ' +
                    '.html5-video-player.ytp-fullscreen video.html5-main-video {' +
                    '  width: 100vw !important;' +
                    '  height: 100vh !important;' +
                    '  max-width: 100vw !important;' +
                    '  max-height: 100vh !important;' +
                    '  top: 0 !important;' +
                    '  left: 0 !important;' +
                    '  right: 0 !important;' +
                    '  bottom: 0 !important;' +
                    '  margin: 0 !important;' +
                    '  transform: none !important;' +
                    '  background: #000000 !important;' +
                    '}' +
                    'video:fullscreen, :fullscreen video, ' +
                    '.html5-video-player.ytp-fullscreen video.html5-main-video, ' +
                    '.player-container-id video, ' +
                    'video.video-stream {' +
                    '  object-fit: $fitMode !important;' +
                    '}';

                var style = document.getElementById('__cb_video_fit_css__');
                if (!style) {
                    style = document.createElement('style');
                    style.id = '__cb_video_fit_css__';
                    (document.head || document.documentElement).appendChild(style);
                }
                style.textContent = css;

                function applyToVideos() {
                    try {
                        var isFs = !!(document.fullscreenElement || document.webkitFullscreenElement);
                        var videos = document.querySelectorAll('video');
                        for (var i = 0; i < videos.length; i++) {
                            var v = videos[i];
                            v.style.setProperty('object-fit', '$fitMode', 'important');
                            if (isFs) {
                                v.style.setProperty('width', '100vw', 'important');
                                v.style.setProperty('height', '100vh', 'important');
                                v.style.setProperty('max-width', '100vw', 'important');
                                v.style.setProperty('max-height', '100vh', 'important');
                                v.style.setProperty('left', '0', 'important');
                                v.style.setProperty('top', '0', 'important');
                            }
                        }
                    } catch (_) {}
                }

                window.__cb_video_fit_mode__ = '$fitMode';
                applyToVideos();

                if (!window.__cb_video_fit_listeners__) {
                    window.__cb_video_fit_listeners__ = true;
                    window.addEventListener('resize', applyToVideos);
                    window.addEventListener('orientationchange', function() { setTimeout(applyToVideos, 150); });
                    document.addEventListener('fullscreenchange', function() { setTimeout(applyToVideos, 100); });
                    document.addEventListener('webkitfullscreenchange', function() { setTimeout(applyToVideos, 100); });
                }
            })();
        """.trimIndent()
    }
}
