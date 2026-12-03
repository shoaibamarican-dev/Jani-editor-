package com.nexo.editor;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Base64;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.ConsoleMessage;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.Toast;

import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class MainActivity extends Activity {
    private static final String TAG = "NEXO_EDITOR";
    private static final int FILE_CHOOSER_REQUEST = 4107;

    private FrameLayout root;
    private WebView webView;
    private ValueCallback<Uri[]> fileChooserCallback;
    private View customView;
    private WebChromeClient.CustomViewCallback customViewCallback;
    private final Map<String, ExportSession> exportSessions = new ConcurrentHashMap<>();

    private static final class ExportSession {
        final Uri uri;
        final OutputStream stream;
        ExportSession(Uri uri, OutputStream stream) {
            this.uri = uri;
            this.stream = stream;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);

        root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        webView = new WebView(this);
        webView.setBackgroundColor(Color.BLACK);
        root.addView(webView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setSupportMultipleWindows(false);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            settings.setSafeBrowsingEnabled(true);
        }

        webView.addJavascriptInterface(new NexoBridge(), "NexoBridge");
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                super.onReceivedError(view, request, error);
                if (request.isForMainFrame()) {
                    Log.e(TAG, "WebView load error: " + error.getDescription());
                    showToast("NEXO EDITOR could not load its editor screen");
                }
            }
        });
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback,
                                              FileChooserParams params) {
                if (fileChooserCallback != null) fileChooserCallback.onReceiveValue(null);
                fileChooserCallback = callback;
                openMediaPicker(params);
                return true;
            }

            @Override
            public void onShowCustomView(View view, CustomViewCallback callback) {
                if (customView != null) {
                    callback.onCustomViewHidden();
                    return;
                }
                customView = view;
                customViewCallback = callback;
                webView.setVisibility(View.GONE);
                root.addView(customView, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT));
            }

            @Override
            public void onHideCustomView() {
                hideCustomView();
            }

            @Override
            public boolean onConsoleMessage(ConsoleMessage message) {
                Log.d(TAG, message.message() + " (" + message.sourceId() + ":" + message.lineNumber() + ")");
                return true;
            }
        });

        webView.loadUrl("file:///android_asset/index.html");
    }

    private void openMediaPicker(WebChromeClient.FileChooserParams params) {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            intent.putExtra(Intent.EXTRA_MIME_TYPES,
                    new String[]{"video/*", "image/*", "audio/*"});
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            boolean multiple = params != null
                    && params.getMode() == WebChromeClient.FileChooserParams.MODE_OPEN_MULTIPLE;
            intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, multiple);
            startActivityForResult(intent, FILE_CHOOSER_REQUEST);
        } catch (Exception e) {
            Log.e(TAG, "Could not open media picker", e);
            if (fileChooserCallback != null) fileChooserCallback.onReceiveValue(null);
            fileChooserCallback = null;
            showToast("Could not open gallery picker");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != FILE_CHOOSER_REQUEST) return;
        if (fileChooserCallback == null) return;

        Uri[] results = null;
        if (resultCode == RESULT_OK && data != null) {
            if (data.getClipData() != null) {
                int count = data.getClipData().getItemCount();
                ArrayList<Uri> picked = new ArrayList<>();
                for (int i = 0; i < count; i++) {
                    Uri uri = data.getClipData().getItemAt(i).getUri();
                    if (uri != null) picked.add(uri);
                }
                results = picked.toArray(new Uri[0]);
            } else if (data.getData() != null) {
                results = new Uri[]{data.getData()};
            }
        }
        fileChooserCallback.onReceiveValue(results);
        fileChooserCallback = null;
    }

    private void hideCustomView() {
        if (customView == null) return;
        root.removeView(customView);
        customView = null;
        webView.setVisibility(View.VISIBLE);
        if (customViewCallback != null) {
            customViewCallback.onCustomViewHidden();
            customViewCallback = null;
        }
    }

    @Override
    public void onBackPressed() {
        if (customView != null) {
            hideCustomView();
            return;
        }
        if (webView != null) {
            webView.evaluateJavascript(
                    "(function(){"
                    + "var m=document.getElementById('studioModal');if(m&&m.classList.contains('on')){var c=document.getElementById('studioClose');if(c)c.click();return 'handled'}"
                    + "var st=document.getElementById('set');if(st&&st.classList.contains('s')){var c=document.getElementById('sx');if(c)c.click();return 'handled'}"
                    + "var x=document.getElementById('xb');if(document.body.classList.contains('editing')&&x){x.click();return 'handled'}"
                    + "var a=document.querySelector('nav button.on');if(a&&a.dataset.v!=='projects'){var h=document.querySelector('nav button[data-v=projects]');if(h)h.click();return 'handled'}"
                    + "return 'exit'})()",
                    value -> {
                        if ("\"exit\"".equals(value)) finish();
                    });
            return;
        }
        super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        for (String token : new ArrayList<>(exportSessions.keySet())) {
            abortExportInternal(token);
        }
        if (webView != null) {
            webView.removeJavascriptInterface("NexoBridge");
            webView.stopLoading();
            webView.loadUrl("about:blank");
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }

    private void showToast(String message) {
        runOnUiThread(() -> Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show());
    }

    public final class NexoBridge {
        @JavascriptInterface
        public String beginExport(String requestedName, String mimeType) {
            if (!"video/mp4".equalsIgnoreCase(mimeType)) return "";
            OutputStream stream = null;
            Uri uri = null;
            try {
                String name = requestedName == null ? "NEXO-EDITOR.mp4" : requestedName;
                name = name.replaceAll("[^A-Za-z0-9._-]", "-");
                if (!name.toLowerCase().endsWith(".mp4")) name += ".mp4";

                ContentValues values = new ContentValues();
                values.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
                values.put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4");
                values.put(MediaStore.MediaColumns.RELATIVE_PATH, "Movies/NEXO EDITOR");
                values.put(MediaStore.MediaColumns.IS_PENDING, 1);
                uri = getContentResolver().insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values);
                if (uri == null) return "";
                stream = getContentResolver().openOutputStream(uri, "w");
                if (stream == null) {
                    getContentResolver().delete(uri, null, null);
                    return "";
                }
                String token = UUID.randomUUID().toString();
                exportSessions.put(token, new ExportSession(uri, stream));
                return token;
            } catch (Exception e) {
                Log.e(TAG, "beginExport failed", e);
                try { if (stream != null) stream.close(); } catch (IOException ignored) { }
                if (uri != null) getContentResolver().delete(uri, null, null);
                return "";
            }
        }

        @JavascriptInterface
        public boolean writeExportChunk(String token, String base64Chunk) {
            ExportSession session = exportSessions.get(token);
            if (session == null || base64Chunk == null) return false;
            try {
                byte[] data = Base64.decode(base64Chunk, Base64.DEFAULT);
                synchronized (session) {
                    session.stream.write(data);
                }
                return true;
            } catch (Exception e) {
                Log.e(TAG, "writeExportChunk failed", e);
                return false;
            }
        }

        @JavascriptInterface
        public boolean finishExport(String token) {
            ExportSession session = exportSessions.remove(token);
            if (session == null) return false;
            try {
                synchronized (session) {
                    session.stream.flush();
                    session.stream.close();
                }
                ContentValues values = new ContentValues();
                values.put(MediaStore.MediaColumns.IS_PENDING, 0);
                getContentResolver().update(session.uri, values, null, null);
                showToast("MP4 saved in Movies / NEXO EDITOR");
                return true;
            } catch (Exception e) {
                Log.e(TAG, "finishExport failed", e);
                getContentResolver().delete(session.uri, null, null);
                return false;
            }
        }

        @JavascriptInterface
        public void abortExport(String token) {
            abortExportInternal(token);
        }
    }

    private void abortExportInternal(String token) {
        ExportSession session = exportSessions.remove(token);
        if (session == null) return;
        try { session.stream.close(); } catch (IOException ignored) { }
        try { getContentResolver().delete(session.uri, null, null); } catch (Exception ignored) { }
    }
}
