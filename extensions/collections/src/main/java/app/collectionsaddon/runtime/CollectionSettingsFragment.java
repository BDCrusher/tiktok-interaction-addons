package app.collectionsaddon.runtime;

import android.content.Context;
import android.graphics.Typeface;
import android.preference.Preference;
import android.preference.PreferenceScreen;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import app.bdcrusher.runtime.PopupStyle;
import app.bdcrusher.runtime.SettingsPage;
import app.morphe.extension.tiktok.settings.preference.SettingsUi;

/** Uses the settings host's row renderer with an inline collection slider. */
@SuppressWarnings("deprecation")
public final class CollectionSettingsFragment extends SettingsPage {
    @Override protected String pageTitle() { return "Collection popup"; }

    @Override protected void addControls(Context context, PreferenceScreen screen) {
        screen.addPreference(new CountPreference(context));
    }

    private static final class CountPreference extends Preference {
        CountPreference(Context context) {
            super(context);
            setKey("collections_addon.count");
            setTitle("Collections before More");
            setSummary("Hold Favorites to choose a collection.");
            setSelectable(false);
            setPersistent(false);
        }

        @Override protected View onCreateView(ViewGroup parent) {
            Context context = getContext();
            LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.VERTICAL);
            TextView title = SettingsUi.text(context, "", 16, SettingsUi.textPrimary(), Typeface.NORMAL);
            title.setId(android.R.id.title);
            row.addView(title);
            TextView summary = SettingsUi.text(context, "", 13, SettingsUi.textSecondary(), Typeface.NORMAL);
            summary.setId(android.R.id.summary);
            row.addView(summary);
            TextView value = SettingsUi.text(context, "", 13, SettingsUi.accent(), Typeface.BOLD);
            value.setTag("collections_addon.count.value");
            row.addView(new CountSlider(context), new LinearLayout.LayoutParams(-1, -2));
            row.addView(value);
            return row;
        }

        @Override protected void onBindView(View view) {
            super.onBindView(view);
            Context context = getContext();
            TextView valueLabel = view.findViewWithTag("collections_addon.count.value");
            CountSlider slider = view.findViewWithTag("collections_addon.count.slider");
            slider.setOnSeekBarChangeListener(null);
            slider.value(Preferences.enabled(context) ? Preferences.count(context) : 0);
            slider.setEnabled(isEnabled());
            updateValue(valueLabel, slider);
            slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar control, int progress, boolean fromUser) {
                    int current = Preferences.enabled(context) ? Preferences.count(context) : 0;
                    if (fromUser && progress != current) {
                        Preferences.save(context, progress > 0, progress > 0 ? progress : Preferences.count(context));
                        PopupStyle.haptic(control);
                    }
                    updateValue(valueLabel, slider);
                }
                @Override public void onStartTrackingTouch(SeekBar control) {}
                @Override public void onStopTrackingTouch(SeekBar control) {}
            });
        }

        private static void updateValue(TextView label, CountSlider slider) {
            String value = slider.value() == 0 ? "Off" : Integer.toString(slider.value());
            label.setText(value);
            slider.setContentDescription("Collections before More: " + value);
        }
    }

}
