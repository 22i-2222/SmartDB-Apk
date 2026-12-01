package com.smartdb.app;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.webkit.DownloadListener;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Smart DB.
 *
 * The whole dashboard already exists as a web page served by the laptop, so
 * this app is a window onto it rather than a second program. It does four
 * things the browser does not:
 *
 *   - remembers the laptop's address, so it is typed once and never again
 *   - fills the screen, with no address bar eating the top of the page
 *   - says plainly when the laptop cannot be reached, instead of showing
 *     a browser error page
 *   - carries its own icon on the home screen
 *
 * Everything else - the login, the live readings, the switching - is the
 * dashboard itself, unchanged.
 */
public class MainActivity extends Activity {

    private static final String PREFS     = "smartdb";
    private static final String KEY_ADDR  = "address";
    private static final int    DEF_PORT  = 8000;

    // the palette the dashboard signs in with, so the app does not look
    // like a different product before the page has loaded
    private static final int BG      = 0xFF0E1E2E;
    private static final int INK     = 0xFFFFFFFF;
    private static final int MUTED   = 0xB3FFFFFF;
    private static final int FAINT   = 0x66FFFFFF;
    private static final int ACCENT  = 0xFF7FB0F2;
    private static final int FIELD   = 0x14FFFFFF;
    private static final int WARN    = 0xFFF08E86;

    private FrameLayout root;
    private WebView web;

    // ---------------------------------------------------------------- setup

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        root = new FrameLayout(this);
        root.setBackgroundColor(BG);
        setContentView(root);

