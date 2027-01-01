package app.revanced.extension.tiktok.feedfilter;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** The author row expects a middle dot and a space before its date. */
final class PublicationDate {
    // Reject zero, sentinels and timestamps predating the first musical.ly posts.
    private static final long EARLIEST = 1388534400L; // 2014-01-01 UTC

    private PublicationDate() {}

    static String format(long seconds, long nowSeconds, TimeZone zone, String original) {
        if (seconds < EARLIEST || seconds > nowSeconds + 300) return original;
        SimpleDateFormat date = new SimpleDateFormat("dd.MM.yyyy", Locale.ROOT);
        date.setTimeZone(zone);
        return "· " + date.format(new Date(seconds * 1000L));
    }
}
