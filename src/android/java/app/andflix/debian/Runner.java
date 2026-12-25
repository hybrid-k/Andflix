package app.andflix.debian;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import app.andflix.mode.Mode;
import app.andflix.player.Display;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/** Runs linux/main.sh and reads what it reports. */
public class Runner {
    private static final String DISPLAY = "@display";
    private static final int NOT_SET_UP = 21;
    private static final int MAX_TEXT = 1500;

    private final Context context;
    private final Mode mode;
    private final Action action;
    private final StringBuilder text = new StringBuilder();
    private Consumer<String> onText = line -> { };
    private Runnable onDisplay = () -> { };
    private boolean entered;

    public Runner(Context context, Mode mode, Action action) {
        this.context = context;
        this.mode = mode;
        this.action = action;
        entered = mode == Mode.PROOT;
    }

    public void onText(Consumer<String> listener) { onText = listener; }
    public void onDisplay(Runnable listener) { onDisplay = listener; }

    public Result run() {
        try {
            if (action == Action.SETUP) new DebianImage(context).prepare(this::report);
            File scripts = Scripts.unpack(context);
            Process process = new ProcessBuilder(mode.command(scripts, environment(), action.command())).redirectErrorStream(true).start();
            process.getOutputStream().close();
            read(process);
            int code = process.waitFor();
            return new Result(status(code), text.toString().trim());
        } catch (IOException | InterruptedException e) {
            return new Result(Result.Status.FAILED, String.valueOf(e.getMessage()));
        }
    }

    private Result.Status status(int code) {
        if (!entered) return Result.Status.ROOT_DENIED;
        if (code == NOT_SET_UP) return Result.Status.NOT_SET_UP;
        return code == 0 ? Result.Status.OK : Result.Status.FAILED;
    }

    private void read(Process process) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
        for (String line; (line = reader.readLine()) != null; ) {
            if (line.equals(Mode.ENTERED)) entered = true;
            else if (line.equals(DISPLAY)) onDisplay.run();
            else report(line);
        }
    }

    private void report(String line) {
        if (text.length() < MAX_TEXT) text.append(line).append('\n');
        if (action == Action.SETUP) onText.accept(text.toString());
    }

    private Map<String, String> environment() throws IOException {
        ApplicationInfo app = context.getApplicationInfo();
        Map<String, String> env = new LinkedHashMap<>();
        env.put("MODE", mode.name().toLowerCase(java.util.Locale.ROOT));
        env.put("APP_ID", context.getPackageName());
        env.put("FILES", context.getFilesDir().getPath());
        env.put("APK", app.sourceDir);
        env.put("LIBS", app.nativeLibraryDir);
        env.put("LABEL", label());
        env.put("SCALE", new Display(context).scale());
        return env;
    }

    /** The SELinux sandbox that Android gave to this app. */
    private static String label() throws IOException {
        try (BufferedReader reader = new BufferedReader(new FileReader("/proc/self/attr/current"))) { return reader.readLine().replace("\0", "").trim(); }
    }
}
