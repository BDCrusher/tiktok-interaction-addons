package app.bdcrusher.runtime;

import android.app.Activity;
import android.os.Bundle;
import android.preference.PreferenceCategory;
import android.preference.PreferenceFragment;
import android.preference.PreferenceScreen;
import app.morphe.extension.tiktok.settings.preference.SettingsActionBanner;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.*;

@SuppressWarnings("deprecation")
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, manifest = Config.NONE)
public class SettingsHubTest {
    public static class Host extends PreferenceFragment {
        @Override public void onCreate(Bundle state) {
            super.onCreate(state);
            setPreferenceScreen(getPreferenceManager().createPreferenceScreen(getActivity()));
        }
    }

    private PreferenceScreen screen(Activity activity) {
        Host host = new Host();
        activity.getFragmentManager().beginTransaction().add(android.R.id.content, host).commit();
        activity.getFragmentManager().executePendingTransactions();
        return host.getPreferenceScreen();
    }

    @Test public void nativeFactoryProducesOneCategoryWithSearchableRows() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        PreferenceScreen scratch = screen(activity);
        PreferenceCategory rows = SettingsHub.createCategory(activity, scratch);
        assertSame(rows, scratch.getPreference(0));
        assertEquals(SettingsHub.TITLE, rows.getTitle());
        assertEquals(2, rows.getPreferenceCount());
        for (int index = 0; index < rows.getPreferenceCount(); index++) {
            assertTrue(rows.getPreference(index).hasKey());
            assertTrue(rows.getPreference(index).isSelectable());
            assertFalse(rows.getPreference(index).isPersistent());
        }
        assertEquals(0, activity.getFragmentManager().getBackStackEntryCount());
    }

    @Test public void resetAndNativeUndoRestoreBothControls() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        var prefs = activity.getSharedPreferences("hub-test", 0);
        prefs.edit().putInt("collection", 11).putInt("sound", 1).apply();
        PreferenceCategory rows = SettingsHub.createCategory(activity, screen(activity));

        SettingsHub.reset(activity, rows);
        assertEquals(0, prefs.getInt("collection", -1));
        assertEquals(0, prefs.getInt("sound", -1));
        assertEquals("0", rows.findPreference("collection").getSummary());
        assertEquals("0", rows.findPreference("sound").getSummary());
        assertNotNull(SettingsActionBanner.undo);
        SettingsActionBanner.undo.run();

        assertEquals(11, prefs.getInt("collection", -1));
        assertEquals(1, prefs.getInt("sound", -1));
        assertEquals("11", rows.findPreference("collection").getSummary());
        assertEquals("1", rows.findPreference("sound").getSummary());
    }
}
