package app.bdcrusher.runtime;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.util.TypedValue;
import android.view.View;
import android.view.Window;
import app.morphe.extension.tiktok.feed.GlassSheets;
import java.util.Map;
import java.util.WeakHashMap;

/** Shared appearance/feedback, independent of either feature's runtime. */
public final class PopupStyle {
    public static final String SHEET_SURFACE_NAME = "a2p";
    private static final int SHEET_SURFACE_ID = 0x7f0603eb;
    private static final Map<Resources, Width> WIDTHS = new WeakHashMap<>();
    private static final class Width {
        final int pixels, screen, density, direction, font;
        Width(Resources r, int pixels) {
            this.pixels=pixels; screen=r.getConfiguration().screenWidthDp;
            density=r.getDisplayMetrics().densityDpi; direction=r.getConfiguration().getLayoutDirection();
            font=Float.floatToIntBits(r.getConfiguration().fontScale);
        }
        boolean matches(Resources r) { return screen==r.getConfiguration().screenWidthDp
            && density==r.getDisplayMetrics().densityDpi && direction==r.getConfiguration().getLayoutDirection()
            && font==Float.floatToIntBits(r.getConfiguration().fontScale); }
    }
    public static void rememberWidth(Context context, int width) {
        if(width>0 && width<=context.getResources().getDisplayMetrics().widthPixels)
            WIDTHS.put(context.getResources(),new Width(context.getResources(),width));
    }
    public static int width(Context context, int available) {
        Resources r=context.getResources(); Width sample=WIDTHS.get(r);
        // Use the native quick-favorite width when it has been measured.
        int desired=sample!=null && sample.matches(r) ? sample.pixels : Math.round(212*r.getDisplayMetrics().density);
        return Math.max(1,Math.min(available,desired));
    }
    public static int background(Context context) {
        int fallback=(context.getResources().getConfiguration().uiMode & 0x30)==0x20 ? 0xff121212 : Color.WHITE;
        // Read live host resources so HushFeed’s runtime AMOLED switch can restore stock colors.
        return sheetColor(context,fallback);
    }
    public static int sheetColor(Context context,int fallback) {
        TypedValue value=new TypedValue();
        try {
            // TikTok 48.3.3 uses aj1 in dark mode and ayd in light mode.
            if(SHEET_SURFACE_NAME.equals(context.getResources().getResourceEntryName(SHEET_SURFACE_ID))
                && context.getTheme().resolveAttribute(SHEET_SURFACE_ID,value,true)) {
                if(value.type>=TypedValue.TYPE_FIRST_COLOR_INT && value.type<=TypedValue.TYPE_LAST_COLOR_INT) {
                    if(Color.alpha(value.data)==255) return value.data;
                } else if(value.resourceId!=0) {
                    int color=context.getResources().getColor(value.resourceId);
                    if(Color.alpha(color)==255) return color;
                }
            }
        } catch(RuntimeException ignored) {}
        return fallback;
    }
    public static double luminance(int color) { return (.2126*Color.red(color)+.7152*Color.green(color)+.0722*Color.blue(color))/255.; }
    public static int textColor(int background) { return luminance(background)<.5 ? Color.WHITE : 0xff161823; }
    public static int pressedColor(int base) {
        int ink=luminance(base)<.5 ? Color.WHITE : Color.BLACK;
        return Color.rgb((Color.red(base)*85+Color.red(ink)*15)/100,
            (Color.green(base)*85+Color.green(ink)*15)/100,(Color.blue(base)*85+Color.blue(ink)*15)/100);
    }
    public static GradientDrawable rounded(Context context,int base) {
        GradientDrawable drawable=new GradientDrawable(); drawable.setColor(base);
        drawable.setCornerRadius(12*context.getResources().getDisplayMetrics().density); return drawable;
    }
    public static void trackGlass(View root, String kind, Window window) {
        try {
            // HushFeed applies its current Glass sheets setting and handles attachment and cleanup.
            GlassSheets.track(root, kind, window, false);
        } catch (RuntimeException | LinkageError unavailable) {
            // The menu already has a rounded, themed background.
        }
    }
    public static StateListDrawable row(int base) {
        StateListDrawable states=new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed},new ColorDrawable(pressedColor(base)));
        states.addState(new int[]{android.R.attr.state_focused},new ColorDrawable(pressedColor(base)));
        states.addState(new int[]{},new ColorDrawable(Color.TRANSPARENT)); return states;
    }
    public static void haptic(View view) {
        try { NativeUiBridge.haptic(view.getContext()); }
        catch(RuntimeException | LinkageError unavailable) { view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK); }
    }
    private PopupStyle() {}
}
