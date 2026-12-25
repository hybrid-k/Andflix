package app.andflix.launch;

import android.app.Activity;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager.LayoutParams;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import app.andflix.player.Spinner;

/** Black screen with the red spinner, or a question with two buttons. */
class LaunchScreen {
    private final Activity activity;
    private final View spinner;
    private final TextView message;
    private final LinearLayout buttons;
    private final Button first;
    private final Button second;

    LaunchScreen(Activity activity) {
        this.activity = activity;
        spinner = Spinner.create(activity);
        message = text();
        first = new Button(activity);
        second = new Button(activity);
        buttons = column(LinearLayout.HORIZONTAL, second, first);
        LinearLayout root = column(LinearLayout.VERTICAL, spinner, message, buttons);
        root.setBackgroundColor(Color.BLACK);
        activity.getWindow().addFlags(LayoutParams.FLAG_FULLSCREEN);
        activity.setContentView(root);
    }

    void working(String text) {
        show(text, true);
        activity.getWindow().addFlags(LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    void ask(String text, String yes, Runnable onYes, String no, Runnable onNo) {
        show(text, false);
        activity.getWindow().clearFlags(LayoutParams.FLAG_KEEP_SCREEN_ON);
        bind(first, yes, onYes);
        bind(second, no, onNo);
    }

    private void show(String text, boolean working) {
        message.setText(text);
        message.setVisibility(text.trim().isEmpty() ? View.GONE : View.VISIBLE);
        spinner.setVisibility(working ? View.VISIBLE : View.GONE);
        buttons.setVisibility(working ? View.GONE : View.VISIBLE);
    }

    private static void bind(Button button, String label, Runnable onClick) {
        button.setText(label);
        button.setOnClickListener(view -> onClick.run());
    }

    private TextView text() {
        TextView view = new TextView(activity);
        int space = dp(24);
        view.setTextSize(18);
        view.setTextColor(Color.WHITE);
        view.setGravity(Gravity.CENTER);
        view.setPadding(space, space, space, space);
        return view;
    }

    private LinearLayout column(int orientation, View... children) {
        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(orientation);
        layout.setGravity(Gravity.CENTER);
        for (View child : children) layout.addView(child);
        return layout;
    }

    private int dp(int value) { return Math.round(value * activity.getResources().getDisplayMetrics().density); }
}