        String addr = savedAddress();
        if (addr == null) {
            showSetup(null);
        } else {
            openDashboard(addr);
        }
    }

    // Deprecated since Android 13, but the replacement lives in androidx and
    // this app deliberately has no libraries. It is still called on every
    // version the app runs on.
    @Override
    public void onBackPressed() {
        if (web != null && web.getParent() != null && web.canGoBack()) {
            web.goBack();
        } else {
            super.onBackPressed();
        }
    }

    // ------------------------------------------------------------- address

    private String savedAddress() {
        return getSharedPreferences(PREFS, MODE_PRIVATE).getString(KEY_ADDR, null);
    }

    private void saveAddress(String addr) {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(KEY_ADDR, addr).apply();
    }

    /**
     * Turns whatever was typed into a usable base URL, or null if it cannot.
     * People type "192.168.1.5", "192.168.1.5:8000" and
     * "http://192.168.1.5:8000/" and all three mean the same thing.
     */
    static String tidyAddress(String raw) {
        if (raw == null) return null;
        String t = raw.trim();
        if (t.length() == 0) return null;
        if (!t.startsWith("http://") && !t.startsWith("https://")) t = "http://" + t;
        Uri u;
        try {
            u = Uri.parse(t);
        } catch (Exception e) {
            return null;
        }
        String host = u.getHost();
        if (host == null || host.length() == 0) return null;
        int port = u.getPort();
        if (port == -1) port = DEF_PORT;
        return u.getScheme() + "://" + host + ":" + port + "/";
    }

    // ----------------------------------------------------------- dashboard

    private void openDashboard(String base) {
        if (web == null) web = buildWebView();
        root.removeAllViews();
        root.addView(web, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        web.loadUrl(base);
    }

    private WebView buildWebView() {
        WebView w = new WebView(this);
        w.setBackgroundColor(BG);

        WebSettings s = w.getSettings();
        s.setJavaScriptEnabled(true);        // the dashboard is all script
        s.setDomStorageEnabled(true);        // it remembers the open tab
        s.setDatabaseEnabled(true);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setMediaPlaybackRequiresUserGesture(false);

        w.setWebViewClient(new WebViewClient() {
            @Override
            public void onReceivedError(WebView v, WebResourceRequest req, WebResourceError err) {
                // Only the page itself matters. A failed poll while the laptop
                // is briefly busy should not throw the whole screen away.
                if (req != null && req.isForMainFrame()) {
                    showCannotReach(String.valueOf(err.getDescription()));
                }
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                Uri u = req.getUrl();
                String base = savedAddress();
                if (base != null && u != null && u.toString().startsWith(base)) {
                    return false;               // the dashboard, stay here
                }
                openOutside(u);                 // anything else, real browser
                return true;
            }
        });

        // Exports from the dashboard (the CSV on the Logs page) go to the
        // phone's own downloads rather than vanishing.
        w.setDownloadListener(new DownloadListener() {
            @Override
            public void onDownloadStart(String url, String agent, String disp,
                                        String mime, long size) {
                openOutside(Uri.parse(url));
            }
        });

        return w;
    }

    private void openOutside(Uri u) {
        if (u == null) return;
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, u));
        } catch (Exception ignored) {
        }
    }

    // --------------------------------------------------------- the screens

    /** First run, and whenever the address needs changing. */
    private void showSetup(String problem) {
        LinearLayout col = column();

        col.addView(title("Smart DB"));
        col.addView(caption("SMART DISTRIBUTION BOARD"));
        col.addView(gap(26));
        col.addView(body("Type the address shown on the laptop, on the Settings "
                + "page of the dashboard under \"On your phone\"."));
        col.addView(gap(20));

        final EditText field = new EditText(this);
        field.setHint("192.168.1.5:8000");
        field.setHintTextColor(FAINT);
        field.setTextColor(INK);
        field.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        field.setSingleLine(true);
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        field.setImeOptions(EditorInfo.IME_ACTION_GO);
        field.setBackgroundColor(FIELD);
        field.setPadding(dp(14), dp(14), dp(14), dp(14));
        String existing = savedAddress();
        if (existing != null) field.setText(existing);
        col.addView(field);

        final TextView note = body("");
        note.setTextColor(WARN);
        note.setVisibility(View.GONE);
        col.addView(gap(10));
        col.addView(note);
        if (problem != null) {
            note.setText(problem);
            note.setVisibility(View.VISIBLE);
        }

        col.addView(gap(18));
        Button go = button("Connect");
        go.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String addr = tidyAddress(field.getText().toString());
                if (addr == null) {
                    note.setText("That does not look like an address. "
                            + "It should be something like 192.168.1.5:8000");
                    note.setVisibility(View.VISIBLE);
                    return;
                }
                saveAddress(addr);
                openDashboard(addr);
            }
        });
        col.addView(go);

        col.addView(gap(22));
        col.addView(small("The laptop and this phone have to be on the same WiFi, "
                + "and the laptop has to be running Smart DB."));

        show(col);
    }

    /** The laptop did not answer. */
    private void showCannotReach(String reason) {
        final String addr = savedAddress();

        LinearLayout col = column();
        col.addView(title("Can't reach Smart DB"));
        col.addView(gap(16));
        col.addView(body("Nothing answered at " + (addr == null ? "that address" : addr)));
        col.addView(gap(14));
        col.addView(small("Check that the laptop is awake and on the same WiFi, "
                + "and that START.bat is running on it. If the laptop's address "
                + "has changed, set the new one below."));
        if (reason != null && reason.length() > 0) {
            col.addView(gap(10));
            TextView why = small(reason);
            why.setTextColor(FAINT);
            col.addView(why);
        }

        col.addView(gap(24));
        Button retry = button("Try again");
        retry.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (addr != null) openDashboard(addr);
            }
        });
        col.addView(retry);

        col.addView(gap(12));
        Button change = quietButton("Change the address");
        change.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showSetup(null);
            }
        });
        col.addView(change);

        show(col);
    }

    private void show(View content) {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        scroll.setFillViewport(true);
        scroll.addView(content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        root.removeAllViews();
        root.addView(scroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
    }

    // ------------------------------------------------------- small helpers

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private LinearLayout column() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER_VERTICAL);
        c.setPadding(dp(28), dp(40), dp(28), dp(40));
        return c;
    }

    private View gap(int height) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(height)));
        return v;
    }

    private TextView title(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(INK);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 30);
        t.setLetterSpacing(0.04f);
        return t;
    }

    private TextView caption(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(FAINT);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        t.setLetterSpacing(0.20f);
        t.setPadding(0, dp(7), 0, 0);
        return t;
    }

    private TextView body(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(MUTED);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        t.setLineSpacing(dp(4), 1f);
        return t;
    }

    private TextView small(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(MUTED);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        t.setLineSpacing(dp(3), 1f);
        return t;
    }

    private Button button(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        b.setTextColor(Color.WHITE);
        b.setBackgroundColor(0xFF1E4FA0);
        b.setPadding(dp(16), dp(16), dp(16), dp(16));
        b.setStateListAnimator(null);
        b.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        return b;
    }

    private Button quietButton(String text) {
        Button b = button(text);
        b.setBackgroundColor(FIELD);
        b.setTextColor(ACCENT);
        return b;
    }
}
