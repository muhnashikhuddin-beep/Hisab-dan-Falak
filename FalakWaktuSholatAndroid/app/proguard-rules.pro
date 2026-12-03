# Keep WebView JS Interface
-keepclassmembers class com.falak.waktusholat.MainActivity$WidgetBridge {
    @android.webkit.JavascriptInterface <methods>;
}
