package app.revanced.extension.tiktok.settings.preference;

import static app.revanced.extension.tiktok.Utils.text;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.preference.ListPreference;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import android.preference.Preference;
import android.preference.PreferenceScreen;

import androidx.annotation.NonNull;

import app.revanced.extension.shared.Utils;
import app.revanced.extension.shared.settings.Setting;
import app.revanced.extension.shared.settings.preference.AbstractPreferenceFragment;
import app.revanced.extension.tiktok.settings.Settings;
import app.revanced.extension.tiktok.settings.preference.categories.DownloadsPreferenceCategory;
import app.revanced.extension.tiktok.settings.preference.categories.ExtensionPreferenceCategory;
import app.revanced.extension.tiktok.settings.preference.categories.FeedFilterPreferenceCategory;
import app.revanced.extension.tiktok.settings.preference.categories.PlaybackCategory;
import app.revanced.extension.tiktok.settings.preference.categories.NetworkCategory;
import app.revanced.extension.tiktok.settings.preference.categories.SimSpoofPreferenceCategory;

/**
 * Wanned Menu. One preference screen per tab, sharing the existing settings store.
 */
@SuppressWarnings("deprecation")
public class TikTokPreferenceFragment extends AbstractPreferenceFragment {

    @Override
    protected void syncSettingWithPreference(@NonNull Preference pref,
                                             @NonNull Setting<?> setting,
                                             boolean applySettingToPreference) {
        if (pref instanceof DownloadPathPreference) {
            DownloadPathPreference downloadPathPref = (DownloadPathPreference) pref;
            Setting.privateSetValueFromString(setting, downloadPathPref.getValue());
        } else {
            super.syncSettingWithPreference(pref, setting, applySettingToPreference);
        }
    }

    @Override
    protected void updateListPreferenceSummary(ListPreference pref, Setting<?> setting) {
        // These two summaries use Android's %s placeholder and include instructions.
        // Keep them intact when shared settings synchronize on open or after a change.
        if (setting == Settings.VIDEO_DNS || setting == Settings.REFRESH) return;
        super.updateListPreferenceSummary(pref, setting);
    }

    @Override
    protected void initialize() {
        final var context = getActivity();

        // Currently no resources can be compiled for TikTok (fails with aapt error).
        // So all TikTok Strings are hard coded in the extension.
        restartDialogTitle = text(context, "Нужен перезапуск", "Restart required");
        restartDialogMessage = text(context, "Чтобы применить изменения, перезапустите TikTok.", "Restart the app for this change to take effect.");
        restartDialogButtonText = text(context, "Перезапустить", "Restart");
        confirmDialogTitle = text(context, "Продолжить?", "Do you wish to proceed?");

        Utils.setIsDarkModeEnabled(true);
        PreferenceScreen feed = screen(text(context, "Лента", "Feed"));
        new FeedFilterPreferenceCategory(context, feed);
        new PlaybackCategory(context, screen(text(context, "Плеер", "Player")));
        new NetworkCategory(context, screen(text(context, "Сеть", "Network")));
        new DownloadsPreferenceCategory(context, screen(text(context, "Файлы", "Files")));
        new SimSpoofPreferenceCategory(context, screen("SIM"));
        new ExtensionPreferenceCategory(context, screen(text(context, "О моде", "About")));
        for (int i = pages.size() - 1; i >= 0; i--) {
            if (pages.get(i).getPreferenceCount() == 0) pages.remove(i);
        }
        setPreferenceScreen(pages.get(0));
    }

    private final List<PreferenceScreen> pages = new ArrayList<>();
    private final List<TextView> tabs = new ArrayList<>();

    private PreferenceScreen screen(String name) {
        PreferenceScreen page = getPreferenceManager().createPreferenceScreen(getActivity());
        page.setTitle(name);
        pages.add(page);
        return page;
    }

    public static int dp(Context context, int size) {
        return Math.round(size * context.getResources().getDisplayMetrics().density);
    }

    private static TextView label(Context c, CharSequence text, int size, int color) {
        TextView view = new TextView(c);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.CENTER);
        view.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return view;
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle state) {
        View content = super.onCreateView(inflater, container, state);
        Context c = getActivity();
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        LinearLayout bar = new LinearLayout(c);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = label(c, "‹", 34, 0xffffffff);
        back.setContentDescription(text(c, "Назад", "Back"));
        back.setOnClickListener(v -> getActivity().finish());
        bar.addView(back, dp(c, 52), dp(c, 56));
        TextView title = label(c, "Wanned Menu", 21, 0xffffffff);
        title.setGravity(Gravity.START);
        bar.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        String tag = ForkRelease.TAG;
        String version = tag.contains("-beta.") ? "Beta " + tag.substring(tag.lastIndexOf('.') + 1)
                : tag.split("-")[0];
        TextView badge = label(c, version, 13, 0xff73f2dc);
        badge.setPaddingRelative(0, 0, dp(c, 18), 0);
        bar.addView(badge);
        root.addView(bar, -1, -2);

        int gap = dp(c, 3);
        LinearLayout row = null;
        for (int i = 0; i < pages.size(); i++) {
            if (i % 3 == 0) {
                row = new LinearLayout(c);
                row.setPadding(gap * 4, 0, gap * 4, 0);
                root.addView(row, -1, -2);
            }
            PreferenceScreen page = pages.get(i);
            TextView tab = label(c, page.getTitle(), 14, 0xffffffff);
            tab.setMinHeight(dp(c, 48));
            tab.setOnClickListener(v -> select(page));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -2, 1);
            params.setMargins(gap, gap, gap, gap);
            row.addView(tab, params);
            tabs.add(tab);
        }
        root.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));
        int index = state == null ? pages.indexOf(getPreferenceScreen()) : state.getInt("wanned_tab", 0);
        select(pages.get(index < 0 || index >= pages.size() ? 0 : index));
        return root;
    }

    private void select(PreferenceScreen page) {
        if (page != getPreferenceScreen()) {
            setPreferenceScreen(page);
            updateUIToSettingValues();
        }
        for (int i = 0; i < tabs.size(); i++) {
            TextView tab = tabs.get(i);
            boolean active = pages.get(i) == page;
            tab.setSelected(active);
            tab.setTextColor(active ? 0xff0a2224 : 0xffdfe4ed);
            GradientDrawable background = new GradientDrawable();
            background.setColor(active ? 0xff73f2dc : 0xff222630);
            background.setCornerRadius(dp(tab.getContext(), 12));
            tab.setBackground(background);
        }
        if (getView() != null) {
            ListView list = getView().findViewById(android.R.id.list);
            if (list != null) list.post(() -> list.setSelection(0));
        }
    }

    @Override
    public void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt("wanned_tab", pages.indexOf(getPreferenceScreen()));
    }

    @Override
    public void onDestroyView() {
        tabs.clear();
        super.onDestroyView();
    }
}
