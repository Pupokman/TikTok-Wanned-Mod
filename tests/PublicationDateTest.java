package app.revanced.extension.tiktok.feedfilter;

import java.time.Instant;
import java.util.Objects;
import java.util.TimeZone;

public final class PublicationDateTest {
    private static final TimeZone SAKHALIN = TimeZone.getTimeZone("Asia/Sakhalin");
    private static final long NOW = Instant.parse("2027-01-01T20:00:00Z").getEpochSecond();

    private static void check(String expected, String actual) {
        if (!Objects.equals(expected, actual)) throw new AssertionError(expected + " vs " + actual);
    }

    public static void main(String[] args) {
        long midnight = Instant.parse("2026-12-31T13:00:00Z").getEpochSecond();
        check("· 31.12.2026", PublicationDate.format(midnight - 1, NOW, SAKHALIN, null));
        check("· 01.01.2027", PublicationDate.format(midnight, NOW, SAKHALIN, "· 1d"));
        check("· 31.12.2026", PublicationDate.format(midnight, NOW, TimeZone.getTimeZone("UTC"), null));
        check("· 02.01.2027", PublicationDate.format(NOW, NOW, SAKHALIN, null));
        check("· 29.02.2024", PublicationDate.format(Instant.parse("2024-02-29T00:00:00Z").getEpochSecond(),
                NOW, SAKHALIN, "· old"));
        for (long invalid : new long[]{0, -1, 1, NOW + 301, NOW * 1000, Long.MAX_VALUE}) {
            check(null, PublicationDate.format(invalid, NOW, SAKHALIN, null));
            check("original", PublicationDate.format(invalid, NOW, SAKHALIN, "original"));
        }
        System.out.println("Publication date tests passed");
    }
}
