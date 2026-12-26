package app.andflix.browse;

import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.os.Build;
import android.os.Process;
import android.util.Log;
import android.webkit.WebView;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;

/**
 * Some devices draw web pages in a 32-bit process, and newer chips run those on their slowest cores only.
 * There, this lets the page run inside the app, which is 64-bit. Android's web view has that mode for devices with little memory.
 */
public class WebEngine {
    private static final String OWN_PROCESS = "webview-sandboxed-renderer";
    private static final String SWITCHES = "org.chromium.base.CommandLine";
    private static final Class<?>[] ONE_NAME = {String.class};
    private static boolean prepared;

    /** Has to run before the first web view is made. Without effect if the web view is built differently. */
    public static void prepare() {
        if (prepared || Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return;
        prepared = true;
        try {
            if (!Process.is64Bit() || !is32Bit(WebView.getCurrentWebViewPackage())) return;
            removeSwitch(Class.forName(SWITCHES, false, WebView.getWebViewClassLoader()));
        } catch (ReflectiveOperationException | RuntimeException e) {
            Log.w("Andflix", "The web view stays in its own process", e);
        }
    }

    private static boolean is32Bit(PackageInfo webView) throws ReflectiveOperationException {
        if (webView == null) return false;
        Object abi = ApplicationInfo.class.getField("primaryCpuAbi").get(webView.applicationInfo);
        return "armeabi-v7a".equals(abi);
    }

    // Names inside the web view change with its version, so this goes by types: the only object of the class,
    // and its only method that takes a name and returns nothing.
    private static void removeSwitch(Class<?> type) throws ReflectiveOperationException {
        Object switches = null;
        for (Field field : type.getDeclaredFields()) {
            if (field.getType() != type) continue;
            field.setAccessible(true);
            switches = field.get(null);
        }
        for (Method method : type.getDeclaredMethods()) {
            if (method.getReturnType() != void.class || !Arrays.equals(method.getParameterTypes(), ONE_NAME)) continue;
            method.setAccessible(true);
            method.invoke(switches, OWN_PROCESS);
        }
    }
}
