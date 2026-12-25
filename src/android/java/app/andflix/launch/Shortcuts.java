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

    static void publish(Activity activity) {
        activity.getSystemService(ShortcutManager.class).setDynamicShortcuts(Arrays.asList(
                shortcut(activity, Action.STOP, "Turn off", 0),
                shortcut(activity, Action.REMOVE, "Delete all data", 1)));
    }

    static Action actionOf(Intent intent) {
        String name = intent == null ? null : intent.getAction();
        for (Action action : Action.values()) if ((PREFIX + action).equals(name)) return action;
        return Action.START;
    }

    private static ShortcutInfo shortcut(Activity activity, Action action, String label, int rank) {
        Intent intent = new Intent(PREFIX + action).setClass(activity, action == Action.STOP ? TurnOffActivity.class : LaunchActivity.class);
        return new ShortcutInfo.Builder(activity, action.name()).setShortLabel(label).setRank(rank).setIntent(intent).build();
    }
}
