# Keep WebView JavaScript interfaces if added later
-keepattributes JavascriptInterface
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Keep AndroidX Car App metadata classes
-keep class androidx.car.app.** { *; }
