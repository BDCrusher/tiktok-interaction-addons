package app.soundaddon.runtime;

import android.app.Activity;
import android.preference.SwitchPreference;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.*;

@SuppressWarnings("deprecation")
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, manifest = Config.NONE)
public class SoundSettingsTest {
    @Test public void nativeSwitchPersistsIndependentlyAndRefreshesAfterUndo() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        var collections = activity.getSharedPreferences("collections_addon_v1", 0);
        collections.edit().putInt("count", 17).apply();
        SoundSettings entry = new SoundSettings();
        SwitchPreference row = (SwitchPreference) entry.createRow(activity);
        assertTrue(row.isChecked());
        assertTrue(row.isSelectable());
        assertFalse(row.isPersistent());
        assertTrue(row.getOnPreferenceChangeListener().onPreferenceChange(row, false));
        assertFalse(SoundPreferences.enabled(activity));
        assertFalse(((SwitchPreference) entry.createRow(activity)).isChecked());

        Runnable undo = entry.resetWithUndo(activity);
        entry.refresh(row);
        assertTrue(row.isChecked());
        assertTrue(entry.isAtDefault(activity));
        undo.run();
        entry.refresh(row);
        assertFalse(row.isChecked());
        assertEquals(17, collections.getInt("count", 0));
    }
}
