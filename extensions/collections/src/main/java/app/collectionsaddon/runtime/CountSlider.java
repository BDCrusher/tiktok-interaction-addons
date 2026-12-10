package app.collectionsaddon.runtime;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.SeekBar;
import app.morphe.extension.tiktok.settings.preference.SettingsUi;

/** Collection counts 1–20 plus Off, with native slider controls and visible ticks. */
final class CountSlider extends SeekBar {
    private final Paint ticks = new Paint(Paint.ANTI_ALIAS_FLAG);
    CountSlider(Context context) {
        super(context);
        setMax(20);
        setMinimumHeight(SettingsUi.dp(context, 56));
        int accent = SettingsUi.accent();
        setProgressTintList(ColorStateList.valueOf(accent));
        setThumbTintList(ColorStateList.valueOf(accent));
        setProgressBackgroundTintList(ColorStateList.valueOf(SettingsUi.textSecondary()));
        ticks.setColor(SettingsUi.textSecondary());
        ticks.setStrokeWidth(Math.max(1, SettingsUi.dp(context, 1)));
        setTag("collections_addon.count.slider");
    }
    int value() { return getProgress(); }
    void value(int number) { setProgress(Math.max(0, Math.min(20, number))); }
    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setRangeInfo(AccessibilityNodeInfo.RangeInfo.obtain(AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_INT, 0, 20, value()));
    }
    float tickX(int stop) {
        float portion = stop / 20f;
        if (getLayoutDirection() == View.LAYOUT_DIRECTION_RTL) portion = 1 - portion;
        return getPaddingLeft() + portion * (getWidth() - getPaddingLeft() - getPaddingRight());
    }
    @Override protected synchronized void onDraw(Canvas canvas) {
        float middle = getPaddingTop() + (getHeight() - getPaddingTop() - getPaddingBottom()) / 2f;
        float half = SettingsUi.dp(getContext(), 5);
        for (int stop = 0; stop <= 20; stop++) canvas.drawLine(tickX(stop), middle - half, tickX(stop), middle + half, ticks);
        super.onDraw(canvas); // Keep native track/thumb drawing and keyboard/accessibility interaction.
    }
}
