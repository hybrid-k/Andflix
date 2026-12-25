package app.andflix.mode;

import android.net.LocalSocket;
import android.util.Log;
import java.io.IOException;

/** With root, the script mode/chroot/power freezes and thaws Chrome when told so. */
public class ChrootRest implements Rest {
    private final LocalSocket helper;

    public ChrootRest(LocalSocket helper) { this.helper = helper; }

    @Override public synchronized void setVisible(boolean visible) {
        try {
            helper.getOutputStream().write(visible ? 'f' : 'b');
        } catch (IOException e) {
            Log.d("Andflix", "power helper is gone");
        }
    }

    // The helper closes Chrome when the connection ends.
    @Override public void shutDown() {
        try {
            helper.shutdownOutput();
        } catch (IOException e) {
            Log.d("Andflix", "power helper is gone");
        }
    }
}
