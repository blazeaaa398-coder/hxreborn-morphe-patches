package app.hxreborn.extension.meetup;

import android.app.Application;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;

/** BOS Meetup: starts the glass bottom bar helper before any activity. */
public final class MeetupGlassProvider extends ContentProvider {
    @Override
    public boolean onCreate() {
        try {
            Application app = (Application) getContext().getApplicationContext();
            MeetupGlass.install(app);
        } catch (Throwable ignored) {
        }
        return true;
    }

    @Override public Cursor query(Uri uri, String[] p, String s, String[] a, String o) { return null; }
    @Override public String getType(Uri uri) { return null; }
    @Override public Uri insert(Uri uri, ContentValues values) { return null; }
    @Override public int delete(Uri uri, String s, String[] a) { return 0; }
    @Override public int update(Uri uri, ContentValues v, String s, String[] a) { return 0; }
}
