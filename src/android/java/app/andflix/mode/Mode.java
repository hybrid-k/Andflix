package app.andflix.mode;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** How the app gets into Debian: chroot with root, proot without. */
public enum Mode {
    CHROOT {
        // Root only runs copies in a folder that no app can write to.
        @Override public List<String> command(File scripts, Map<String, String> env, String action) {
            String state = quote("/data/local/" + env.get("APP_ID"));
            StringBuilder script = new StringBuilder("echo " + ENTERED + "; umask 077; ")
                    .append("mkdir -p " + state + " && chown root:root " + state + " && chmod 700 " + state + " && ")
                    .append("cp " + quote(scripts.getPath()) + "/* " + state + "/ && chown root:root " + state + "/* && ");
            env.forEach((name, value) -> script.append(name).append('=').append(quote(value)).append(' '));
            script.append("exec /system/bin/sh " + state + "/main.sh ").append(action);
            return List.of(su(), "-mm", "-c", script.toString());
        }
    },

    PROOT {
        @Override public List<String> command(File scripts, Map<String, String> env, String action) {
            List<String> command = new ArrayList<>(List.of("/system/bin/env"));
            env.forEach((name, value) -> command.add(name + "=" + value));
            command.addAll(List.of("/system/bin/sh", scripts.getPath() + "/main.sh", action));
            return command;
        }
    };

    /** Printed first when root was allowed. */
    public static final String ENTERED = "@entered";
    private static final String[] SU_FOLDERS = {"/product/bin", "/system/bin", "/system/xbin", "/debug_ramdisk", "/sbin"};

    public abstract List<String> command(File scripts, Map<String, String> env, String action);

    public static boolean hasSu() { return su() != null; }

    private static String su() {
        for (String folder : SU_FOLDERS) if (new File(folder, "su").exists()) return folder + "/su";
        return null;
    }

    private static String quote(String value) { return "'" + value.replace("'", "'\\''") + "'"; }
}
