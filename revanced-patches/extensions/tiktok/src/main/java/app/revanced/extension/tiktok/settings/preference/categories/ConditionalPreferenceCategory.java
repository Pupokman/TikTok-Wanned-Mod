package app.revanced.extension.tiktok.settings.preference.categories;

import android.content.Context;
import android.preference.ListPreference;
import app.revanced.extension.shared.settings.StringSetting;
import app.revanced.extension.tiktok.Utils;
import android.view.View;
import android.widget.TextView;
import android.preference.PreferenceCategory;
import android.preference.PreferenceScreen;

@SuppressWarnings("deprecation")
public abstract class ConditionalPreferenceCategory extends PreferenceCategory {
    public ConditionalPreferenceCategory(Context context, PreferenceScreen screen) {
        super(context);

        if (getSettingsStatus())  {
            screen.addPreference(this);
            addPreferences(context);
        }
    }

    @Override
    protected void onBindView(View view) {
        super.onBindView(view);
        TextView title = view instanceof TextView ? (TextView) view : view.findViewById(android.R.id.title);
        if (title != null) title.setTextColor(0xff73f2dc);
    }

    protected ListPreference choice(Context context, String title, StringSetting setting,
                                  String[] ids, String[] labels) {
        ListPreference list = new ListPreference(context) {
            @Override
            protected void onBindView(View view) {
                super.onBindView(view);
                Utils.setTitleAndSummaryColor(view);
            }
        };
        list.setKey(setting.key);
        list.setTitle(title);
        list.setDialogTitle(title);
        list.setEntries(labels);
        list.setEntryValues(ids);
        list.setValue(setting.get());
        list.setSummary("%s");
        addPreference(list);
        return list;
    }

    public abstract boolean getSettingsStatus();

    public abstract void addPreferences(Context context);
}

