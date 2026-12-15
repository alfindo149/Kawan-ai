package id.gia.assistant;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;

public class MainActivity extends Activity {
    private WebView webView;
    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN |
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN |
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        );
        FrameLayout root = new FrameLayout(this);
        webView = new WebView(this);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(false);
        settings.setSupportZoom(false);
        settings.setLoadsImagesAutomatically(true);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new WebChromeClient());
        webView.addJavascriptInterface(new GiaAutonomyEngine(this), "GIA");
        webView.addJavascriptInterface(new GiaBackupBridge(this), "GIABackup");
        root.addView(webView, new FrameLayout.LayoutParams(-1, -1));

        Button control = new Button(this);
        control.setText("PUSAT KENDALI");
        control.setAllCaps(false);
        control.setTextColor(Color.WHITE);
        control.setTextSize(11f);
        control.setBackgroundTintList(ColorStateList.valueOf(Color.rgb(39, 111, 105)));
        control.setElevation(dp(8));
        FrameLayout.LayoutParams controlParams = new FrameLayout.LayoutParams(
            -2, -2, Gravity.BOTTOM | Gravity.START
        );
        controlParams.setMargins(dp(12), dp(12), dp(12), dp(18));
        root.addView(control, controlParams);
        control.setOnClickListener(v -> startActivity(new Intent(this, AutonomousActivity.class)));

        Button localAi = new Button(this);
        localAi.setText("AI LOKAL");
        localAi.setAllCaps(false);
        localAi.setTextColor(Color.WHITE);
        localAi.setTextSize(11f);
        localAi.setBackgroundTintList(ColorStateList.valueOf(Color.rgb(39, 111, 151)));
        localAi.setElevation(dp(8));
        FrameLayout.LayoutParams aiParams = new FrameLayout.LayoutParams(
            -2, -2, Gravity.BOTTOM | Gravity.END
        );
        aiParams.setMargins(dp(12), dp(12), dp(16), dp(18));
        root.addView(localAi, aiParams);
        localAi.setOnClickListener(v -> {
            Intent intent = new Intent(this, LocalAiActivity.class);
            intent.putExtra("research_context", getSharedPreferences("gia_autonomy_local", MODE_PRIVATE).getString("research_reports_v1", "[]"));
            startActivity(intent);
        });

        GiaResearchScheduler.ensureScheduled(this);
        GiaCryptoMarketScheduler.ensureScheduled(this);
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 101);
        }

        setContentView(root);
        webView.loadUrl("file:///android_asset/index.html");
    }
    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN |
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
        );
    }
    @Override public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }
    @Override protected void onDestroy() {
        if (webView != null) { webView.stopLoading(); webView.destroy(); webView = null; }
        super.onDestroy();
    }
}
