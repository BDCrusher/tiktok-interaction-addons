package app.soundaddon.runtime;

import android.content.Context;
import android.preference.Preference;
import android.preference.SwitchPreference;
import app.bdcrusher.runtime.SettingsHub;

@SuppressWarnings("deprecation")
public final class SoundSettings implements SettingsHub.Feature {
    private static final String KEY = "sound_actions_addon.enabled";

    @Override public String key() { return KEY; }

    @Override public Preference createRow(Context context) {
        SwitchPreference row = new SwitchPreference(context);
        row.setKey(KEY);
        row.setTitle("Sound button actions");
        row.setSummary("Hold the disc to save a sound.");
        row.setPersistent(false);
        row.setChecked(SoundPreferences.enabled(context));
        row.setOnPreferenceChangeListener((preference, value) -> {
            SoundPreferences.enabled(context, (Boolean) value);
            return true;
        });
        return row;
    }

    @Override public boolean isAtDefault(Context context) {
        return SoundPreferences.enabled(context);
    }

    @Override public Runnable resetWithUndo(Context context) {
        boolean enabled = SoundPreferences.enabled(context);
        SoundPreferences.reset(context);
        return () -> SoundPreferences.enabled(context, enabled);
    }

    @Override public void refresh(Preference row) {
        ((SwitchPreference) row).setChecked(SoundPreferences.enabled(row.getContext()));
    }
}
