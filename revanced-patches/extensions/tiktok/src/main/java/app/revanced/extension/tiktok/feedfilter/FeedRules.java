package app.revanced.extension.tiktok.feedfilter;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** One immutable snapshot per feed response. Zero upper bounds mean no limit. */
public final class FeedRules {
    public static final int MAX_TEXT = 2048;
    private static final FeedRules NONE = new FeedRules("", false, 0, 0, 0, 0, 0, 0);
    private static volatile FeedRules cached = NONE;

    public final String terms;
    public final boolean following;
    public final long seconds, days, minViews, maxViews, minLikes, maxLikes;
    private final List<String> phrases = new ArrayList<>();
    private final List<String> authors = new ArrayList<>();
    private final String value;

    public FeedRules(String terms, boolean following, long seconds, long days,
                     long minViews, long maxViews, long minLikes, long maxLikes) {
        if (terms.length() > MAX_TEXT || seconds < 0 || days < 0 || minViews < 0 || minLikes < 0
                || (maxViews != 0 && maxViews < minViews) || (maxLikes != 0 && maxLikes < minLikes)) {
            throw new IllegalArgumentException("Invalid feed limits");
        }
        this.terms = terms.trim();
        this.following = following;
        this.seconds = seconds;
        this.days = days;
        this.minViews = minViews;
        this.maxViews = maxViews;
        this.minLikes = minLikes;
        this.maxLikes = maxLikes;
        for (String entry : this.terms.toLowerCase(Locale.ROOT).split("[,;\\r\\n]")) {
            String word = entry.trim();
            if (word.startsWith("@")) {
                if (word.length() > 1) authors.add(word.substring(1));
            } else if (!word.isEmpty()) {
                phrases.add(word);
            }
        }
        // Keep free text last, including any literal pipes or newlines.
        value = (phrases.isEmpty() && authors.isEmpty() && seconds == 0 && days == 0
                && minViews == 0 && maxViews == 0 && minLikes == 0 && maxLikes == 0) ? ""
                : (following ? "1" : "0") + "|" + seconds + "|" + days + "|" + minViews
                  + "|" + maxViews + "|" + minLikes + "|" + maxLikes + "|" + this.terms;
    }

    public String encode() {
        return value;
    }

    public static FeedRules read(String input) {
        if (input == null || input.isEmpty() || input.length() > MAX_TEXT + 128) return NONE;
        FeedRules previous = cached;
        if (previous.value.equals(input)) return previous;
        String[] parts = input.split("\\|", 8);
        if (parts.length != 8 || !(parts[0].equals("1") || parts[0].equals("0"))) return NONE;
        try {
            FeedRules rules = new FeedRules(parts[7], parts[0].equals("1"),
                    Long.parseLong(parts[1]), Long.parseLong(parts[2]), Long.parseLong(parts[3]),
                    Long.parseLong(parts[4]), Long.parseLong(parts[5]), Long.parseLong(parts[6]));
            cached = rules;
            return rules;
        } catch (IllegalArgumentException ignored) {
            return NONE;
        }
    }

    public boolean active(boolean isFollowing) {
        return !value.isEmpty() && (!isFollowing || following);
    }

    boolean needsAuthor() {
        return !authors.isEmpty();
    }

    boolean needsStats() {
        return minViews != 0 || maxViews != 0 || minLikes != 0 || maxLikes != 0;
    }

    boolean matches(String caption, String author, int durationMs, long created, long now,
                    long views, long likes) {
        if (seconds > 0 && durationMs > 0 && (durationMs - 1L) / 1000 >= seconds) return true;
        if (days > 0 && created > 0 && created < now && (now - created - 1) / 86400 >= days) return true;
        if (outside(views, minViews, maxViews) || outside(likes, minLikes, maxLikes)) return true;
        if (author != null && authors.contains(author.toLowerCase(Locale.ROOT))) return true;
        if (caption != null && !phrases.isEmpty()) {
            String normalized = caption.toLowerCase(Locale.ROOT);
            for (String phrase : phrases) {
                if (normalized.contains(phrase)) return true;
            }
        }
        return false;
    }

    private static boolean outside(long count, long min, long max) {
        return count >= 0 && (count < min || (max > 0 && count > max));
    }
}
