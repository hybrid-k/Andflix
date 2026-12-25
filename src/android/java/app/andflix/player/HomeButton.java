package app.andflix.player;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import app.andflix.link.KeyboardLink;
import com.termux.x11.MainActivity;

/** A round button that leads back to Netflix. Shown on all other pages, because the app has no toolbar. */
class HomeButton extends View {
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final int SIZE_DP = 56;
    private static final int MARGIN_DP = 24;
    private static final int GRID = 56;
    private static final float[][] HOUSE = {
        {28, 16}, {15, 28}, {19, 28}, {19, 39}, {25, 39}, {25, 32}, {31, 32}, {31, 39}, {37, 39}, {37, 28}, {41, 28}};
    private static HomeButton shown;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path house = new Path();

    private HomeButton(Context context) {
        super(context);
        for (float[] point : HOUSE) {
            if (house.isEmpty()) house.moveTo(point[0], point[1]);
            else house.lineTo(point[0], point[1]);
        }
        house.close();
        setContentDescription("Back to Netflix");
        setOnClickListener(view -> KeyboardLink.goHome());
    }

    static void attach(MainActivity player) {
        float density = player.getResources().getDisplayMetrics().density;
        int size = Math.round(SIZE_DP * density);
        int margin = Math.round(MARGIN_DP * density);
        FrameLayout.LayoutParams place = new FrameLayout.LayoutParams(size, size, Gravity.BOTTOM | Gravity.START);
        place.setMargins(margin, margin, margin, margin);
        shown = new HomeButton(player);
        player.addContentView(shown, place);
        update();
    }

    static void update() {
        MAIN.post(() -> {
            if (shown != null) shown.setVisibility(Page.isOther() ? VISIBLE : GONE);
        });
    }

    @Override protected void onDraw(Canvas canvas) {
        canvas.scale((float) getWidth() / GRID, (float) getHeight() / GRID);
        paint.setColor(Spinner.NETFLIX_RED);
        canvas.drawCircle(GRID / 2f, GRID / 2f, GRID / 2f, paint);
        paint.setColor(Color.WHITE);
        canvas.drawPath(house, paint);
    }
}
