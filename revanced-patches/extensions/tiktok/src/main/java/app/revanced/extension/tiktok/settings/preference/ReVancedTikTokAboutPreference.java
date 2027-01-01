package app.revanced.extension.tiktok.settings.preference;

import static app.revanced.extension.tiktok.Utils.text;

import android.content.Context;
import android.preference.Preference;
import android.view.View;

import app.revanced.extension.tiktok.Utils;

@SuppressWarnings("deprecation")
public class ReVancedTikTokAboutPreference extends Preference {
    public ReVancedTikTokAboutPreference(Context context) {
        super(context);
        setTitle(text(context, "О моде", "About the mod"));
        setSummary("TikTok Wanned Mod " + ForkRelease.TAG + "\n" + text(context,
                "Неофициальная сборка на основе thelok1s/tiktok-rv. Открыть на GitHub.",
                "Unofficial build based on thelok1s/tiktok-rv. Open on GitHub."));
    }

    @Override
    protected void onClick() {
        app.revanced.extension.shared.Utils.openLink(ForkRelease.URL);
    }

    @Override
    protected void onBindView(View view) {
        super.onBindView(view);
        Utils.setTitleAndSummaryColor(view);
    }
}
