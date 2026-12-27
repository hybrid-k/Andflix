package app.andflix;

import android.app.Application;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import app.andflix.launch.Anchor;
import app.andflix.link.KeyboardLink;
import app.andflix.link.PowerLink;
import app.andflix.link.SoundLink;
import app.andflix.player.PlayerHooks;

/** A provider, because Android creates it before any screen of the app. */
public class Startup extends ContentProvider {
    @Override public boolean onCreate() {
        Application app = (Application) getContext().getApplicationContext();
        app.registerActivityLifecycleCallbacks(new PlayerHooks());
        app.registerActivityLifecycleCallbacks(new Anchor.Hooks());
        new KeyboardLink(app).start();
        new SoundLink(app).start();
        new PowerLink(app).start();
        return true;
    }

    @Override public Cursor query(Uri uri, String[] columns, String where, String[] args, String order) { return null; }
    @Override public String getType(Uri uri) { return null; }
    @Override public Uri insert(Uri uri, ContentValues values) { return null; }
    @Override public int delete(Uri uri, String where, String[] args) { return 0; }
    @Override public int update(Uri uri, ContentValues values, String where, String[] args) { return 0; }
}
