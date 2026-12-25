package app.andflix.launch;

import app.andflix.mode.Mode;

/** Picks how to run: chroot on rooted devices, proot on all others. */
class Environment {
    static void choose(LaunchActivity activity) {
        activity.begin(Mode.hasSu() ? Mode.CHROOT : Mode.PROOT);
    }
}
