package app.revanced.extension.tiktok.playback;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;

final class NetworkPolicy {
    private static final class Score {
        long seen;
        int failures, samples;
        double speed;
    }

    private final LinkedHashMap<String, Score> hosts = new LinkedHashMap<>(64, .75f, true);
    int samples, changes;

    void reset() {
        hosts.clear();
        samples = changes = 0;
    }

    static String domain(String name) {
        if (name == null || name.length() > 253) return null;
        String h = name.toLowerCase(Locale.ROOT);
        if (!(h.endsWith(".tiktokcdn.com") || h.endsWith(".tiktokcdn-us.com")
                || h.endsWith(".tiktokcdn-eu.com") || h.endsWith(".byteoversea.com")
                || h.endsWith(".bytevcloudapi.com") || h.endsWith(".tiktokv.com")
                || h.endsWith(".tiktokcdn-in.com") || h.endsWith(".tiktokcdn-eu.net")
                || (h.endsWith(".akamaized.net") && h.contains("tiktok")))) return null;
        return h.matches("[a-z0-9-]+([.][a-z0-9-]+)+") ? h : null;
    }

    static String host(Object value) {
        if (!(value instanceof String)) return null;
        String url = (String) value;
        if (!url.startsWith("https://") || url.length() > 8192) return null;
        int end = url.indexOf('/', 8);
        if (end < 0) return null;
        try {
            URI uri = URI.create(url.substring(0, end));
            if (uri.getUserInfo() != null || uri.getRawQuery() != null || uri.getFragment() != null
                    || (uri.getPort() != -1 && uri.getPort() != 443)) return null;
            return domain(uri.getHost());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private Score recent(String h, long now) {
        Score s = hosts.get(h);
        if (s != null && now - s.seen > 180000) {
            hosts.remove(h);
            return null;
        }
        return s;
    }

    void observe(String h, int status, long bytes, long ms, long now) {
        boolean failure = status == 408 || (status >= 500 && status < 600);
        if (h == null || (!failure && ((status != 200 && status != 206)
                || bytes < 65536 || bytes > 1073741824L || ms < 50 || ms > 60000))) return;
        Score s = recent(h, now);
        if (s == null) {
            if (hosts.size() >= 64) hosts.remove(hosts.keySet().iterator().next());
            hosts.put(h, s = new Score());
        }
        s.seen = now;
        samples++;
        if (failure) {
            s.failures++;
        } else {
            s.failures = 0;
            double rate = (double) bytes / ms;
            s.speed = s.samples++ == 0 ? rate : s.speed * .65 + rate * .35;
        }
    }

    // Move one existing alternative to the front. Never rebuild a signed URL.
    List<?> order(List<?> links, long now) {
        if (links == null || links.size() < 2 || links.size() > 12 || hosts.isEmpty()) return links;
        String primary = host(links.get(0));
        Score first = recent(primary, now);
        if (first == null || (first.failures < 2 && first.samples < 3)) return links;
        int pick = 0;
        double best = first.failures >= 2 ? -1 : first.speed * 1.6;
        for (int i = 1; i < links.size(); i++) {
            String h = host(links.get(i));
            if (h == null) return links;
            if (h.equals(primary)) continue;
            Score s = recent(h, now);
            if (s != null && s.failures != 0) continue;
            double rate = s == null || s.samples < 3 ? 0 : s.speed;
            if (rate > best) {
                best = rate;
                pick = i;
            }
        }
        if (pick == 0) return links;
        ArrayList<Object> copy = new ArrayList<>(links);
        copy.add(0, copy.remove(pick));
        changes++;
        return copy;
    }

    static List<?> limit(List<?> variants, int[] edges, String mode) {
        if (edges.length < 2 || edges.length != variants.size()) return variants;
        int low = Integer.MAX_VALUE, high = 0;
        for (int edge : edges) {
            if (edge <= 0) return variants;
            low = Math.min(low, edge);
            high = Math.max(high, edge);
        }
        boolean max = "max".equals(mode);
        if (!max && !"360".equals(mode) && !"480".equals(mode) && !"720".equals(mode)
                && !"1080".equals(mode)) return variants;
        int cap = max ? high : Math.max(low, Integer.parseInt(mode));
        ArrayList<Object> result = new ArrayList<>();
        for (int i = 0; i < edges.length; i++) {
            if (max ? edges[i] == high : edges[i] <= cap) result.add(variants.get(i));
        }
        return result.isEmpty() || result.size() == variants.size() ? variants : result;
    }
}
