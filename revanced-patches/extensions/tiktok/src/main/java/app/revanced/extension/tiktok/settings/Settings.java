package app.revanced.extension.tiktok.settings;

import static java.lang.Boolean.FALSE;
import static java.lang.Boolean.TRUE;

import android.content.SharedPreferences;
import app.revanced.extension.shared.settings.Setting;
import app.revanced.extension.shared.settings.BaseSettings;
import app.revanced.extension.shared.settings.BooleanSetting;
import app.revanced.extension.shared.settings.FloatSetting;
import app.revanced.extension.shared.settings.StringSetting;

public class Settings extends BaseSettings {
    public static final BooleanSetting SHOW_PUBLICATION_DATE = new BooleanSetting("wanned_publication_date", TRUE);
    public static final StringSetting FEED_RULES = new StringSetting("wanned_feed_rules_v1", "", false, false);
    public static final BooleanSetting REMOVE_ADS = new BooleanSetting("remove_ads", TRUE, true);
    public static final BooleanSetting SKIP_ADS_AT_RENDER = new BooleanSetting("skip_ads_at_render", TRUE, true);
    public static final BooleanSetting HIDE_LIVE = new BooleanSetting("hide_live", FALSE, true);
    public static final BooleanSetting HIDE_SHOP = new BooleanSetting("hide_shop", FALSE, true);
    public static final BooleanSetting HIDE_STORY = new BooleanSetting("hide_story", FALSE, true);
    public static final BooleanSetting HIDE_IMAGE = new BooleanSetting("hide_image", FALSE, true);
    public static final StringSetting DOWNLOAD_PATH = new StringSetting("down_path", "Pictures/TikTok");
    public static final BooleanSetting DOWNLOAD_WATERMARK = new BooleanSetting("down_watermark", TRUE);
    public static final BooleanSetting CLEAR_DISPLAY = new BooleanSetting("clear_display", FALSE);
    public static final FloatSetting REMEMBERED_SPEED = new FloatSetting("REMEMBERED_SPEED", 1.0f);
    public static final BooleanSetting SIM_SPOOF = new BooleanSetting("simspoof", TRUE, true);
    private static final String ISO = "simspoof_iso", CODE = "simspoof_mccmnc", NAME = "simspoof_op_name";

    static {
        SharedPreferences prefs = Setting.preferences.preferences;
        String marker = "tiktok_rv_sim_by_v1";
        if (!prefs.contains(marker)) {
            SimProfile profile = SimProfile.upgrade(prefs.getString(ISO, null),
                    prefs.getString(CODE, null), prefs.getString(NAME, null));
            SharedPreferences.Editor edit = prefs.edit().putBoolean(marker, true);
            if (profile == SimProfile.DEFAULT) {
                edit.remove(ISO).remove(CODE).remove(NAME);
            } else {
                edit.putString(ISO, profile.iso).putString(CODE, profile.code).putString(NAME, profile.name);
            }
            edit.apply();
        }
    }

    public static final StringSetting SIM_SPOOF_ISO = new StringSetting(ISO, SimProfile.DEFAULT.iso);
    public static final StringSetting SIMSPOOF_MCCMNC = new StringSetting(CODE, SimProfile.DEFAULT.code);
    public static final StringSetting SIMSPOOF_OP_NAME = new StringSetting(NAME, SimProfile.DEFAULT.name);

    public static final BooleanSetting LIGHT_PRELOAD = new BooleanSetting("rv_light_preload", TRUE, true);
    public static final BooleanSetting EXTRA_BUFFER = new BooleanSetting("rv_extra_buffer", TRUE, true);
    public static final BooleanSetting MEDIA_RETRY = new BooleanSetting("rv_media_retry", FALSE, true);
    public static final BooleanSetting DASH_ABR = new BooleanSetting("rv_dash_abr", FALSE, true);
    public static final BooleanSetting NO_CRONET_QUIC = new BooleanSetting("rv_no_cronet_quic", FALSE, true);

    public static final BooleanSetting HOST_ORDER = new BooleanSetting("rv_host_order", FALSE, false);
    public static final BooleanSetting MEDIA_QUIC_OFF = new BooleanSetting("rv_media_quic_off", FALSE, true);
    public static final BooleanSetting FEED_QUEUE = new BooleanSetting("rv_feed_queue", FALSE, true);
    public static final StringSetting WIFI_LIMIT = new StringSetting("rv_wifi_limit", "auto");
    public static final StringSetting MOBILE_LIMIT = new StringSetting("rv_mobile_limit", "auto");
    public static final StringSetting REFRESH = new StringSetting("rv_refresh", "auto");
    public static final StringSetting VIDEO_DNS = new StringSetting("rv_video_dns", "system");
    public static final StringSetting NEXT_ID = new StringSetting("rv_next_id", "",
            () -> "nextdns".equals(VIDEO_DNS.get()));
}
