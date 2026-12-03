package app.morphe.extension.tiktok.feed;

import android.view.View;
import android.view.Window;

/** Compile-only signature from the released HushFeed extension. */
public final class GlassSheets {
    /** Test-only call recording. The injected implementation is supplied by HushFeed. */
    public static View trackedRoot;
    public static Window trackedWindow;
    public static String trackedKind;
    public static boolean samplesVideo;

    public static Sheet track(View root, String kind, Window window, boolean videoBlur) {
        trackedRoot = root;
        trackedWindow = window;
        trackedKind = kind;
        samplesVideo = videoBlur;
        return null;
    }

    static final class Sheet {}
}
