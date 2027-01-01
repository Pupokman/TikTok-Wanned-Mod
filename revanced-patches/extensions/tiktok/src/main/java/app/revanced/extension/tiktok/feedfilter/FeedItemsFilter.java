package app.revanced.extension.tiktok.feedfilter;

import com.ss.android.ugc.aweme.feed.model.Aweme;
import com.ss.android.ugc.aweme.feed.model.FeedItemList;
import com.ss.android.ugc.aweme.follow.presenter.FollowFeedList;

import app.revanced.extension.tiktok.settings.Settings;
import java.util.Iterator;
import java.util.List;

public final class FeedItemsFilter {
    private static final List<IFilter> FILTERS = List.of(
            new AdsFilter(),
            new LiveFilter(),
            new StoryFilter(),
            new ImageVideoFilter(),
            new ShopFilter()
    );

    public static void filter(FeedItemList feedItemList) {
        if (feedItemList != null) filterFeedList(feedItemList.items, item -> item, false);
    }

    public static void filter(FollowFeedList followFeedList) {
        if (followFeedList != null) filterFeedList(followFeedList.mItems, feed -> feed != null ? feed.aweme : null, true);
    }

    private static <T> void filterFeedList(List<T> list, AwemeExtractor<T> extractor, boolean following) {
        if (list == null || list.isEmpty()) return;
        FeedRules rules = FeedRules.read(Settings.FEED_RULES.get());
        boolean active = rules.active(following);
        long now = active ? System.currentTimeMillis() / 1000 : 0;
        // Could be simplified with removeIf() but requires Android 7.0+ while TikTok supports 4.0+.
        Iterator<T> iterator = list.iterator();
        while (iterator.hasNext()) {
            T container = iterator.next();
            Aweme item = extractor.extract(container);
            if (item != null && (shouldFilter(item) || (active && excluded(item, rules, now)))) {
                iterator.remove();
            }
        }
    }

    private static boolean excluded(Aweme item, FeedRules rules, long now) {
        try {
            if (item.isLive()) return false;
            var user = rules.needsAuthor() ? item.getAuthor() : null;
            var stats = rules.needsStats() ? item.getStatistics() : null;
            var video = rules.seconds > 0 && !item.isImage() && !item.isPhotoMode() ? item.getVideo() : null;
            return rules.matches(item.getDesc(), user == null ? null : user.getUniqueId(),
                    video == null ? 0 : video.getDuration(), rules.days == 0 ? 0 : item.getCreateTime(), now,
                    stats == null ? -1 : stats.getPlayCount(), stats == null ? -1 : stats.getDiggCount());
        } catch (RuntimeException | LinkageError unavailable) {
            // A different host model must never prevent loading the feed.
            return false;
        }
    }

    private static boolean shouldFilter(Aweme item) {
        for (IFilter filter : FILTERS) {
            if (filter.getEnabled() && filter.getFiltered(item)) {
                return true;
            }
        }
        return false;
    }

    @FunctionalInterface
    interface AwemeExtractor<T> {
        Aweme extract(T source);
    }
}
