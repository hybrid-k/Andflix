package app.andflix.browse;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.MutableContextWrapper;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebStorage;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import app.andflix.launch.LaunchActivity;
import app.andflix.link.KeyboardLink;
import app.andflix.link.PowerLink;
import app.andflix.player.LoadingCover;
import app.andflix.settings.SettingsActivity;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Scanner;

/** Netflix's menus in Android's own web view, which draws with the GPU. Only the video itself is played by Chrome. */
public class BrowseActivity extends Activity {
    private static final int FULL_SCREEN = View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
    private static final int LOOK_MS = 200;
    private static final int GIVE_UP_MS = 30_000;
    private static final int RETRY_MS = 3000;
    private static final int PREPARE_MS = 300;
    private static final String SIGNED_IN = "signedIn";
    private static final String PROFILE = "profile";
    private static BrowseActivity shown;
    private static WebView kept; // of an app that was swiped away, so that it opens at once

    private String script;
    private WebView web;
    private View loading;
    private boolean playing;
    private boolean visible;
    private boolean closed;
    private long giveUpAt;
    private final Runnable look = this::showWhenUsable;
    private final Runnable prepare = this::prepare;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        shown = this;
        script = script();
        WebEngine.prepare();
        boolean loaded = kept != null;
        web = loaded ? kept : createWebView();
        kept = null;
        ((MutableContextWrapper) web.getContext()).setBaseContext(this);
        web.setWebViewClient(new Client());
        FrameLayout screen = new FrameLayout(this);
        screen.addView(web);
        loading = LoadingCover.create(this);
        screen.addView(loading); // over the web view, because Android slows down one that is hidden
        setContentView(screen);
        if (session().isEmpty() && !getPreferences(MODE_PRIVATE).getBoolean(SIGNED_IN, false)) KeyboardLink.askForSession();
        if (Netflix.profileOf(session()) != null) KeyboardLink.prepare(session(), "[]"); // a title may be chosen as soon as the menus are there
        if (loaded) show();
        else load();
    }

    private WebView createWebView() {
        WebView view = new WebView(new MutableContextWrapper(this));
        view.setBackgroundColor(Color.BLACK);
        WebSettings settings = view.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setUserAgentString(asComputer(settings.getUserAgentString()));
        return view;
    }

    /** Closes the menus for good, also those of an app that was swiped away. */
    public static void close() {
        dropKept();
        if (shown == null) return;
        shown.closed = true;
        shown.finish();
    }

    public static void dropKept() {
        if (kept != null) kept.destroy();
        kept = null;
    }

    /** Takes over the sign-in of Chrome. */
    public static void useSession(String session) {
        Netflix.useSession(CookieManager.getInstance(), session);
        if (shown != null) shown.load();
    }

    private String script() {
        try (Scanner file = new Scanner(getAssets().open("menus.js"), "UTF-8").useDelimiter("\\A")) {
            return file.next();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String session() { return Netflix.session(CookieManager.getInstance()); }

    private void load() {
        if (isDestroyed()) return;
        loading.setVisibility(View.VISIBLE);
        keepProfile();
        web.loadUrl(Netflix.HOME);
        giveUpAt = SystemClock.uptimeMillis() + GIVE_UP_MS;
        again(look, LOOK_MS);
    }

    /** Netflix asks who is watching only until someone has chosen a profile. Another one can be chosen in its menus. */
    private void keepProfile() {
        String profile = Netflix.profileOf(session());
        SharedPreferences memory = getPreferences(MODE_PRIVATE);
        if (profile == null) memory.edit().remove(PROFILE).apply(); // signed out
        else if (profile.equals(memory.getString(PROFILE, null))) Netflix.keepProfileChosen(CookieManager.getInstance());
    }

    private void again(Runnable step, int delay) {
        web.removeCallbacks(step);
        web.postDelayed(step, delay);
    }

    // The page itself comes long before anything in it.
    private void showWhenUsable() {
        if (isDestroyed()) return;
        web.evaluateJavascript("window.andflix?.isUsable()", usable -> {
            if (!"true".equals(usable) && SystemClock.uptimeMillis() < giveUpAt) {
                again(look, LOOK_MS);
                return;
            }
            show();
        });
    }

    private void show() {
        loading.setVisibility(View.GONE);
        prepareSoon();
    }

    private void prepareSoon() {
        giveUpAt = SystemClock.uptimeMillis() + GIVE_UP_MS;
        again(prepare, PREPARE_MS);
    }

    private void prepare() {
        String profile = Netflix.profileOf(session());
        if (isDestroyed() || loading.getVisibility() != View.GONE || profile == null) return;
        SharedPreferences.Editor memory = getPreferences(MODE_PRIVATE).edit().putBoolean(SIGNED_IN, true);
        if (Netflix.isProfileChosen(CookieManager.getInstance())) memory.putString(PROFILE, profile);
        memory.apply();
        web.evaluateJavascript("window.andflix?.nextTitles()", titles -> {
            if (!"null".equals(titles)) KeyboardLink.prepare(session(), titles);
            else if (SystemClock.uptimeMillis() < giveUpAt) again(prepare, LOOK_MS);
        });
    }

    public static void signOut() {
        close();
        CookieManager.getInstance().removeAllCookies(null);
        WebStorage.getInstance().deleteAllData();
    }

    /** Netflix sends tablets to its own app, so this asks for the desktop site like the menu item in Android's Chrome. */
    private static String asComputer(String agent) {
        return agent.replaceFirst("\\(Linux; Android[^)]*\\)", "(X11; Linux x86_64)").replace("Version/4.0 ", "").replace("Mobile ", "");
    }

    private void play(String title) {
        if (playing) return;
        playing = true;
        LoadingCover.reset();
        KeyboardLink.play(title, session());
        LaunchActivity.openPlayer(this);
    }

    private void openElsewhere(Uri address) {
        if (!"https".equals(address.getScheme())) return;
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, address));
        } catch (ActivityNotFoundException e) {
            Log.w("Andflix", "No browser");
        }
    }

    private class Client extends WebViewClient {
        @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            if (!request.isForMainFrame()) return false;
            if (Netflix.SETTINGS.equals(request.getUrl())) { SettingsActivity.open(BrowseActivity.this); return true; }
            if (!Netflix.isNetflix(request.getUrl())) { openElsewhere(request.getUrl()); return true; }
            String title = Netflix.titleOf(request.getUrl());
            if (title != null) play(title);
            return title != null;
        }

        @Override public void onPageStarted(WebView view, String url, Bitmap icon) {
            view.evaluateJavascript(script, null);
        }

        @Override public void onPageCommitVisible(WebView view, String url) {
            view.evaluateJavascript(script, null);
        }

        @Override public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
            if (!request.isForMainFrame()) return;
            loading.setVisibility(View.VISIBLE);
            view.removeCallbacks(look);
            view.postDelayed(BrowseActivity.this::load, RETRY_MS);
        }

        // Android may end the page's process when memory runs out. Unanswered, that would end the app too.
        @Override public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
            closed = true;
            if (view == kept) dropKept();
            else if (visible) recreate();
            else finish();
            return true;
        }

        // Netflix changes pages without loading them, which only shows up here.
        @Override public void doUpdateVisitedHistory(WebView view, String url, boolean reload) {
            String title = Netflix.titleOf(Uri.parse(url));
            if (title == null) {
                prepareSoon(); // details may have been opened, or another profile chosen
                return;
            }
            view.goBack();
            play(title);
        }
    }

    @Override protected void onStart() {
        super.onStart();
        visible = true;
        keepProfile();
        web.onResume();
    }

    @Override protected void onResume() {
        super.onResume();
        playing = false;
    }

    @Override protected void onStop() {
        visible = false;
        web.onPause();
        CookieManager.getInstance().flush();
        getApplication().onTrimMemory(TRIM_MEMORY_COMPLETE);
        super.onStop();
    }

    @Override public void onWindowFocusChanged(boolean focused) {
        if (focused) web.setSystemUiVisibility(FULL_SCREEN);
    }

    @Override public void onBackPressed() {
        if (web.canGoBack()) web.goBack();
        else startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME));
    }

    @Override protected void onDestroy() {
        ((ViewGroup) web.getParent()).removeView(web);
        boolean useful = shown == this && !closed && loading.getVisibility() == View.GONE && PowerLink.isRunning();
        if (useful) keep();
        else web.destroy();
        if (shown == this) shown = null;
        super.onDestroy();
    }

    private void keep() {
        web.removeCallbacks(look);
        web.removeCallbacks(prepare);
        ((MutableContextWrapper) web.getContext()).setBaseContext(getApplicationContext());
        kept = web;
    }
}
