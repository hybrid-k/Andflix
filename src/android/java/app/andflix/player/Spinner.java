package app.andflix.player;

import android.content.Context;
import android.content.res.ColorStateList;
import android.widget.ProgressBar;

public class Spinner {
    private static final int NETFLIX_RED = 0xFFE50914;

    public static ProgressBar create(Context context) {
        ProgressBar bar = new ProgressBar(context);
        bar.setIndeterminateTintList(ColorStateList.valueOf(NETFLIX_RED));
        return bar;
    }
}
