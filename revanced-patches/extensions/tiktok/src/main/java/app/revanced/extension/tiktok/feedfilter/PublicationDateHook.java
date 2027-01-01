package app.revanced.extension.tiktok.feedfilter;

import com.ss.android.ugc.aweme.feed.model.Aweme;
import com.ss.android.ugc.aweme.feed.model.AwemeExtKt;

import java.util.TimeZone;

import app.revanced.extension.tiktok.settings.Settings;

public final class PublicationDateHook {
    private PublicationDateHook() {}

    /** Runs when TikTok binds an author's row, including when it reuses a feed cell. */
    public static String label(Aweme video, String original) {
        try {
            if (video == null || !Settings.SHOW_PUBLICATION_DATE.get()
                    || video.isAd() || video.isLive() || video.getIsTikTokStory()
                    || video.isPhotoMode() || video.isImage() || AwemeExtKt.isScheduleVideo(video)) {
                return original;
            }
            return PublicationDate.format(video.getCreateTime(), System.currentTimeMillis() / 1000L,
                    TimeZone.getDefault(), original);
        } catch (RuntimeException | LinkageError unsupported) {
            return original;
        }
    }
}
