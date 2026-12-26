package app.andflix.launch;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.ContextThemeWrapper;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** A toast that looks like those of current Android. Apps with an old target SDK only get the old, square one. */
public class Notice {
    private static final int[] COLORS = {android.R.attr.colorBackgroundFloating, android.R.attr.textColorPrimary};

    public static void show(Context context, String text) {
        int theme = Build.VERSION.SDK_INT >= 29 ? android.R.style.Theme_DeviceDefault_DayNight : android.R.style.Theme_DeviceDefault_Light;
        Context themed = new ContextThemeWrapper(context.getApplicationContext(), theme);
        Toast toast = new Toast(themed);
        toast.setView(pill(themed, text));
        toast.setDuration(Toast.LENGTH_SHORT);
        toast.show();
    }

    private static LinearLayout pill(Context context, String text) {
        TypedArray colors = context.obtainStyledAttributes(COLORS);
        GradientDrawable background = new GradientDrawable();
        background.setColor(colors.getColor(0, 0));
        background.setCornerRadius(dp(context, 28));
        TextView message = new TextView(context);
        message.setText(text);
        message.setTextSize(14);
        message.setTextColor(colors.getColor(1, 0));
        message.setPadding(dp(context, 10), 0, 0, 0);
        colors.recycle();
        ImageView icon = new ImageView(context);
        icon.setImageDrawable(context.getApplicationInfo().loadIcon(context.getPackageManager()));

        LinearLayout pill = new LinearLayout(context);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setPadding(dp(context, 16), dp(context, 12), dp(context, 20), dp(context, 12));
        pill.setBackground(background);
        pill.setElevation(dp(context, 2));
        pill.addView(icon, dp(context, 24), dp(context, 24));
        pill.addView(message);
        return pill;
    }

    private static int dp(Context context, int value) { return Math.round(value * context.getResources().getDisplayMetrics().density); }
}
