# NEXO EDITOR uses a JavaScript bridge. Keep bridge method names visible to WebView.
-keepclassmembers class com.nexo.editor.MainActivity$NexoBridge {
    @android.webkit.JavascriptInterface <methods>;
}
