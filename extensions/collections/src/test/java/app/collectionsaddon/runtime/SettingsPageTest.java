package app.collectionsaddon.runtime;

import android.app.Activity;
import android.view.KeyEvent;
import android.widget.FrameLayout;
import app.bdcrusher.runtime.NativeUiBridge;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.Implementation;
import org.robolectric.annotation.Implements;

import static org.junit.Assert.*;

@SuppressWarnings("deprecation")
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, manifest = Config.NONE, instrumentedPackages = {"app.bdcrusher.runtime"},
    shadows = {SettingsPageTest.Feedback.class})
public class SettingsPageTest {
    @Implements(NativeUiBridge.class)
    public static class Feedback {
        static int pulses;
        @Implementation public static void haptic(android.content.Context context) { pulses++; }
    }

    private Activity activity() { return Robolectric.buildActivity(Activity.class).setup().get(); }

    private CountSlider slider(Activity activity) {
        CollectionSettings row = new CollectionSettings(activity);
        return row.getView(null, new FrameLayout(activity)).findViewWithTag("collections_addon.count.slider");
    }

    private boolean step(CountSlider slider, int key) {
        return slider.onKeyDown(key, new KeyEvent(KeyEvent.ACTION_DOWN, key));
    }

    @Test public void inlineSliderReflectsExistingPreferencesAndCanEnableAtOne() {
        Activity activity = activity();
        Preferences.save(activity, false, 12);
        CountSlider slider = slider(activity);
        assertEquals(0, slider.value());
        assertEquals(12, Preferences.count(activity));
        assertTrue(slider.getContentDescription().toString().contains("Off"));
        assertTrue(step(slider, KeyEvent.KEYCODE_DPAD_RIGHT));
        assertTrue(Preferences.enabled(activity));
        assertEquals(1, Preferences.count(activity));
        assertEquals(1, slider(activity).value());
    }

    @Test public void sliderIsSearchableAndKeyboardChangesSaveImmediately() {
        Activity activity = activity();
        CollectionSettings row = new CollectionSettings(activity);
        assertTrue(row.isSelectable());
        assertTrue(row.hasKey());
        assertFalse(row.isPersistent());
        CountSlider slider = slider(activity);
        Feedback.pulses = 0;
        assertTrue(step(slider, KeyEvent.KEYCODE_DPAD_RIGHT));
        assertEquals(6, Preferences.count(activity));
        assertEquals(6, slider.value());
        assertTrue(slider.getContentDescription().toString().contains("6"));
        assertEquals(1, Feedback.pulses);
        slider.value(8);
        assertEquals(1, Feedback.pulses);
    }

    @Test public void resetAndUndoPreserveDisabledStateAndRetainedCount() {
        Activity activity = activity();
        SettingsEntry entry = new SettingsEntry();
        assertTrue(entry.isAtDefault(activity));
        Preferences.save(activity, false, 12);
        assertFalse(entry.isAtDefault(activity));
        Runnable undo = entry.resetWithUndo(activity);
        assertTrue(entry.isAtDefault(activity));
        assertEquals(5, slider(activity).value());
        undo.run();
        assertFalse(entry.isAtDefault(activity));
        assertEquals(0, slider(activity).value());
        assertEquals(12, Preferences.count(activity));
    }

    @Test public void integerSliderIncludesOffAndRtlMirrorsTicks() {
        Activity activity = activity(); CountSlider slider = new CountSlider(activity);
        activity.getApplicationInfo().flags |= android.content.pm.ApplicationInfo.FLAG_SUPPORTS_RTL;
        activity.getApplicationInfo().targetSdkVersion = 28;
        slider.setPadding(12,0,12,0); slider.layout(0,0,320,60);
        assertEquals(20,slider.getMax());
        for(int count=0;count<=20;count++) { slider.value(count); assertEquals(count,slider.value()); }
        slider.value(-3); assertEquals(0,slider.value()); slider.value(100); assertEquals(20,slider.value());
        assertEquals(12f,slider.tickX(0),.01f); assertEquals(308f,slider.tickX(20),.01f);
        for(int i=1;i<=20;i++) assertTrue(slider.tickX(i)>slider.tickX(i-1));
        slider.setLayoutDirection(android.view.View.LAYOUT_DIRECTION_RTL);
        assertEquals(308f,slider.tickX(0),.01f); assertEquals(12f,slider.tickX(20),.01f);
    }
}
