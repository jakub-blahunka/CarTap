package com.jbsoft.cartap;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.view.View;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.webkit.WebSettingsCompat;
import androidx.webkit.WebViewAssetLoader;
import androidx.webkit.WebViewFeature;

public class MainActivity extends AppCompatActivity {

    private WebView webView;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Force the app to light mode (never follow the system dark theme).
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        super.onCreate(savedInstanceState);

        // Draw edge-to-edge so the WebView fills the whole screen.
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);

        webView = new WebView(this);
        setContentView(webView);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);

        // Disable pinch-to-zoom / double-tap-to-zoom so accidental gestures don't zoom the game.
        settings.setSupportZoom(false);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);

        // Keep the WebView in light mode regardless of the system setting.
        if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
            WebSettingsCompat.setAlgorithmicDarkeningAllowed(settings, false);
        } else if (WebViewFeature.isFeatureSupported(WebViewFeature.FORCE_DARK)) {
            WebSettingsCompat.setForceDark(settings, WebSettingsCompat.FORCE_DARK_OFF);
        }

        // Serve the bundled HTML over an https:// origin so the page's own
        // Fetch API calls (which Chromium blocks for file:// URLs) work.
        final WebViewAssetLoader assetLoader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(
                    WebView view, @NonNull WebResourceRequest request) {
                return assetLoader.shouldInterceptRequest(request.getUrl());
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                // Wrap AudioContext so whichever instance the game creates is reachable
                // from onPause/onResume, without needing to touch the game's own script.
                view.evaluateJavascript(
                        "(function(){"
                                + "var Native = window.AudioContext || window.webkitAudioContext;"
                                + "if (!Native) return;"
                                + "function Patched(){ var ctx = new Native(); window.__cartapAudioCtx = ctx; return ctx; }"
                                + "Patched.prototype = Native.prototype;"
                                + "window.AudioContext = Patched;"
                                + "window.webkitAudioContext = Patched;"
                                + "window.__cartapPauseAudio = function(){"
                                + "var ctx = window.__cartapAudioCtx;"
                                + "if (ctx && ctx.state === 'running') ctx.suspend();"
                                + "};"
                                + "window.__cartapResumeAudio = function(){"
                                + "var ctx = window.__cartapAudioCtx;"
                                + "if (ctx && ctx.state === 'suspended') ctx.resume();"
                                + "};"
                                + "})();",
                        null);
            }
        });
        webView.loadUrl("https://appassets.androidplatform.net/assets/car_tap_game.html");

        hideSystemBars();
    }

    private void hideSystemBars() {
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        controller.hide(WindowInsetsCompat.Type.systemBars());
        controller.setSystemBarsBehavior(
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        // Re-hide the bars if they reappear (e.g. after a swipe or returning to the app).
        if (hasFocus) {
            hideSystemBars();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (webView != null) {
            // Web Audio keeps running on its own audio thread even while the WebView's
            // JS timers are paused, so the engine sound needs an explicit stop here.
            webView.evaluateJavascript(
                    "window.__cartapPauseAudio && window.__cartapPauseAudio();", null);
            webView.onPause();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webView != null) {
            webView.onResume();
            webView.evaluateJavascript(
                    "window.__cartapResumeAudio && window.__cartapResumeAudio();", null);
        }
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}
