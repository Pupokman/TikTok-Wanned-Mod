package app.revanced.extension.tiktok.settings.preference.categories;

import static app.revanced.extension.tiktok.Utils.text;

import android.app.AlertDialog;
import android.content.Context;
import android.preference.Preference;
import android.preference.PreferenceScreen;
import android.view.View;
import app.revanced.extension.tiktok.Utils;
import app.revanced.extension.tiktok.playback.PlaybackHooks;
import app.revanced.extension.tiktok.settings.Settings;
import app.revanced.extension.tiktok.settings.SettingsStatus;
import app.revanced.extension.tiktok.settings.preference.TogglePreference;

@SuppressWarnings("deprecation")
public final class PlaybackCategory extends ConditionalPreferenceCategory {
    public PlaybackCategory(Context context, PreferenceScreen screen) {
        super(context, screen);
        setTitle(text(context, "Сеть и воспроизведение · Бета", "Network and playback · Beta"));
    }

    @Override
    public boolean getSettingsStatus() {
        return SettingsStatus.playbackTuning;
    }

    @Override
    public void addPreferences(Context c) {
        addPreference(new TogglePreference(c, text(c, "Меньше подгружать в ленте", "Limit feed preloading"),
                text(c, "До 384 КиБ на задачу и одна загрузка за раз. При быстрых свайпах ролики могут открываться медленнее.",
                        "Cap preload tasks at 384 KiB and limit concurrency to one. Fast scrolling may feel slower."),
                Settings.LIGHT_PRELOAD));
        addPreference(new TogglePreference(c, text(c, "Увеличить буфер", "Increase playback buffer"),
                text(c, "Если плеер запросил 5 секунд, разрешить 8. Расход трафика может вырасти.",
                        "Allow 8 seconds when the player requests 5. May use more data."),
                Settings.EXTRA_BUFFER));
        addPreference(new TogglePreference(c, text(c, "Повтор загрузки", "Retry loading"),
                text(c, "Разрешить одну попытку, если лимит повторов у загрузчика равен нулю.",
                        "Allow one retry when the media loader sets its retry limit to zero."),
                Settings.MEDIA_RETRY));
        addPreference(new TogglePreference(c, text(c, "Адаптивное качество DASH", "Adaptive DASH quality"),
                text(c, "Включить автоматический выбор качества для совместимых роликов.",
                        "Enable automatic bitrate selection for compatible videos."),
                Settings.DASH_ABR));
        addPreference(new TogglePreference(c, text(c, "Отключать QUIC в Cronet", "Disable QUIC in Cronet"),
                text(c, "Пробный режим для нестабильных сетей. Другие сетевые модули могут использовать QUIC.",
                        "Test on unstable networks. Other network stacks may still use QUIC."),
                Settings.NO_CRONET_QUIC));
        Preference metrics = new Preference(c) {
            @Override
            protected void onBindView(View view) {
                super.onBindView(view);
                Utils.setTitleAndSummaryColor(view);
            }
        };
        metrics.setTitle(text(c, "Статистика плеера", "Playback statistics"));
        metrics.setSummary(text(c, "С начала сеанса. Данные остаются в памяти приложения.",
                "Session only. Counters stay in memory on this device."));
        metrics.setOnPreferenceClickListener(pref -> {
            new AlertDialog.Builder(c).setTitle(pref.getTitle())
                    .setMessage(text(c, PlaybackHooks.stats(true), PlaybackHooks.stats(false)))
                    .setNegativeButton(text(c, "Сбросить", "Reset"), (d, i) -> PlaybackHooks.reset())
                    .setPositiveButton(android.R.string.ok, null).show();
            return true;
        });
        addPreference(metrics);
    }
}
