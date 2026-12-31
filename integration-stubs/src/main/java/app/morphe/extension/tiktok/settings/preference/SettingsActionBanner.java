package app.morphe.extension.tiktok.settings.preference;

import android.content.Context;

/** Compile-only and test stand-in. The app uses the real HushFeed banner. */
public final class SettingsActionBanner {
    public static Runnable undo;

    public static void showNotice(Context context, String message) { undo = null; }
    public static void showUndo(Context context, String message, Runnable action) { undo = action; }

    private SettingsActionBanner() {}
}
