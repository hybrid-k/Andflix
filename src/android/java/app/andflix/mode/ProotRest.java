package app.andflix.mode;

import android.content.Context;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Process;
import android.system.ErrnoException;
import android.system.Os;
import app.andflix.debian.Action;
import app.andflix.debian.Runner;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Without root, the app freezes and thaws its own proot processes. */
public class ProotRest implements Rest {
    private static final int SIGCONT = 18;
    private static final int SIGSTOP = 19;
    private static final int FREEZE_MS = 35_000; // Chrome saves cookies every 30 seconds
    private static final int SHUTDOWN_MS = 30 * 60_000;
    private static final String TRACER = "/libproot.so";
    private static final String TRACEE = "/libproot-loader.so";

    private static final Handler WORKER = worker();
    private final Context context;

    public ProotRest(Context context) { this.context = context; }

    @Override public void setVisible(boolean visible) {
        WORKER.removeCallbacksAndMessages(null);
        if (visible) {
            WORKER.post(ProotRest::thaw);
        } else {
            WORKER.postDelayed(ProotRest::freeze, FREEZE_MS);
            WORKER.postDelayed(this::stop, SHUTDOWN_MS);
        }
    }

    @Override public void shutDown() {
        WORKER.removeCallbacksAndMessages(null);
        WORKER.post(this::stop);
    }

    private void stop() {
        thaw(); // a frozen Chrome cannot save
        new Runner(context, Mode.PROOT, Action.STOP).run();
    }

    // While proot is stopped, each signal parks one thread of a traced process, so every thread needs its own.
    private static void freeze() {
        signal(running(TRACER), SIGSTOP);
        for (int pid : running(TRACEE)) {
            String[] threads = new File("/proc/" + pid + "/task").list();
            for (int i = 0; threads != null && i < threads.length; i++) Process.sendSignal(pid, SIGSTOP);
        }
    }

    // Continuing a traced process first cancels its stop signals before proot can deliver them.
    private static void thaw() {
        signal(running(TRACEE), SIGCONT);
        signal(running(TRACER), SIGCONT);
    }

    private static void signal(List<Integer> pids, int signal) {
        for (int pid : pids) Process.sendSignal(pid, signal);
    }

    private static List<Integer> running(String program) {
        List<Integer> pids = new ArrayList<>();
        for (String name : new File("/proc").list()) {
            if (!name.matches("\\d+")) continue;
            try {
                if (Os.readlink("/proc/" + name + "/exe").endsWith(program)) pids.add(Integer.parseInt(name));
            } catch (ErrnoException e) {
                continue; // another app's process, or gone
            }
        }
        return pids;
    }

    private static Handler worker() {
        HandlerThread thread = new HandlerThread("rest");
        thread.start();
        return new Handler(thread.getLooper());
    }
}
