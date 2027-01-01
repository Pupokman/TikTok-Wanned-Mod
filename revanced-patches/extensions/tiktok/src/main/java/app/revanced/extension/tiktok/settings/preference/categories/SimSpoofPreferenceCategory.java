package app.revanced.extension.tiktok.settings.preference.categories;

import static app.revanced.extension.tiktok.Utils.text;

import android.preference.ListPreference;
import java.util.Locale;
import android.content.Context;
import android.preference.Preference;
import android.view.View;
import app.revanced.extension.tiktok.Utils;
import app.revanced.extension.tiktok.settings.SimProfile;
import android.preference.PreferenceScreen;
import app.revanced.extension.tiktok.settings.Settings;
import app.revanced.extension.tiktok.settings.SettingsStatus;
import app.revanced.extension.tiktok.settings.preference.InputTextPreference;
import app.revanced.extension.tiktok.settings.preference.TogglePreference;

@SuppressWarnings("deprecation")
public class SimSpoofPreferenceCategory extends ConditionalPreferenceCategory {
    public SimSpoofPreferenceCategory(Context context, PreferenceScreen screen) {
        super(context, screen);
        setTitle(text(context, "Регион SIM-карты", "SIM region"));
    }


    @Override
    public boolean getSettingsStatus() {
        return SettingsStatus.simSpoofEnabled;
    }

    @Override
    public void addPreferences(Context context) {
        addPreference(new TogglePreference(
                context,
                text(context, "Подменять данные SIM-карты", "Override SIM details"),
                text(context, "По умолчанию — Беларусь, A1. После смены оператора перезапустите TikTok.", "Defaults to Belarus, A1. Restart TikTok after changing carriers."),
                Settings.SIM_SPOOF
        ));
        ListPreference country = new ListPreference(context) {
            @Override
            protected void onBindView(View view) {
                super.onBindView(view);
                Utils.setTitleAndSummaryColor(view);
            }
        };
        country.setPersistent(false);
        country.setTitle(text(context, "Страна", "Country"));
        country.setDialogTitle(country.getTitle());
        Locale locale = Locale.forLanguageTag(text(context, "ru", "en"));
        SimProfile[] choices = SimProfile.CHOICES;
        String[] labels = new String[choices.length + 1];
        String[] values = new String[labels.length];
        for (int i = 0; i < choices.length; i++) {
            SimProfile profile = choices[i];
            String label = new Locale("", profile.iso).getDisplayCountry(locale);
            labels[i] = label + " · " + (profile == SimProfile.MTS ? text(context, "МТС", "MTS") : profile.name);
            values[i] = profile.code;
        }
        labels[choices.length] = text(context, "Другая страна", "Other country");
        values[choices.length] = "custom";
        country.setEntries(labels);
        country.setEntryValues(values);
        country.setSummary("%s");
        int selected = SimProfile.index(Settings.SIM_SPOOF_ISO.get(),
                Settings.SIMSPOOF_MCCMNC.get(), Settings.SIMSPOOF_OP_NAME.get());
        country.setValueIndex(selected);
        addPreference(country);
        if (selected == choices.length) addCustomFields(context);
        country.setOnPreferenceChangeListener((pref, value) -> {
            int index = country.findIndexOfValue((String) value);
            if (index < 0) return false;
            if (index == choices.length) {
                if (getPreferenceCount() == 2) addCustomFields(context);
            } else {
                while (getPreferenceCount() > 2) removePreference(getPreference(2));
                SimProfile profile = choices[index];
                Settings.SIM_SPOOF_ISO.save(profile.iso);
                Settings.SIMSPOOF_MCCMNC.save(profile.code);
                Settings.SIMSPOOF_OP_NAME.save(profile.name);
            }
            return true;
        });
    }

    private void addCustomFields(Context context) {
        addPreference(new InputTextPreference(context,
                text(context, "Код страны", "Country ISO"), text(context, "Две буквы, например by", "Two letters, e.g. by"),
                Settings.SIM_SPOOF_ISO));
        addPreference(new InputTextPreference(context,
                text(context, "Код оператора", "Operator MCC + MNC"), text(context, "MCC и MNC вместе, например 25701", "MCC and MNC together, e.g. 25701"),
                Settings.SIMSPOOF_MCCMNC));
        addPreference(new InputTextPreference(context,
                text(context, "Название оператора", "Operator name"), text(context, "Например, A1", "For example, A1"),
                Settings.SIMSPOOF_OP_NAME));
    }
}
