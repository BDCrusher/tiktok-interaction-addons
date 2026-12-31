package app.collectionsaddon.runtime;

import android.content.Context;
import android.preference.Preference;
import app.bdcrusher.runtime.SettingsHub;

@SuppressWarnings("deprecation")
public final class SettingsEntry implements SettingsHub.Feature {
    @Override public String key() { return CollectionSettings.KEY; }

    @Override public Preference createRow(Context context) {
        return new CollectionSettings(context);
    }

    @Override public boolean isAtDefault(Context context) {
        return Preferences.enabled(context) && Preferences.count(context) == Policy.DEFAULT_COUNT;
    }

    @Override public Runnable resetWithUndo(Context context) {
        boolean enabled = Preferences.enabled(context);
        int count = Preferences.count(context);
        Preferences.reset(context);
        return () -> Preferences.save(context, enabled, count);
    }

    @Override public void refresh(Preference row) {
        ((CollectionSettings) row).refresh();
    }
}
