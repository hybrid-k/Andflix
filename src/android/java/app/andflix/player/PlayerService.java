package app.andflix.player;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.os.IBinder;
import app.andflix.link.PowerLink;

/** Runs while Chrome does, so that swiping the app away only rests Chrome and the next start is instant. PowerLink stops it. */
public class PlayerService extends Service {
    private static final String CHANNEL = "player";
    private static final int ID = 1;

    @Override public void onCreate() {
        super.onCreate();
        NotificationChannel channel = new NotificationChannel(CHANNEL, "Player", NotificationManager.IMPORTANCE_MIN);
        getSystemService(NotificationManager.class).createNotificationChannel(channel);
        startForeground(ID, new Notification.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_media_play).setContentTitle("Netflix is open").build());
    }

    @Override public int onStartCommand(Intent intent, int flags, int id) { return START_NOT_STICKY; }

    @Override public void onTaskRemoved(Intent root) {
        if (!PowerLink.isRunning()) stopSelf();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
