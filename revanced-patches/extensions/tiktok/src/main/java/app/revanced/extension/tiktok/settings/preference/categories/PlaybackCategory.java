package app.revanced.extension.tiktok.settings.preference.categories;

import static app.revanced.extension.tiktok.Utils.text;

import android.preference.ListPreference;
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
        setTitle(text(context, "Воспроизведение", "Playback"));
    }

    @Override
    public boolean getSettingsStatus() {
        return SettingsStatus.playbackTuning;
    }

    @Override
    public void addPreferences(Context c) {
        Preference speed = new Preference(c) {
            @Override
            protected void onBindView(View view) {
                super.onBindView(view);
                Utils.setTitleAndSummaryColor(view);
            }
        };
        speed.setTitle(text(c, "Скорость воспроизведения", "Playback speed"));
        speed.setSummary(Settings.REMEMBERED_SPEED.get() + "× · " + text(c, "Со следующего ролика", "From the next video"));
        speed.setOnPreferenceClickListener(pref -> {
            float[] rates = {0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f};
            String[] labels = new String[rates.length];
            int selected = -1;
            for (int i = 0; i < rates.length; i++) {
                labels[i] = rates[i] + "×";
                if (rates[i] == Settings.REMEMBERED_SPEED.get()) selected = i;
            }
            new AlertDialog.Builder(c).setTitle(pref.getTitle())
                    .setSingleChoiceItems(labels, selected, (dialog, index) -> {
                        Settings.REMEMBERED_SPEED.save(rates[index]);
                        speed.setSummary(labels[index] + " · " + text(c, "Со следующего ролика", "From the next video"));
                        dialog.dismiss();
                    }).setNegativeButton(android.R.string.cancel, null).show();
            return true;
        });
        addPreference(speed);
        addPreference(new TogglePreference(c, text(c, "Чистый экран", "Clear display"),
                text(c, "Запоминает выбор из меню ролика. Скрывает элементы поверх видео.",
                        "Remembers the in-video setting and hides controls over the video."), Settings.CLEAR_DISPLAY));
        String auto = text(c, "Авто", "Auto");
        String[] modes = {"auto", "360", "480", "720", "1080", "max"};
        String[] labels = {auto, "≤ 360p", "≤ 480p", "≤ 720p", "≤ 1080p", text(c, "Максимум", "Highest")};
        choice(c, text(c, "Качество по Wi-Fi", "Wi-Fi quality"), Settings.WIFI_LIMIT, modes, labels);
        choice(c, text(c, "Качество в мобильной сети", "Mobile data quality"), Settings.MOBILE_LIMIT, modes, labels);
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
        addPreference(new TogglePreference(c, text(c, "Очередь кадров JATO", "JATO frame queue"),
                text(c, "Эксперимент TikTok для ленты. Если прокрутка стала хуже, выключите и перезапустите приложение.",
                        "TikTok feed experiment. If scrolling gets worse, turn it off and restart."), Settings.FEED_QUEUE));
        choice(c, text(c, "Частота экрана в ленте", "Feed refresh rate"), Settings.REFRESH,
                new String[]{"auto", "60", "90", "120", "144", "165"},
                new String[]{auto, "60 Hz", "90 Hz", "120 Hz", "144 Hz", "165 Hz"})
                .setSummary(text(c, "%s. Только если экран поддерживает режим. Частота кадров ролика не меняется.",
                        "%s. Supported displays only. Does not change the video's frame rate."));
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
