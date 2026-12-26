package app.andflix.settings;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.HashMap;
import java.util.Map;

/** What can be turned on and off. Behind each one is an extension in Chrome, see extension/andflix/background/extensions.js. */
public enum Feature {
    FULL_HD("fullHd", "Full HD", "Plays videos in 1080p. Uses the extension New Netflix 1080p."),
    AD_BLOCKER("adBlocker", "Ad blocker", "Removes ads on the Standard with ads plan. Uses the extension NFAB.");

    final String title;
    final String text;
    private final String key;

    Feature(String key, String title, String text) {
        this.key = key;
        this.title = title;
        this.text = text;
    }

    public static Map<String, Object> choices(Context context) {
        Map<String, Object> choices = new HashMap<>();
        for (Feature feature : values()) choices.put(feature.key, feature.isOn(context));
        return choices;
    }

    boolean isOn(Context context) { return stored(context).getBoolean(key, true); }

    void turn(Context context, boolean on) { stored(context).edit().putBoolean(key, on).apply(); }

    private static SharedPreferences stored(Context context) { return context.getSharedPreferences("features", Context.MODE_PRIVATE); }
}
