package app.revanced.extension.tiktok.settings.preference.categories;

import static app.revanced.extension.tiktok.Utils.text;

import android.preference.ListPreference;
import app.revanced.extension.shared.settings.StringSetting;
import app.revanced.extension.tiktok.settings.preference.InputTextPreference;
import app.revanced.extension.tiktok.playback.MediaDns;
import app.revanced.extension.tiktok.playback.NetworkHooks;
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

    private ListPreference choice(Context context, String title, StringSetting setting,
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
        addPreference(new TogglePreference(c, text(c, "Выбирать запасной видеосервер", "Prefer a better video server"),
                text(c, "Менять порядок ссылок после двух ошибок сервера или при заметной разнице в скорости. Замеры остаются на телефоне.",
                        "Reorder existing links after two server errors or a large speed difference. Samples stay on your device."),
                Settings.HOST_ORDER));
        String auto = text(c, "Авто", "Auto");
        String[] modes = {"auto", "360", "480", "720", "1080", "max"};
        String[] labels = {auto, "≤ 360p", "≤ 480p", "≤ 720p", "≤ 1080p", text(c, "Максимум", "Highest")};
        choice(c, text(c, "Качество по Wi-Fi", "Wi-Fi quality"), Settings.WIFI_LIMIT, modes, labels);
        choice(c, text(c, "Качество в мобильной сети", "Mobile data quality"), Settings.MOBILE_LIMIT, modes, labels);
        ListPreference dns = choice(c, text(c, "DNS для видео", "Video DNS"), Settings.VIDEO_DNS, MediaDns.IDS,
                new String[]{text(c, "Штатный", "Default"), text(c, "Яндекс", "Yandex"), "Quad9", "Quad9 ECS",
                    "NextDNS", "AdGuard", text(c, "AdGuard без фильтрации", "AdGuard unfiltered"),
                    "Mullvad", "Cloudflare", "Google"});
        dns.setSummary(text(c, "%s. Сервис получит имена видеосерверов. При сбое вернётся штатный DNS. Перезапустите TikTok.",
                "%s. The provider receives video hostnames. Falls back to normal lookup on failure. Restart TikTok."));
        InputTextPreference id = new InputTextPreference(c, text(c, "ID профиля NextDNS", "NextDNS profile ID"),
                text(c, "6 символов из настроек NextDNS. Без ID используется штатный DNS.",
                        "Six characters from NextDNS settings. Without an ID, default DNS is used."), Settings.NEXT_ID);
        id.setEnabled("nextdns".equals(Settings.VIDEO_DNS.get()));
        dns.setOnPreferenceChangeListener((p, v) -> {
            id.setEnabled("nextdns".equals(v));
            NetworkHooks.reset();
            return true;
        });
        id.setOnPreferenceChangeListener((p, v) -> {
            if (v.toString().trim().matches("(?i)([0-9a-f]{6})?")) return true;
            android.widget.Toast.makeText(c, text(c, "Укажите 6 символов от 0 до 9 и от A до F",
                    "Enter six characters from 0–9 and A–F"), android.widget.Toast.LENGTH_SHORT).show();
            return false;
        });
        addPreference(id);
        addPreference(new TogglePreference(c, text(c, "Отключать TTQUIC для видео", "Disable TTQUIC loader"),
                text(c, "Отдельная настройка загрузчика видео. Попробуйте при зависаниях и перезапустите TikTok.",
                        "Separate media loader setting. Try it for stalls and restart TikTok."), Settings.MEDIA_QUIC_OFF));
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
