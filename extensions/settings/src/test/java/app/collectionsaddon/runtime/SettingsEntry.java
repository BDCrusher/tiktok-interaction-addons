package app.collectionsaddon.runtime;

import android.content.Context;
import android.preference.Preference;
import app.bdcrusher.runtime.SettingsHub;

/** Test-only optional adapter. */
@SuppressWarnings("deprecation")
public final class SettingsEntry implements SettingsHub.Feature {
    @Override public String key() { return "collection"; }
    @Override public Preference createRow(Context context) {
        Preference row = new Preference(context);
        row.setKey(key());
        row.setPersistent(false);
        refresh(row);
        return row;
    }
    @Override public boolean isAtDefault(Context context) { return value(context) == 0; }
    @Override public Runnable resetWithUndo(Context context) {
        int old = value(context);
        setValue(context, 0);
        return () -> setValue(context, old);
    }
    @Override public void refresh(Preference row) { row.setSummary(Integer.toString(value(row.getContext()))); }
    private int value(Context context) { return context.getSharedPreferences("hub-test", 0).getInt(key(), 0); }
    private void setValue(Context context, int value) {
        context.getSharedPreferences("hub-test", 0).edit().putInt(key(), value).apply();
    }
}
