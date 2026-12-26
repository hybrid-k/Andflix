package app.andflix.settings;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.content.res.TypedArray;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup.LayoutParams;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import app.andflix.player.Spinner;
import java.util.function.Consumer;

/** A page of settings that looks like the one in Netflix's app: a title with an arrow back, and dark rows in sections. */
class SettingsList {
    static final int BACKGROUND = 0xFF141414;
    private static final int ROW = 0xFF232323;
    private static final int TOUCHED = 0x33FFFFFF;
    private static final int GRAY = 0xFFB3B3B3;
    private static final int WIDTH = 640;
    private static final int MARGIN = 24;

    private final Activity activity;
    private final LinearLayout list;
    private final float density;

    SettingsList(Activity activity, String title, Runnable onBack) {
        this.activity = activity;
        density = activity.getResources().getDisplayMetrics().density;
        list = new LinearLayout(activity);
        list.setOrientation(LinearLayout.VERTICAL);
        int side = Math.max(dp(MARGIN), (activity.getResources().getDisplayMetrics().widthPixels - dp(WIDTH)) / 2);
        list.setPadding(side, dp(MARGIN), side, dp(2 * MARGIN));
        list.addView(header(title, onBack));
    }

    View view() {
        ScrollView view = new ScrollView(activity);
        view.setBackgroundColor(BACKGROUND);
        view.addView(list);
        return view;
    }

    void section(String title) {
        TextView view = label(title, 14, GRAY);
        view.setTypeface(Typeface.DEFAULT_BOLD);
        view.setPadding(0, dp(MARGIN), 0, dp(8));
        list.addView(view);
    }

    void text(String title, String text) { row(title, text); }

    void button(String title, String text, Runnable onClick) { row(title, text).setOnClickListener(view -> onClick.run()); }

    void toggle(String title, String text, boolean on, Consumer<Boolean> onChange) {
        Switch toggle = new Switch(activity);
        toggle.setChecked(on);
        toggle.setClickable(false); // the whole row is
        toggle.setThumbTintList(colors(Spinner.NETFLIX_RED, GRAY));
        toggle.setTrackTintList(colors(Spinner.NETFLIX_RED, GRAY));
        LinearLayout row = row(title, text);
        row.addView(toggle);
        row.setOnClickListener(view -> {
            toggle.toggle();
            onChange.accept(toggle.isChecked());
        });
    }

    private LinearLayout header(String title, Runnable onBack) {
        ImageButton arrow = new ImageButton(activity);
        arrow.setImageDrawable(themed(android.R.attr.homeAsUpIndicator));
        arrow.setImageTintList(ColorStateList.valueOf(Color.WHITE));
        arrow.setBackground(themed(android.R.attr.selectableItemBackgroundBorderless));
        arrow.setContentDescription("Back");
        arrow.setOnClickListener(view -> onBack.run());
        TextView name = label(title, 28, Color.WHITE);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setPadding(dp(8), 0, 0, 0);
        LinearLayout header = new LinearLayout(activity);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(arrow, dp(48), dp(48));
        header.addView(name);
        return header;
    }

    private LinearLayout row(String title, String text) {
        LinearLayout labels = new LinearLayout(activity);
        labels.setOrientation(LinearLayout.VERTICAL);
        labels.addView(label(title, 16, Color.WHITE));
        labels.addView(label(text, 14, GRAY));
        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(14), dp(16), dp(14));
        row.setBackground(new RippleDrawable(ColorStateList.valueOf(TOUCHED), card(), null));
        row.addView(labels, new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
        LinearLayout.LayoutParams place = new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        place.bottomMargin = dp(4);
        list.addView(row, place);
        return row;
    }

    private TextView label(String text, int size, int color) {
        TextView view = new TextView(activity);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        return view;
    }

    private Drawable card() {
        GradientDrawable card = new GradientDrawable();
        card.setColor(ROW);
        card.setCornerRadius(dp(4));
        return card;
    }

    private Drawable themed(int attribute) {
        TypedArray values = activity.obtainStyledAttributes(new int[] {attribute});
        Drawable drawable = values.getDrawable(0);
        values.recycle();
        return drawable;
    }

    private static ColorStateList colors(int on, int off) {
        return new ColorStateList(new int[][] {{android.R.attr.state_checked}, {}}, new int[] {on, off});
    }

    private int dp(int value) { return Math.round(value * density); }
}
