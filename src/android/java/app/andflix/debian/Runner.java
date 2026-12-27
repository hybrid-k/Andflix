package app.andflix.debian;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import app.andflix.player.Display;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.Map;
import java.util.function.Consumer;

/** Runs linux/main.sh and reads what it reports. */
public class Runner {
    private static final String DISPLAY = "@display";
    private static final int NOT_SET_UP = 21;
    private static final int MAX_TEXT = 1500;

    private final Context context;
    private final Action action;
    private final StringBuilder text = new StringBuilder();
    private Consumer<String> onText = line -> { };
    private Runnable onDisplay = () -> { };

    public Runner(Context context, Action action) {
        this.context = context;
        this.action = action;
    }

    public void onText(Consumer<String> listener) { onText = listener; }
    public void onDisplay(Runnable listener) { onDisplay = listener; }

    public Result run() {
        try {
            if (action == Action.SETUP) new DebianImage(context).prepare(this::report);
            File scripts = Scripts.unpack(context);
            if (action == Action.START || action == Action.SETUP) new Nfab(context).addTo(scripts);
            ProcessBuilder script = new ProcessBuilder("/system/bin/sh", scripts + "/main.sh", action.command()).redirectErrorStream(true);
            script.environment().putAll(environment());
            Process process = script.start();
            process.getOutputStream().close();
            read(process);
            int code = process.waitFor();
            return new Result(status(code), text.toString().trim());
        } catch (IOException | InterruptedException e) {
            return new Result(Result.Status.FAILED, String.valueOf(e.getMessage()));
        }
    }

    private Result.Status status(int code) {
        if (code == NOT_SET_UP) return Result.Status.NOT_SET_UP;
        return code == 0 ? Result.Status.OK : Result.Status.FAILED;
    }

    private void read(Process process) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
        for (String line; (line = reader.readLine()) != null; ) {
            if (line.equals(DISPLAY)) onDisplay.run();
            else report(line);
        }
    }

    private void report(String line) {
        if (text.length() < MAX_TEXT) text.append(line).append('\n');
        if (action == Action.SETUP) onText.accept(text.toString());
    }

    private Map<String, String> environment() {
        ApplicationInfo app = context.getApplicationInfo();
        return Map.of(
                "APP_ID", context.getPackageName(),
                "FILES", context.getFilesDir().getPath(),
                "APK", app.sourceDir,
                "LIBS", app.nativeLibraryDir,
                "SCALE", new Display(context).scale());
    }
}
