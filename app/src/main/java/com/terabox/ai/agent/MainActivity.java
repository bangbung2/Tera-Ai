package com.terabox.ai.agent;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;
import android.util.TypedValue;
import android.view.ContextThemeWrapper;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.GeolocationPermissions;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.URLUtil;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends Activity {

    private static final String START_URL = "https://www.terabox.com/ai/agent/indonesian";
    private static final String DESKTOP_USER_AGENT = "Mozilla/5.0 (X11; Linux x86_64) "
            + "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";
    private static final String PREFS_NAME = "tera_ai_prefs";
    private static final String PREF_DESKTOP_MODE = "desktop_mode";
    private static final String PREF_MENU_X = "menu_x";
    private static final String PREF_MENU_Y = "menu_y";
    private static final String PREF_DARK_MODE = "dark_mode";
    private static final String PREF_BLOCK_TRACKERS = "block_trackers";
    private static final float MENU_IDLE_ALPHA = 0.85f;
    private static final int MENU_MARGIN_DP = 12;
    private static final int MENU_DESKTOP = 1;
    private static final int MENU_RELOAD = 2;
    private static final int MENU_DARK = 3;
    private static final int MENU_RESULT = 4;
    private static final int MENU_TRACKERS = 5;
    private static final int MENU_UPDATE = 6;
    private static final int REQ_FILE = 1001;
    private static final int REQ_WEB_PERMISSIONS = 1002;
    private static final int REQ_STORAGE = 1003;
    private static final long MAX_BLOB_BYTES = 100L * 1024L * 1024L;

    private WebView webView;
    private ProgressBar progressBar;
    private View errorView;
    private TextView errorTitleView;
    private TextView errorMessageView;
    private Button retryButton;
    private FrameLayout rootView;
    private TextView menuButton;
    private ValueCallback<Uri[]> filePathCallback;
    private PermissionRequest pendingPermissionRequest;
    private PendingDownload pendingDownload;

    private volatile String lastHost = "";
    private volatile String lastUrl = START_URL;
    private String mobileUserAgent = "";
    private boolean hasError = false;
    private boolean pageLoading = false;
    private boolean desktopMode = false;
    private boolean darkMode = false;
    private boolean blockTrackers = true;
    private boolean updateChecking = false;
    private float menuXFrac = 1f;
    private float menuYFrac = 0f;
    private String darkModeCss;
    private String mobileCss;
    private String mobileJs;

    private static final class PendingDownload {
        final String url;
        final String userAgent;
        final String contentDisposition;
        final String mimeType;

        PendingDownload(String url, String userAgent, String contentDisposition, String mimeType) {
            this.url = url;
            this.userAgent = userAgent;
            this.contentDisposition = contentDisposition;
            this.mimeType = mimeType;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        loadPreferences();
        configureSystemBars();
        buildUi();
        configureWebView();

        if (savedInstanceState != null && webView.restoreState(savedInstanceState) != null) {
            // Restored the previous page and history.
        } else {
            webView.loadUrl(START_URL);
        }
    }

    private void configureSystemBars() {
        Window window = getWindow();
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        int barColor = themeBackground();
        window.setStatusBarColor(barColor);
        window.setNavigationBarColor(barColor);

        int flags = window.getDecorView().getSystemUiVisibility();
        if (darkMode) {
            flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
        }
        window.getDecorView().setSystemUiVisibility(flags);
    }

    private int themeBackground() {
        return darkMode ? getColor(R.color.dark_background) : Color.WHITE;
    }

    private int themeAccent() {
        return getColor(darkMode ? R.color.dark_accent : R.color.brand_blue);
    }

    private void buildUi() {
        rootView = new FrameLayout(this);
        FrameLayout root = rootView;
        root.setBackgroundColor(themeBackground());

        webView = new WebView(this);
        webView.setBackgroundColor(themeBackground());
        root.addView(webView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setProgressTintList(ColorStateList.valueOf(themeAccent()));
        progressBar.setVisibility(View.GONE);
        FrameLayout.LayoutParams progressParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(3));
        progressParams.gravity = Gravity.TOP;
        root.addView(progressBar, progressParams);

        errorView = buildErrorView();
        errorView.setVisibility(View.GONE);
        root.addView(errorView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        styleErrorView();

        menuButton = buildMenuButton();
        FrameLayout.LayoutParams menuParams = new FrameLayout.LayoutParams(dp(44), dp(44));
        menuParams.gravity = Gravity.TOP | Gravity.END;
        menuParams.setMargins(0, dp(12), dp(12), 0);
        root.addView(menuButton, menuParams);

        root.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            if (right - left > 0 && bottom - top > 0) {
                applyMenuPosition();
            }
        });

        setContentView(root);
    }

    private void loadPreferences() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        desktopMode = prefs.getBoolean(PREF_DESKTOP_MODE, false);
        darkMode = prefs.getBoolean(PREF_DARK_MODE, false);
        blockTrackers = prefs.getBoolean(PREF_BLOCK_TRACKERS, true);
        menuXFrac = clamp01(prefs.getFloat(PREF_MENU_X, 1f));
        menuYFrac = clamp01(prefs.getFloat(PREF_MENU_Y, 0f));
    }

    private static float clamp01(float value) {
        return Math.max(0f, Math.min(1f, value));
    }

    private TextView buildMenuButton() {
        TextView button = new TextView(this);
        button.setText("\u22ee");
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f);
        button.setGravity(Gravity.CENTER);
        button.setIncludeFontPadding(false);
        button.setPadding(0, 0, 0, dp(3));
        button.setClickable(true);
        button.setFocusable(true);
        button.setElevation(dp(6));
        button.setOnClickListener(this::showDesktopMenu);
        button.setAlpha(MENU_IDLE_ALPHA);
        setupMenuDrag(button);
        styleMenuButton(button);
        return button;
    }

    private void styleMenuButton(TextView button) {
        if (button == null) {
            return;
        }
        GradientDrawable background = new GradientDrawable();
        background.setShape(GradientDrawable.OVAL);
        if (desktopMode) {
            background.setColor(getColor(R.color.brand_blue));
            button.setTextColor(Color.WHITE);
        } else if (darkMode) {
            background.setColor(getColor(R.color.dark_surface));
            background.setStroke(dp(1), getColor(R.color.dark_border));
            button.setTextColor(getColor(R.color.dark_text_primary));
        } else {
            background.setColor(Color.argb(235, 255, 255, 255));
            background.setStroke(dp(1), Color.parseColor("#D6E4FA"));
            button.setTextColor(getColor(R.color.brand_blue));
        }
        button.setBackground(background);
        String label = getString(R.string.menu) + ", " + getString(R.string.menu_drag_hint);
        if (desktopMode) {
            label += " - " + getString(R.string.desktop_mode_on);
        }
        if (darkMode) {
            label += " - " + getString(R.string.dark_mode_on);
        }
        button.setContentDescription(label);
    }

    private void setupMenuDrag(final TextView button) {
        final int touchSlop = ViewConfiguration.get(this).getScaledTouchSlop();
        button.setOnTouchListener(new View.OnTouchListener() {
            private float downRawX;
            private float downRawY;
            private float startTx;
            private float startTy;
            private boolean moved;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        downRawX = event.getRawX();
                        downRawY = event.getRawY();
                        startTx = v.getTranslationX();
                        startTy = v.getTranslationY();
                        moved = false;
                        v.setAlpha(1f);
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        float dx = event.getRawX() - downRawX;
                        float dy = event.getRawY() - downRawY;
                        if (!moved && Math.hypot(dx, dy) > touchSlop) {
                            moved = true;
                        }
                        if (moved) {
                            v.setTranslationX(clampMenuX(startTx + dx));
                            v.setTranslationY(clampMenuY(startTy + dy));
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (moved) {
                            saveMenuPosition();
                        } else {
                            v.performClick();
                        }
                        v.setAlpha(MENU_IDLE_ALPHA);
                        return true;
                    case MotionEvent.ACTION_CANCEL:
                        if (moved) {
                            saveMenuPosition();
                        }
                        v.setAlpha(MENU_IDLE_ALPHA);
                        return true;
                    default:
                        return false;
                }
            }
        });
    }

    private float clampMenuX(float tx) {
        if (rootView == null || menuButton == null) {
            return tx;
        }
        int rootWidth = rootView.getWidth();
        int buttonWidth = menuButton.getWidth();
        if (rootWidth <= 0 || buttonWidth <= 0) {
            return tx;
        }
        int margin = dp(MENU_MARGIN_DP);
        int baseLeft = menuButton.getLeft();
        float min = margin - baseLeft;
        float max = rootWidth - margin - buttonWidth - baseLeft;
        if (max < min) {
            return min;
        }
        return Math.max(min, Math.min(max, tx));
    }

    private float clampMenuY(float ty) {
        if (rootView == null || menuButton == null) {
            return ty;
        }
        int rootHeight = rootView.getHeight();
        int buttonHeight = menuButton.getHeight();
        if (rootHeight <= 0 || buttonHeight <= 0) {
            return ty;
        }
        int margin = dp(MENU_MARGIN_DP);
        int baseTop = menuButton.getTop();
        float min = margin - baseTop;
        float max = rootHeight - margin - buttonHeight - baseTop;
        if (max < min) {
            return min;
        }
        return Math.max(min, Math.min(max, ty));
    }

    private void applyMenuPosition() {
        if (rootView == null || menuButton == null) {
            return;
        }
        int rootWidth = rootView.getWidth();
        int rootHeight = rootView.getHeight();
        int buttonWidth = menuButton.getWidth();
        int buttonHeight = menuButton.getHeight();
        if (rootWidth <= 0 || rootHeight <= 0 || buttonWidth <= 0 || buttonHeight <= 0) {
            return;
        }
        int margin = dp(MENU_MARGIN_DP);
        int availableWidth = Math.max(0, rootWidth - buttonWidth - margin * 2);
        int availableHeight = Math.max(0, rootHeight - buttonHeight - margin * 2);
        float desiredLeft = margin + clamp01(menuXFrac) * availableWidth;
        float desiredTop = margin + clamp01(menuYFrac) * availableHeight;
        menuButton.setTranslationX(clampMenuX(desiredLeft - menuButton.getLeft()));
        menuButton.setTranslationY(clampMenuY(desiredTop - menuButton.getTop()));
    }

    private void saveMenuPosition() {
        if (rootView == null || menuButton == null) {
            return;
        }
        int rootWidth = rootView.getWidth();
        int rootHeight = rootView.getHeight();
        int buttonWidth = menuButton.getWidth();
        int buttonHeight = menuButton.getHeight();
        if (rootWidth <= 0 || rootHeight <= 0 || buttonWidth <= 0 || buttonHeight <= 0) {
            return;
        }
        int margin = dp(MENU_MARGIN_DP);
        int availableWidth = Math.max(0, rootWidth - buttonWidth - margin * 2);
        int availableHeight = Math.max(0, rootHeight - buttonHeight - margin * 2);
        float visualLeft = menuButton.getLeft() + menuButton.getTranslationX();
        float visualTop = menuButton.getTop() + menuButton.getTranslationY();
        menuXFrac = availableWidth > 0 ? clamp01((visualLeft - margin) / availableWidth) : 0f;
        menuYFrac = availableHeight > 0 ? clamp01((visualTop - margin) / availableHeight) : 0f;
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putFloat(PREF_MENU_X, menuXFrac)
                .putFloat(PREF_MENU_Y, menuYFrac)
                .apply();
    }

    private void showDesktopMenu(View anchor) {
        if (desktopMode || webView == null) {
            showDesktopMenuPopup(anchor, 0);
            return;
        }
        String js = "(function(){"
                + "var a=window.__teraResult;"
                + "return a&&a.hasPanel()?(a.isOpen()?2:1):0;"
                + "})();";
        webView.evaluateJavascript(js, value -> {
            int resultState = 0;
            try {
                resultState = Integer.parseInt(value);
            } catch (Exception ignored) {
                // Page is not ready or does not have a result panel.
            }
            showDesktopMenuPopup(anchor, resultState);
        });
    }

    private void showDesktopMenuPopup(View anchor, int resultState) {
        Context menuContext = new ContextThemeWrapper(this,
                darkMode ? android.R.style.Theme_Material : android.R.style.Theme_Material_Light);
        PopupMenu popup = new PopupMenu(menuContext, anchor);
        Menu menu = popup.getMenu();
        if (resultState > 0) {
            int resultLabel = resultState == 2 ? R.string.close_file : R.string.view_file;
            menu.add(Menu.NONE, MENU_RESULT, 0, resultLabel);
        }
        MenuItem desktopItem = menu.add(Menu.NONE, MENU_DESKTOP, 1, R.string.desktop_mode);
        desktopItem.setCheckable(true);
        desktopItem.setChecked(desktopMode);
        MenuItem darkItem = menu.add(Menu.NONE, MENU_DARK, 2, R.string.dark_mode);
        darkItem.setCheckable(true);
        darkItem.setChecked(darkMode);
        MenuItem trackerItem = menu.add(Menu.NONE, MENU_TRACKERS, 3, R.string.block_trackers);
        trackerItem.setCheckable(true);
        trackerItem.setChecked(blockTrackers);
        menu.add(Menu.NONE, MENU_RELOAD, 4, R.string.reload);
        menu.add(Menu.NONE, MENU_UPDATE, 5, R.string.check_update);
        popup.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == MENU_RESULT) {
                if (webView != null) {
                    String js = "(function(){"
                            + "var a=window.__teraResult;"
                            + "if(!a)return false;"
                            + "return a.isOpen()?a.close():a.open();"
                            + "})();";
                    webView.evaluateJavascript(js, null);
                }
                return true;
            }
            if (item.getItemId() == MENU_DESKTOP) {
                setDesktopMode(!desktopMode);
                return true;
            }
            if (item.getItemId() == MENU_DARK) {
                setDarkMode(!darkMode);
                return true;
            }
            if (item.getItemId() == MENU_TRACKERS) {
                setBlockTrackers(!blockTrackers);
                return true;
            }
            if (item.getItemId() == MENU_RELOAD) {
                reloadCurrentPage();
                return true;
            }
            if (item.getItemId() == MENU_UPDATE) {
                checkForUpdates();
                return true;
            }
            return false;
        });
        popup.show();
    }

    private void setBlockTrackers(boolean enabled) {
        if (blockTrackers == enabled) {
            return;
        }
        blockTrackers = enabled;
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putBoolean(PREF_BLOCK_TRACKERS, blockTrackers)
                .apply();
        toast(blockTrackers ? R.string.block_trackers_on : R.string.block_trackers_off);
    }

    private String currentVersionName() {
        try {
            String name = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            return name == null ? "" : name;
        } catch (Exception e) {
            return "";
        }
    }

    private static int compareVersions(String left, String right) {
        String[] a = left.replaceAll("[^0-9.]", "").split("\\.");
        String[] b = right.replaceAll("[^0-9.]", "").split("\\.");
        int count = Math.max(a.length, b.length);
        for (int i = 0; i < count; i++) {
            int x = 0;
            int y = 0;
            try {
                if (i < a.length && !a[i].isEmpty()) x = Integer.parseInt(a[i]);
            } catch (Exception ignored) {
                x = 0;
            }
            try {
                if (i < b.length && !b[i].isEmpty()) y = Integer.parseInt(b[i]);
            } catch (Exception ignored) {
                y = 0;
            }
            if (x != y) return x < y ? -1 : 1;
        }
        return 0;
    }

    private void checkForUpdates() {
        if (updateChecking) return;
        updateChecking = true;
        toast(R.string.checking_update);
        new Thread(() -> {
            String latestTag = null;
            String assetUrl = "";
            String releaseUrl = "https://github.com/bangbung2/Tera-Ai/releases/latest";
            HttpURLConnection connection = null;
            try {
                URL url = new URL("https://api.github.com/repos/bangbung2/Tera-Ai/releases/latest");
                connection = (HttpURLConnection) url.openConnection();
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);
                connection.setRequestProperty("Accept", "application/vnd.github+json");
                connection.setRequestProperty("User-Agent", "TeraAI-Android/" + currentVersionName());
                if (connection.getResponseCode() == HttpURLConnection.HTTP_OK) {
                    StringBuilder builder = new StringBuilder();
                    try (BufferedReader reader = new BufferedReader(
                            new InputStreamReader(connection.getInputStream(), "UTF-8"))) {
                        String line;
                        while ((line = reader.readLine()) != null) builder.append(line);
                    }
                    JSONObject json = new JSONObject(builder.toString());
                    latestTag = json.optString("tag_name", "");
                    String html = json.optString("html_url", "");
                    if (!html.isEmpty()) releaseUrl = html;
                    JSONArray assets = json.optJSONArray("assets");
                    if (assets != null) {
                        for (int i = 0; i < assets.length(); i++) {
                            JSONObject asset = assets.optJSONObject(i);
                            if (asset == null) continue;
                            String name = asset.optString("name", "");
                            String assetDownloadUrl = asset.optString("browser_download_url", "");
                            if (!assetDownloadUrl.isEmpty() && name.toLowerCase(Locale.US).endsWith(".apk")) {
                                assetUrl = assetDownloadUrl;
                                break;
                            }
                        }
                    }
                }
            } catch (Exception ignored) {
                latestTag = null;
            } finally {
                if (connection != null) connection.disconnect();
            }
            final String tag = latestTag;
            final String link = releaseUrl;
            final String apkUrl = assetUrl;
            runOnUiThread(() -> {
                updateChecking = false;
                if (tag == null || tag.isEmpty()) {
                    toast(R.string.update_check_failed);
                    return;
                }
                String current = currentVersionName();
                if (compareVersions(tag, current) <= 0) {
                    toast(getString(R.string.up_to_date) + " (" + current + ")");
                    return;
                }
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle(R.string.update_available)
                        .setMessage(getString(R.string.update_available_message, tag))
                        .setPositiveButton(R.string.download_update, (dialog, which) -> {
                            if (!apkUrl.isEmpty()) {
                                handleDownload(apkUrl, "TeraAI-Android/" + currentVersionName(), null,
                                        "application/vnd.android.package-archive");
                            } else {
                                openExternal(Uri.parse(link));
                            }
                        })
                        .setNegativeButton(R.string.later, null)
                        .show();
            });
        }, "tera-update-check").start();
    }

    private void setDarkMode(boolean enabled) {
        if (darkMode == enabled) {
            return;
        }
        darkMode = enabled;
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putBoolean(PREF_DARK_MODE, darkMode)
                .apply();
        applyTheme();
        applyDarkModeToPage(webView);
        toast(darkMode ? R.string.dark_mode_on : R.string.dark_mode_off);
    }

    private void applyTheme() {
        int background = themeBackground();
        if (rootView != null) {
            rootView.setBackgroundColor(background);
        }
        if (webView != null) {
            webView.setBackgroundColor(background);
        }
        if (progressBar != null) {
            progressBar.setProgressTintList(ColorStateList.valueOf(themeAccent()));
        }
        configureSystemBars();
        styleMenuButton(menuButton);
        styleErrorView();
    }

    private void styleErrorView() {
        if (errorView == null) {
            return;
        }
        errorView.setBackgroundColor(themeBackground());
        if (errorTitleView != null) {
            errorTitleView.setTextColor(darkMode
                    ? getColor(R.color.dark_text_primary)
                    : getColor(R.color.text_primary));
        }
        if (errorMessageView != null) {
            errorMessageView.setTextColor(darkMode
                    ? getColor(R.color.dark_text_secondary)
                    : getColor(R.color.text_secondary));
        }
        if (retryButton != null) {
            retryButton.setBackgroundTintList(ColorStateList.valueOf(themeAccent()));
            retryButton.setTextColor(darkMode ? getColor(R.color.dark_background) : Color.WHITE);
        }
    }

    private void setDesktopMode(boolean enabled) {
        if (desktopMode == enabled) {
            return;
        }
        desktopMode = enabled;
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putBoolean(PREF_DESKTOP_MODE, desktopMode)
                .apply();
        applyDesktopWebSettings();
        styleMenuButton(menuButton);
        toast(desktopMode ? R.string.desktop_mode_on : R.string.desktop_mode_off);
        reloadCurrentPage();
    }

    private void reloadCurrentPage() {
        if (webView == null) {
            return;
        }
        String target = webView.getUrl();
        if (target == null || target.trim().isEmpty() || target.startsWith("about:")) {
            target = (lastUrl == null || lastUrl.trim().isEmpty()) ? START_URL : lastUrl;
        }
        webView.loadUrl(target);
    }

    private void applyDesktopWebSettings() {
        if (webView == null) {
            return;
        }
        WebSettings settings = webView.getSettings();
        if (mobileUserAgent == null || mobileUserAgent.isEmpty()) {
            String current = settings.getUserAgentString();
            if (current == null) {
                current = "";
            }
            if (!current.contains("TeraAIWebApp/1.0")) {
                current += " TeraAIWebApp/1.0";
            }
            mobileUserAgent = current;
        }
        settings.setUserAgentString(desktopMode ? DESKTOP_USER_AGENT : mobileUserAgent);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        settings.setSupportZoom(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);
    }

    private void applyDesktopViewport(WebView view) {
        if (view == null || !desktopMode) {
            return;
        }
        String js = "(function(){"
                + "var m=document.querySelector('meta[name=\"viewport\"]');"
                + "if(!m){m=document.createElement('meta');m.setAttribute('name','viewport');document.head.appendChild(m);}"
                + "m.setAttribute('content','width=1280, maximum-scale=5, user-scalable=yes');"
                + "document.documentElement.style.setProperty('min-width','1280px','important');"
                + "if(document.body){document.body.style.setProperty('min-width','1280px','important');}"
                + "window.dispatchEvent(new Event('resize'));"
                + "})();";
        view.evaluateJavascript(js, null);
    }

    private String getDarkModeCss() {
        if (darkModeCss != null) {
            return darkModeCss;
        }
        try (InputStream input = getResources().openRawResource(R.raw.tera_dark)) {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int read;
            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
            darkModeCss = output.toString("UTF-8");
        } catch (Exception e) {
            darkModeCss = "";
        }
        return darkModeCss;
    }

    private String getMobileCss() {
        if (mobileCss != null) {
            return mobileCss;
        }
        try (InputStream input = getResources().openRawResource(R.raw.tera_mobile)) {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int read;
            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
            mobileCss = output.toString("UTF-8");
        } catch (Exception e) {
            mobileCss = "";
        }
        return mobileCss;
    }

    private String getMobileJs() {
        if (mobileJs != null) {
            return mobileJs;
        }
        try (InputStream input = getResources().openRawResource(R.raw.tera_mobile_js)) {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int read;
            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
            mobileJs = output.toString("UTF-8");
        } catch (Exception e) {
            mobileJs = "";
        }
        return mobileJs;
    }

    private void applyDarkModeToPage(WebView view) {
        if (view == null) {
            return;
        }
        String mobileJsCode = "(function(){"
                + "var id='tera-ai-mobile-style';"
                + "var s=document.getElementById(id);"
                + "if(!s){s=document.createElement('style');s.id=id;(document.head||document.documentElement).appendChild(s);}"
                + "s.textContent=" + JSONObject.quote(getMobileCss()) + ";"
                + "})();";
        view.evaluateJavascript(mobileJsCode, null);
        String mobileLayoutJs = "(function(){var desktop=" + (desktopMode ? "true" : "false") + ";"
                + getMobileJs() + "})();";
        view.evaluateJavascript(mobileLayoutJs, null);
        String js;
        if (darkMode) {
            js = "(function(){"
                    + "var id='tera-ai-dark-style';"
                    + "var s=document.getElementById(id);"
                    + "if(!s){s=document.createElement('style');s.id=id;(document.head||document.documentElement).appendChild(s);}"
                    + "s.textContent=" + JSONObject.quote(getDarkModeCss()) + ";"
                    + "document.documentElement.classList.add('tera-dark');"
                    + "})();";
        } else {
            js = "(function(){"
                    + "document.documentElement.classList.remove('tera-dark');"
                    + "var s=document.getElementById('tera-ai-dark-style');"
                    + "if(s&&s.parentNode){s.parentNode.removeChild(s);}"
                    + "})();";
        }
        view.evaluateJavascript(js, null);
    }

    private View buildErrorView() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(dp(32), dp(32), dp(32), dp(32));
        layout.setBackgroundColor(themeBackground());
        layout.setClickable(true);

        errorTitleView = new TextView(this);
        errorTitleView.setText(R.string.error_title);
        errorTitleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f);
        errorTitleView.setTextColor(darkMode
                ? getColor(R.color.dark_text_primary)
                : getColor(R.color.text_primary));
        errorTitleView.setGravity(Gravity.CENTER);
        errorTitleView.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        layout.addView(errorTitleView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        errorMessageView = new TextView(this);
        errorMessageView.setText(R.string.error_message);
        errorMessageView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        errorMessageView.setTextColor(darkMode
                ? getColor(R.color.dark_text_secondary)
                : getColor(R.color.text_secondary));
        errorMessageView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams messageParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        messageParams.topMargin = dp(10);
        layout.addView(errorMessageView, messageParams);

        retryButton = new Button(this);
        retryButton.setText(R.string.retry);
        retryButton.setAllCaps(false);
        retryButton.setTextColor(darkMode ? getColor(R.color.dark_background) : Color.WHITE);
        retryButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        retryButton.setBackgroundTintList(ColorStateList.valueOf(themeAccent()));
        retryButton.setOnClickListener(v -> {
            hideError();
            String target = (lastUrl == null || lastUrl.trim().isEmpty()) ? START_URL : lastUrl;
            webView.loadUrl(target);
        });
        LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        buttonParams.topMargin = dp(22);
        layout.addView(retryButton, buttonParams);

        return layout;
    }

    private void configureWebView() {
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setJavaScriptCanOpenWindowsAutomatically(true);
        settings.setSupportMultipleWindows(false);
        settings.setLoadsImagesAutomatically(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setSupportZoom(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        mobileUserAgent = settings.getUserAgentString() + " TeraAIWebApp/1.0";
        applyDesktopWebSettings();

        CookieManager cookies = CookieManager.getInstance();
        cookies.setAcceptCookie(true);
        cookies.setAcceptThirdPartyCookies(webView, true);

        webView.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        webView.addJavascriptInterface(new BlobBridge(), "TeraAIDownload");
        webView.setWebViewClient(new TeraWebViewClient());
        webView.setWebChromeClient(new TeraWebChromeClient());
        webView.setDownloadListener((url, userAgent, contentDisposition, mimetype, contentLength) ->
                handleDownload(url, userAgent, contentDisposition, mimetype));
    }

    private static boolean isTrackerRequest(Uri uri) {
        if (uri == null) return false;
        String host = uri.getHost();
        if (host == null) return false;
        host = host.toLowerCase(Locale.US);
        if ("snap.licdn.com".equals(host)
                || "px.ads.linkedin.com".equals(host)
                || "px.licdn.com".equals(host)
                || "ct.pinterest.com".equals(host)
                || "bat.bing.com".equals(host)
                || "analytics.tiktok.com".equals(host)) {
            return true;
        }
        String path = uri.getPath();
        path = path == null ? "" : path;
        if ("www.linkedin.com".equals(host) || "linkedin.com".equals(host)) {
            return path.startsWith("/px/") || path.startsWith("/li.lms-analytics/");
        }
        // Facebook pixel only; leave the rest of facebook.com alone so login
        // and share flows keep working.
        return "www.facebook.com".equals(host) && path.startsWith("/tr");
    }

    private final class TeraWebViewClient extends WebViewClient {

        @Override
        public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
            if (blockTrackers && request != null && isTrackerRequest(request.getUrl())) {
                // Drop LinkedIn Insight Tag telemetry (the click tracking seen in
                // the network sniff) without touching the page's own requests.
                Map<String, String> headers = new HashMap<>();
                headers.put("Cache-Control", "no-store");
                return new WebResourceResponse("text/plain", "utf-8", 204, "No Content",
                        headers, new ByteArrayInputStream(new byte[0]));
            }
            return null;
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            Uri uri = request.getUrl();
            if (uri == null) {
                return false;
            }
            String scheme = uri.getScheme();
            scheme = scheme == null ? "" : scheme.toLowerCase(Locale.US);
            if ("http".equals(scheme) || "https".equals(scheme)
                    || "about".equals(scheme) || "blob".equals(scheme)
                    || "data".equals(scheme)) {
                return false;
            }
            openExternal(uri);
            return true;
        }

        @Override
        public void onPageStarted(WebView view, String url, Bitmap favicon) {
            pageLoading = true;
            hasError = false;
            progressBar.setVisibility(View.VISIBLE);
            progressBar.setProgress(0);
            hideError();
            if (url != null) {
                lastUrl = url;
                try {
                    String host = Uri.parse(url).getHost();
                    lastHost = host == null ? "" : host.toLowerCase(Locale.US);
                } catch (Exception ignored) {
                    lastHost = "";
                }
            }
        }

        @Override
        public void onPageFinished(WebView view, String url) {
            pageLoading = false;
            if (!hasError) {
                progressBar.setVisibility(View.GONE);
                hideError();
            }
            if (desktopMode) {
                applyDesktopViewport(view);
            }
            applyDarkModeToPage(view);
            CookieManager.getInstance().flush();
        }

        @Override
        public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
            if (request != null && request.isForMainFrame()) {
                showError();
            }
        }

        @Override
        @SuppressWarnings("deprecation")
        public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
            if (failingUrl != null && failingUrl.equals(view.getUrl())) {
                showError();
            }
        }
    }

    private final class TeraWebChromeClient extends WebChromeClient {

        @Override
        public void onProgressChanged(WebView view, int newProgress) {
            progressBar.setProgress(newProgress);
            if (newProgress >= 100 && !pageLoading) {
                progressBar.setVisibility(View.GONE);
            } else if (newProgress < 100) {
                progressBar.setVisibility(View.VISIBLE);
            }
        }

        @Override
        public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback,
                                         FileChooserParams params) {
            if (callback == null) {
                return false;
            }
            if (filePathCallback != null) {
                filePathCallback.onReceiveValue(null);
                filePathCallback = null;
            }
            filePathCallback = callback;

            // Always use a generic, openable document picker. The web page's
            // accept list mixes extensions and MIME types; passing that list
            // to Android's DocumentsUI hides most files. Let the page validate
            // the chosen file instead.
            Intent intent = buildFileChooserIntent(params, Intent.ACTION_OPEN_DOCUMENT);
            try {
                startActivityForResult(intent, REQ_FILE);
                return true;
            } catch (ActivityNotFoundException e) {
                // Some very old/OEM pickers do not expose ACTION_OPEN_DOCUMENT.
                try {
                    startActivityForResult(
                            buildFileChooserIntent(params, Intent.ACTION_GET_CONTENT),
                            REQ_FILE);
                    return true;
                } catch (Exception ignored) {
                    // Fall through to the error message below.
                }
            } catch (Exception ignored) {
                // Fall through to the error message below.
            }

            filePathCallback = null;
            callback.onReceiveValue(null);
            toast(R.string.no_app);
            return false;
        }

        @Override
        public void onPermissionRequest(PermissionRequest request) {
            handleWebPermissionRequest(request);
        }

        @Override
        public void onPermissionRequestCanceled(PermissionRequest request) {
            if (pendingPermissionRequest == request) {
                pendingPermissionRequest = null;
            }
        }

        @Override
        public void onGeolocationPermissionsShowPrompt(String origin,
                                                       GeolocationPermissions.Callback callback) {
            callback.invoke(origin, false, false);
        }
    }

    private Intent buildFileChooserIntent(WebChromeClient.FileChooserParams params, String action) {
        Intent intent = new Intent(action);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        boolean multiple = false;
        try {
            multiple = params != null
                    && params.getMode() == WebChromeClient.FileChooserParams.MODE_OPEN_MULTIPLE;
        } catch (Exception ignored) {
            multiple = false;
        }
        if (multiple) {
            intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        }
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        if (Intent.ACTION_OPEN_DOCUMENT.equals(action)) {
            intent.addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        }
        return intent;
    }

    private Uri[] extractFileChooserUris(Intent data) {
        if (data == null) {
            return null;
        }
        ArrayList<Uri> uris = new ArrayList<>();
        ClipData clip = data.getClipData();
        if (clip != null) {
            for (int i = 0; i < clip.getItemCount(); i++) {
                Uri uri = clip.getItemAt(i).getUri();
                if (uri != null && !uris.contains(uri)) {
                    uris.add(uri);
                }
            }
        }
        if (uris.isEmpty()) {
            Uri uri = data.getData();
            if (uri != null) {
                uris.add(uri);
            }
        }
        if (uris.isEmpty()) {
            return null;
        }
        return uris.toArray(new Uri[0]);
    }

    private void persistReadPermission(Uri uri) {
        if (uri == null) {
            return;
        }
        try {
            getContentResolver().takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (Exception ignored) {
            // ACTION_GET_CONTENT results are temporary but still readable now.
        }
    }

    private void handleWebPermissionRequest(PermissionRequest request) {
        if (pendingPermissionRequest != null) {
            pendingPermissionRequest.deny();
            pendingPermissionRequest = null;
        }

        List<String> missing = new ArrayList<>();
        for (String resource : request.getResources()) {
            if (PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(resource)) {
                if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED
                        && !missing.contains(Manifest.permission.CAMERA)) {
                    missing.add(Manifest.permission.CAMERA);
                }
            } else if (PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(resource)) {
                if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED
                        && !missing.contains(Manifest.permission.RECORD_AUDIO)) {
                    missing.add(Manifest.permission.RECORD_AUDIO);
                }
            }
        }

        if (missing.isEmpty()) {
            request.grant(request.getResources());
            return;
        }

        pendingPermissionRequest = request;
        requestPermissions(missing.toArray(new String[0]), REQ_WEB_PERMISSIONS);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == REQ_WEB_PERMISSIONS && pendingPermissionRequest != null) {
            boolean allGranted = permissions.length > 0;
            for (String permission : permissions) {
                if (checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
                    allGranted = false;
                    break;
                }
            }
            if (allGranted) {
                pendingPermissionRequest.grant(pendingPermissionRequest.getResources());
            } else {
                pendingPermissionRequest.deny();
                toast(R.string.permission_denied);
            }
            pendingPermissionRequest = null;
            return;
        }

        if (requestCode == REQ_STORAGE && pendingDownload != null) {
            PendingDownload download = pendingDownload;
            pendingDownload = null;
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q
                    && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    == PackageManager.PERMISSION_GRANTED) {
                startHttpDownload(download.url, download.userAgent,
                        download.contentDisposition, download.mimeType);
            } else {
                toast(R.string.storage_needed);
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == REQ_FILE) {
            ValueCallback<Uri[]> callback = filePathCallback;
            filePathCallback = null;
            if (callback == null) {
                super.onActivityResult(requestCode, resultCode, data);
                return;
            }
            Uri[] results = null;
            if (resultCode == RESULT_OK) {
                results = extractFileChooserUris(data);
                if (results == null) {
                    try {
                        results = WebChromeClient.FileChooserParams.parseResult(resultCode, data);
                    } catch (Exception ignored) {
                        results = null;
                    }
                }
                if (results != null) {
                    for (Uri uri : results) {
                        persistReadPermission(uri);
                    }
                }
            }
            callback.onReceiveValue(results);
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    private void handleDownload(String url, String userAgent, String contentDisposition, String mimeType) {
        if (url == null || url.trim().isEmpty()) {
            return;
        }
        if (url.startsWith("data:")) {
            new BlobBridge().save(url, mimeType);
            return;
        }
        if (url.startsWith("blob:")) {
            downloadBlob(url, mimeType);
            return;
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q
                && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            pendingDownload = new PendingDownload(url, userAgent, contentDisposition, mimeType);
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQ_STORAGE);
            return;
        }
        startHttpDownload(url, userAgent, contentDisposition, mimeType);
    }

    private void startHttpDownload(String url, String userAgent, String contentDisposition, String mimeType) {
        try {
            String filename = URLUtil.guessFileName(url, contentDisposition, mimeType);
            if (filename == null || filename.trim().isEmpty()) {
                filename = "TeraAI-download";
            }
            filename = filename.replaceAll("[\\\\/:*?\"<>|]", "_");

            DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url));
            if (mimeType != null && !mimeType.isEmpty()) {
                request.setMimeType(mimeType);
            }
            if (userAgent != null && !userAgent.isEmpty()) {
                request.addRequestHeader("User-Agent", userAgent);
            }
            String downloadHost = Uri.parse(url).getHost();
            downloadHost = downloadHost == null ? "" : downloadHost.toLowerCase(Locale.US);
            boolean siteDownload = downloadHost.equals("terabox.com")
                    || downloadHost.endsWith(".terabox.com");
            if (siteDownload) {
                String cookie = CookieManager.getInstance().getCookie(url);
                if (cookie != null && !cookie.isEmpty()) {
                    request.addRequestHeader("Cookie", cookie);
                }
                if (webView != null && webView.getUrl() != null) {
                    request.addRequestHeader("Referer", webView.getUrl());
                }
            }
            request.setTitle(filename);
            request.setDescription(getString(R.string.app_name));
            request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, filename);

            DownloadManager manager = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            if (manager == null) {
                toast(R.string.download_failed);
                return;
            }
            manager.enqueue(request);
            toast(getString(R.string.download_started) + " " + filename);
        } catch (Exception e) {
            toast(R.string.download_failed);
        }
    }

    private void downloadBlob(String url, String mimeType) {
        String js = "(function(){try{fetch(" + JSONObject.quote(url)
                + ").then(function(r){return r.blob();}).then(function(b){var fr=new FileReader();"
                + "fr.onload=function(){TeraAIDownload.save(fr.result,b.type||"
                + JSONObject.quote(mimeType == null ? "" : mimeType)
                + ");};fr.readAsDataURL(b);}).catch(function(e){TeraAIDownload.fail(String(e));});}"
                + "catch(e){TeraAIDownload.fail(String(e));}})();";
        if (webView != null) {
            webView.evaluateJavascript(js, null);
        }
    }

    private final class BlobBridge {

        @JavascriptInterface
        public void save(String dataUrl, String mimeType) {
            saveDataUrl(dataUrl, mimeType);
        }

        @JavascriptInterface
        public void fail(String message) {
            postToast(getString(R.string.download_failed));
        }
    }

    private void saveDataUrl(String dataUrl, String mimeType) {
        if (!isTrustedHost(lastHost)) {
            postToast(getString(R.string.download_failed));
            return;
        }
        if (dataUrl == null || !dataUrl.startsWith("data:")) {
            postToast(getString(R.string.download_failed));
            return;
        }

        int comma = dataUrl.indexOf(',');
        if (comma < 0) {
            postToast(getString(R.string.download_failed));
            return;
        }
        String meta = dataUrl.substring(5, comma);
        if (!meta.toLowerCase(Locale.US).contains(";base64")) {
            postToast(getString(R.string.download_failed));
            return;
        }
        String headerMime = meta.split(";")[0].trim();
        String actualMime = headerMime;
        if (actualMime.isEmpty() || "application/octet-stream".equalsIgnoreCase(actualMime)) {
            if (mimeType != null && !mimeType.isEmpty()) {
                actualMime = mimeType;
            }
        }
        if (actualMime.isEmpty()) {
            actualMime = "application/octet-stream";
        }

        byte[] bytes;
        try {
            bytes = Base64.decode(dataUrl.substring(comma + 1), Base64.DEFAULT);
        } catch (Exception e) {
            postToast(getString(R.string.download_failed));
            return;
        }
        if (bytes.length == 0 || bytes.length > MAX_BLOB_BYTES) {
            postToast(getString(R.string.download_failed));
            return;
        }

        String extension = extensionForMime(actualMime);
        String filename = "TeraAI-" + new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date())
                + "." + extension;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContentValues values = new ContentValues();
            values.put(MediaStore.Downloads.DISPLAY_NAME, filename);
            values.put(MediaStore.Downloads.MIME_TYPE, actualMime);
            values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
            values.put(MediaStore.Downloads.IS_PENDING, 1);

            Uri uri;
            try {
                uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
            } catch (Exception e) {
                postToast(getString(R.string.download_failed));
                return;
            }
            if (uri == null) {
                postToast(getString(R.string.download_failed));
                return;
            }
            try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                if (out == null) {
                    throw new IllegalStateException("No output stream");
                }
                out.write(bytes);
            } catch (Exception e) {
                try {
                    getContentResolver().delete(uri, null, null);
                } catch (Exception ignored) {
                }
                postToast(getString(R.string.download_failed));
                return;
            }
            values.clear();
            values.put(MediaStore.Downloads.IS_PENDING, 0);
            try {
                getContentResolver().update(uri, values, null, null);
            } catch (Exception ignored) {
            }
            postToast(getString(R.string.download_saved));
            return;
        }

        File dir = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
        if (dir == null) {
            dir = new File(getFilesDir(), "downloads");
        }
        if (!dir.exists() && !dir.mkdirs()) {
            postToast(getString(R.string.download_failed));
            return;
        }
        File file = new File(dir, filename);
        try (FileOutputStream out = new FileOutputStream(file)) {
            out.write(bytes);
            postToast("Tersimpan di " + file.getAbsolutePath());
        } catch (Exception e) {
            postToast(getString(R.string.download_failed));
        }
    }

    private boolean isTrustedHost(String host) {
        if (host == null) {
            return false;
        }
        String h = host.toLowerCase(Locale.US);
        return "terabox.com".equals(h) || h.endsWith(".terabox.com")
                || "teraboxcdn.com".equals(h) || h.endsWith(".teraboxcdn.com");
    }

    private String extensionForMime(String mime) {
        String lower = mime == null ? "" : mime.toLowerCase(Locale.US);
        if (lower.contains("pdf")) return "pdf";
        if (lower.contains("png")) return "png";
        if (lower.contains("jpeg") || lower.contains("jpg")) return "jpg";
        if (lower.contains("webp")) return "webp";
        if (lower.contains("gif")) return "gif";
        if (lower.contains("svg")) return "svg";
        if (lower.contains("markdown")) return "md";
        if (lower.contains("plain")) return "txt";
        if (lower.contains("presentationml") || lower.contains("powerpoint")) return "pptx";
        if (lower.contains("wordprocessingml") || lower.contains("msword")) return "docx";
        if (lower.contains("spreadsheetml") || lower.contains("excel")) return "xlsx";
        if (lower.contains("zip")) return "zip";
        if (lower.contains("mp4")) return "mp4";
        if (lower.contains("mpeg")) return "mp3";
        if (lower.contains("wav")) return "wav";
        if (lower.contains("json")) return "json";
        if (lower.contains("csv")) return "csv";
        return "bin";
    }

    private void openExternal(Uri uri) {
        try {
            Intent intent;
            if ("intent".equalsIgnoreCase(uri.getScheme())) {
                intent = Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME);
                intent.setComponent(null);
                intent.setSelector(null);
                if (intent.getAction() == null) {
                    intent.setAction(Intent.ACTION_VIEW);
                }
                if (!Intent.ACTION_VIEW.equals(intent.getAction())) {
                    toast(R.string.no_app);
                    return;
                }
            } else {
                intent = new Intent(Intent.ACTION_VIEW, uri);
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Exception e) {
            toast(R.string.no_app);
        }
    }

    private void showError() {
        hasError = true;
        pageLoading = false;
        progressBar.setVisibility(View.GONE);
        if (errorView != null) {
            errorView.setVisibility(View.VISIBLE);
        }
    }

    private void hideError() {
        hasError = false;
        if (errorView != null) {
            errorView.setVisibility(View.GONE);
        }
    }

    private void toast(int resId) {
        Toast.makeText(this, resId, Toast.LENGTH_SHORT).show();
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private void postToast(String message) {
        runOnUiThread(() -> Toast.makeText(this, message, Toast.LENGTH_SHORT).show());
    }

    private int dp(int value) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics());
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        if (webView != null) {
            webView.saveState(outState);
        }
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webView != null) {
            webView.onResume();
        }
    }

    @Override
    protected void onPause() {
        if (webView != null) {
            webView.onPause();
        }
        CookieManager.getInstance().flush();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (filePathCallback != null) {
            filePathCallback.onReceiveValue(null);
            filePathCallback = null;
        }
        if (webView != null) {
            webView.stopLoading();
            webView.setWebChromeClient(null);
            webView.setWebViewClient(null);
            webView.loadUrl("about:blank");
            webView.removeAllViews();
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
