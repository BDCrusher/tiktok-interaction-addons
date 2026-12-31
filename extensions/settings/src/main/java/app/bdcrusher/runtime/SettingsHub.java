package app.bdcrusher.runtime;

import android.content.Context;
import android.preference.Preference;
import android.preference.PreferenceCategory;
import android.preference.PreferenceGroup;
import android.preference.PreferenceScreen;
import app.morphe.extension.tiktok.settings.L10n;
import app.morphe.extension.tiktok.settings.preference.SettingsActionBanner;
import java.util.ArrayList;
import java.util.List;

/** Supplies rows to HushFeed's own category and preference tree. */
@SuppressWarnings("deprecation")
public final class SettingsHub {
    public static final String TITLE = "BDCrusher's Settings";

    public interface Feature {
        String key();
        Preference createRow(Context context);
        boolean isAtDefault(Context context);
        Runnable resetWithUndo(Context context);
        void refresh(Preference row);
    }

    private static final String[] ADAPTERS = {
        "app.collectionsaddon.runtime.SettingsEntry",
        "app.soundaddon.runtime.SoundSettings"
    };

    private static List<Feature> features() {
        List<Feature> features = new ArrayList<>(ADAPTERS.length);
        for (String adapter : ADAPTERS) {
            try {
                Class<?> type = Class.forName(adapter, false, SettingsHub.class.getClassLoader());
                features.add((Feature) type.getDeclaredConstructor().newInstance());
            } catch (ClassNotFoundException absent) {
                // Unselected feature: there is no row or runtime dependency.
            } catch (ReflectiveOperationException | LinkageError | RuntimeException broken) {
                throw new IllegalStateException("Cannot load selected TikTok add-on settings: " + adapter, broken);
            }
        }
        return features;
    }

    public static PreferenceCategory createCategory(Context context, PreferenceScreen screen) {
        PreferenceCategory category = new PreferenceCategory(context);
        category.setTitle(TITLE);
        screen.addPreference(category);
        for (Feature feature : features()) category.addPreference(feature.createRow(context));
        return category;
    }

    public static void reset(Context context, PreferenceGroup menu) {
        if (context == null || menu == null) return;
        List<Runnable> undo = new ArrayList<>();
        for (Feature feature : features()) {
            if (!feature.isAtDefault(context)) undo.add(feature.resetWithUndo(context));
        }
        if (undo.isEmpty()) {
            SettingsActionBanner.showNotice(context, L10n.t(context, "This page is already at its defaults"));
            return;
        }
        refresh(menu);
        SettingsActionBanner.showUndo(context, L10n.t(context, "Page reset to defaults"), () -> {
            for (Runnable restore : undo) restore.run();
            refresh(menu);
        });
    }

    private static void refresh(PreferenceGroup menu) {
        for (Feature feature : features()) {
            Preference row = menu.findPreference(feature.key());
            if (row != null) feature.refresh(row);
        }
    }

    private SettingsHub() {}
}
