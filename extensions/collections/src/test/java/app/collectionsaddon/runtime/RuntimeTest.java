package app.collectionsaddon.runtime;
import android.app.Activity;
import android.preference.PreferenceScreen;
import android.preference.PreferenceActivity;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, manifest = Config.NONE)
public class RuntimeTest {
    public static class SettingsActivity extends PreferenceActivity {}
    @Test public void countAndMoreBoundaries() {
        assertEquals(1, Policy.clampCount(-3)); assertEquals(20, Policy.clampCount(99));
        assertFalse(Policy.needsMore(5, 5, false)); assertTrue(Policy.needsMore(6, 5, false));
        assertTrue(Policy.needsMore(2, 5, true)); assertEquals(600, Policy.maxHeight(1000));
    }
    @Test public void preferencesDefaultsSaveAndReset() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        Preferences.reset(activity);
        assertTrue(Preferences.enabled(activity)); assertEquals(5, Preferences.count(activity));
        Preferences.save(activity, false, 8);
        assertFalse(Preferences.enabled(activity)); assertEquals(8, Preferences.count(activity));
        Preferences.reset(activity); assertEquals(5, Preferences.count(activity));
    }
    @Test public void collectionsOnlyExposesJustTheSlider() {
        PreferenceActivity activity = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        PreferenceScreen screen = activity.getPreferenceManager().createPreferenceScreen(activity);
        android.preference.PreferenceCategory rows = app.bdcrusher.runtime.SettingsHub.createCategory(activity, screen);
        assertEquals(1, screen.getPreferenceCount());
        assertEquals("BDCrusher's Settings", rows.getTitle());
        assertEquals(1, rows.getPreferenceCount());
        assertEquals("collections_addon.count", rows.getPreference(0).getKey());
    }
    @Test public void plainHostThemeFallbackAndContrast() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        assertEquals(0xffabcdef, Panels.resolve(activity, "missing_test_attr", 0xffabcdef));
        assertTrue(Panels.luminance(0xff000000) < .5);
        assertTrue(Panels.luminance(0xffffffff) > .5);
    }
    @Test public void pauseRestoresStockWithoutErasingPreferences() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        Preferences.save(activity, true, 12);
        app.morphe.extension.shared.settings.HushfeedPause.paused = true;
        try {
            assertFalse(CollectionsRuntime.enabled(activity));
            assertEquals(3, CollectionsRuntime.count(new android.app.Dialog(activity), 3));
            assertEquals(12, Preferences.count(activity));
        } finally { app.morphe.extension.shared.settings.HushfeedPause.paused = false; }
        assertTrue(CollectionsRuntime.enabled(activity));
    }
    @Test public void settingsValidateRangeAndSaveIndependentPreferences() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        Preferences.reset(activity);
        CountSlider slider = new CollectionSettings(activity)
            .getView(null, new android.widget.FrameLayout(activity))
            .findViewWithTag("collections_addon.count.slider");
        slider.value(21); assertEquals(20, slider.value()); assertEquals(5, Preferences.count(activity));
        for(int i=0;i<20;i++) slider.onKeyDown(android.view.KeyEvent.KEYCODE_DPAD_LEFT,new android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN,android.view.KeyEvent.KEYCODE_DPAD_LEFT));
        assertEquals(1, Preferences.count(activity));
        assertFalse(Preferences.enabled(activity));
    }
}
