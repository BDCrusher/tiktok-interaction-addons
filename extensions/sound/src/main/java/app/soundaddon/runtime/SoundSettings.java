package app.soundaddon.runtime;

import android.app.Fragment;
import android.content.Context;
import android.preference.PreferenceScreen;
import android.preference.SwitchPreference;
import app.bdcrusher.runtime.SettingsHub;
import app.bdcrusher.runtime.SettingsPage;
import app.morphe.extension.tiktok.settings.preference.SettingsMenuPreference;

@SuppressWarnings("deprecation")
public final class SoundSettings implements SettingsHub.Feature {
    static final String KEY = SettingsHub.KEY;
    public SoundSettings() {}
    public static void install(Fragment host, Context context, PreferenceScreen screen) {
        SettingsHub.install(host, context, screen);
    }
    public static void refresh(Fragment host) { SettingsHub.refresh(host); }
    @Override public Fragment page() { return new Page(); }
    @Override public int changes(Context context) { return SoundPreferences.enabled(context) ? 0 : 1; }
    @Override public String summary() { return "Hold the music disc to save a sound in TikTok"; }

    public static final class Page extends SettingsPage {
        @Override protected String pageTitle() { return "Sound button actions"; }

        @Override protected void addControls(Context context, PreferenceScreen screen) {
            SwitchPreference toggle = toggle(context, "sound_actions_addon.enabled", "Sound button actions",
                "Hold the disc to save a sound.", SoundPreferences.enabled(context),
                SettingsMenuPreference.Icon.PLAYBACK);
            toggle.setOnPreferenceChangeListener((preference, value) -> {
                SoundPreferences.enabled(context, (Boolean) value);
                return true;
            });
            screen.addPreference(toggle);
        }
    }
}
