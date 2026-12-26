package app.andflix.player;

import android.content.Context;
import android.content.Intent;
import android.util.DisplayMetrics;
import android.view.WindowManager;
import java.util.Locale;

/** Picture size in the shape of the device's screen, and a page scale that matches other apps. */
public class Display {
    private static final int MAX_WIDTH = 1920;
    private static final String CHANGE_PREFERENCE = "com.termux.x11.CHANGE_PREFERENCE";
    private static final String RECEIVER = "com.termux.x11.LoriePreferences$Receiver";

    private final Context context;
    private final int width;
    private final int height;
    private final float scale;

    public Display(Context context) {
        this.context = context;
        DisplayMetrics screen = new DisplayMetrics();
        ((WindowManager) context.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay().getRealMetrics(screen);
        int longSide = Math.max(screen.widthPixels, screen.heightPixels);
        int shortSide = Math.min(screen.widthPixels, screen.heightPixels);
        width = Math.min(longSide, MAX_WIDTH);
        height = width * shortSide / longSide / 2 * 2;
        scale = Math.max(1, Math.round(2 * screen.density * width / longSide) / 2f);
    }

    /** In halves, so that a page has whole pixels at its edges. Otherwise Chrome would resize every picture of a video by one pixel. */
    public String scale() { return String.format(Locale.ROOT, "%.2f", scale); }

    void apply() {
        context.sendBroadcast(new Intent(CHANGE_PREFERENCE).setClassName(context, RECEIVER)
                .putExtra("displayResolutionMode", "exact")
                .putExtra("displayResolutionExact", width + "x" + height)
                .putExtra("adjustResolution", "true")
                .putExtra("fullscreen", "true")
                .putExtra("showAdditionalKbd", "false")
                .putExtra("touchMode", "3")
                .putExtra("backButtonAction", "no action")
                .putExtra("hardwareKbdScancodesWorkaround", "true"));
    }
}
