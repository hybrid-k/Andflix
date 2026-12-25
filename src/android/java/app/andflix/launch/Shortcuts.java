package app.andflix.launch;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import app.andflix.debian.Action;
import java.util.Arrays;

/** The long-press menu of the app icon. */
class Shortcuts {
    private static final String PREFIX = "app.andflix.";
    private static final String EXTENSIONS = PREFIX + "EXTENSIONS";

    static void publish(Activity activity) {
        activity.getSystemService(ShortcutManager.class).setDynamicShortcuts(Arrays.asList(
                shortcut(activity, PREFIX + Action.STOP, TurnOffActivity.class, "Turn off", 0),
                shortcut(activity, EXTENSIONS, LaunchActivity.class, "Extensions", 1),
                shortcut(activity, PREFIX + Action.REMOVE, LaunchActivity.class, "Delete all data", 2)));
    }

    static boolean wantsExtensions(Intent intent) { return intent != null && EXTENSIONS.equals(intent.getAction()); }

    static Action actionOf(Intent intent) {
        String name = intent == null ? null : intent.getAction();
        for (Action action : Action.values()) if ((PREFIX + action).equals(name)) return action;
        return Action.START;
    }

    private static ShortcutInfo shortcut(Activity activity, String action, Class<?> target, String label, int rank) {
        Intent intent = new Intent(action).setClass(activity, target);
        return new ShortcutInfo.Builder(activity, action).setShortLabel(label).setRank(rank).setIntent(intent).build();
    }
}
