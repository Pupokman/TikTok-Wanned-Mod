package app.revanced.extension.tiktok.settings.preference.categories;

import static app.revanced.extension.tiktok.Utils.text;

import android.preference.ListPreference;
import app.revanced.extension.tiktok.settings.preference.InputTextPreference;
import app.revanced.extension.tiktok.playback.MediaDns;
import app.revanced.extension.tiktok.playback.NetworkHooks;
import android.content.Context;
import android.preference.PreferenceScreen;
import app.revanced.extension.tiktok.settings.Settings;
import app.revanced.extension.tiktok.settings.SettingsStatus;
import app.revanced.extension.tiktok.settings.preference.TogglePreference;

@SuppressWarnings("deprecation")
public final class NetworkCategory extends ConditionalPreferenceCategory {
    public NetworkCategory(Context context, PreferenceScreen screen) {
        super(context, screen);
        setTitle(text(context, "DNS и подключение", "DNS and connection"));
    }

    @Override
    public boolean getSettingsStatus() {
        return SettingsStatus.playbackTuning;
    }

    @Override
    public void addPreferences(Context c) {
        ListPreference dns = choice(c, text(c, "DNS для видео", "Video DNS"), Settings.VIDEO_DNS, MediaDns.IDS,
                new String[]{text(c, "Штатный", "Default"), text(c, "Яндекс", "Yandex"), "Quad9", "Quad9 ECS",
                    "NextDNS", "AdGuard", text(c, "AdGuard без фильтрации", "AdGuard unfiltered"),
                    "Mullvad", "Cloudflare", "Google"});
        dns.setSummary(text(c, "%s. Сервис получит имена видеосерверов. При сбое вернётся штатный DNS. Перезапустите TikTok.",
                "%s. The provider receives video hostnames. Falls back to normal lookup on failure. Restart TikTok."));
        InputTextPreference id = new InputTextPreference(c, text(c, "ID профиля NextDNS", "NextDNS profile ID"),
                text(c, "6 символов из настроек NextDNS. Без ID используется штатный DNS.",
                        "Six characters from NextDNS settings. Without an ID, default DNS is used."), Settings.NEXT_ID);
        dns.setOnPreferenceChangeListener((p, v) -> {
            NetworkHooks.reset();
            return true;
        });
        id.setOnPreferenceChangeListener((p, v) -> {
            if (v.toString().trim().matches("(?i)([0-9a-f]{6})?")) {
                NetworkHooks.reset();
                return true;
            }
            android.widget.Toast.makeText(c, text(c, "Укажите 6 символов от 0 до 9 и от A до F",
                    "Enter six characters from 0–9 and A–F"), android.widget.Toast.LENGTH_SHORT).show();
            return false;
        });
        addPreference(id);
        addPreference(new TogglePreference(c, text(c, "Отключать TTQUIC для видео", "Disable TTQUIC loader"),
                text(c, "Отдельная настройка загрузчика видео. Попробуйте при зависаниях и перезапустите TikTok.",
                        "Separate media loader setting. Try it for stalls and restart TikTok."), Settings.MEDIA_QUIC_OFF));
        addPreference(new TogglePreference(c, text(c, "Отключать QUIC в Cronet", "Disable QUIC in Cronet"),
                text(c, "Пробный режим для нестабильных сетей. Другие сетевые модули могут использовать QUIC.",
                        "Test on unstable networks. Other network stacks may still use QUIC."),
                Settings.NO_CRONET_QUIC));
        addPreference(new TogglePreference(c, text(c, "Выбирать запасной видеосервер", "Prefer a better video server"),
                text(c, "Менять порядок ссылок после двух ошибок сервера или при заметной разнице в скорости. Замеры остаются на телефоне.",
                        "Reorder existing links after two server errors or a large speed difference. Samples stay on your device."),
                Settings.HOST_ORDER));
    }
}
