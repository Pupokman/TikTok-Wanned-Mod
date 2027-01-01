package app.revanced.extension.tiktok.playback;

import android.app.Activity;
import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Build;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Display;
import android.view.Window;
import android.view.WindowManager;
import app.revanced.extension.shared.Utils;
import app.revanced.extension.tiktok.settings.Settings;
import com.ss.android.ugc.playerkit.simapicommon.model.SimBitRate;
import java.lang.ref.WeakReference;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Future;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import org.json.JSONArray;
import org.json.JSONObject;

public final class NetworkHooks {
    private NetworkHooks() {}
    private static final NetworkPolicy policy = new NetworkPolicy();
    private static Network active;
    private static int kind, generation, limited, dnsHits, dnsMisses;
    private static long nextCheck, retryAt;
    private static boolean ipv4;
    private static String resolver;
    private static final ThreadPoolExecutor pool = new ThreadPoolExecutor(
            0, 2, 10, TimeUnit.SECONDS, new SynchronousQueue<>());

    private static synchronized int network(long now) {
        if (now < nextCheck) return kind;
        nextCheck = now + 1500;
        Network current = null;
        int transport = 0;
        boolean hasV4 = false;
        try {
            if (Build.VERSION.SDK_INT >= 23 && Utils.getContext() != null) {
                ConnectivityManager cm = (ConnectivityManager) Utils.getContext()
                        .getSystemService(Context.CONNECTIVITY_SERVICE);
                current = cm.getActiveNetwork();
                NetworkCapabilities caps = current == null ? null : cm.getNetworkCapabilities(current);
                if (caps != null) {
                    if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) transport = 1;
                    else if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) transport = 2;
                    if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) transport |= 4;
                    android.net.LinkProperties links = cm.getLinkProperties(current);
                    if (links != null) for (android.net.LinkAddress address : links.getLinkAddresses()) {
                        if (address.getAddress() instanceof Inet4Address) hasV4 = true;
                    }
                } else current = null;
            }
        } catch (RuntimeException ignored) { current = null; transport = 0; }
        if (!java.util.Objects.equals(current, active) || transport != kind || ipv4 != hasV4) {
            active = current;
            kind = transport;
            ipv4 = hasV4;
            clearNetwork();
        }
        return kind;
    }

    private static void clearNetwork() {
        policy.reset();
        generation++;
        dnsHits = dnsMisses = 0;
        retryAt = 0;
    }

    public static InetAddress[] resolve(String name) {
        if (Utils.getContext() == null || Looper.myLooper() == Looper.getMainLooper()) return null;
        String provider = Settings.VIDEO_DNS.get();
        if ("system".equals(provider)) return null;
        String host = NetworkPolicy.domain(name);
        if (host == null) return null;
        String endpoint = MediaDns.endpoint(provider, Settings.NEXT_ID.get().trim().toLowerCase(Locale.ROOT));
        if (endpoint == null) return null;
        final int start;
        synchronized (NetworkHooks.class) {
            long now = SystemClock.elapsedRealtime();
            network(now);
            if (!endpoint.equals(resolver)) {
                resolver = endpoint;
                clearNetwork();
            }
            if (active == null || !ipv4 || now < retryAt) return null;
            start = generation;
        }
        Future<InetAddress[]> task = null;
        InetAddress[] result = null;
        try {
            task = pool.submit(() -> MediaDns.query(host, endpoint));
            result = task.get(1100, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (java.util.concurrent.RejectedExecutionException busy) {
            return null;
        } catch (Exception ignored) {
            // The stock resolver remains the fallback on timeouts and malformed replies.
        } finally {
            if (task != null && !task.isDone()) task.cancel(true);
        }
        synchronized (NetworkHooks.class) {
            nextCheck = 0;
            long now = SystemClock.elapsedRealtime();
            network(now);
            if (generation != start) return null;
            if (result == null) {
                dnsMisses++;
                retryAt = now + 30000;
            } else dnsHits++;
            return result;
        }
    }

    public static List<?> rates(List<?> list) {
        if (list == null || list.size() < 2 || list.size() > 64 || Utils.getContext() == null) return list;
        String wifi = Settings.WIFI_LIMIT.get(), mobile = Settings.MOBILE_LIMIT.get();
        if ("auto".equals(wifi) && "auto".equals(mobile)) return list;
        try {
            int type = network(SystemClock.elapsedRealtime()) & 3;
            String mode = type == 1 ? wifi : type == 2 ? mobile : "auto";
            if ("auto".equals(mode)) return list;
            int[] sizes = new int[list.size()];
            for (int i = 0; i < sizes.length; i++) {
                Object item = list.get(i);
                if (!(item instanceof SimBitRate)) return list;
                SimBitRate rate = (SimBitRate) item;
                sizes[i] = Math.min(rate.getVideoHeight(), rate.getVideoWidth());
            }
            List<?> filtered = NetworkPolicy.limit(list, sizes, mode);
            if (filtered != list) synchronized (NetworkHooks.class) { limited++; }
            return filtered;
        } catch (RuntimeException | LinkageError ignored) { return list; }
    }

    public static List<?> links(List<?> list) {
        if (list == null || list.size() < 2 || Utils.getContext() == null || !Settings.HOST_ORDER.get()) return list;
        synchronized (NetworkHooks.class) {
            long now = SystemClock.elapsedRealtime();
            network(now);
            try { return active == null ? list : policy.order(list, now); }
            catch (RuntimeException ignored) { return list; }
        }
    }

    public static void sample(String log) {
        if (log == null || log.length() < 20 || log.length() > 32768 || log.charAt(0) != '{'
                || Utils.getContext() == null || !Settings.HOST_ORDER.get()) return;
        if (!log.contains("cur_host") && !log.contains("ori_url") && !log.contains("effective_url")) return;
        try {
            JSONObject entry = new JSONObject(log);
            JSONArray rows = entry.optJSONArray("down_list");
            if (rows == null) rows = entry.optJSONArray("req_log");
            if (rows == null) observe(entry);
            else for (int i = 0; i < Math.min(8, rows.length()); i++) observe(rows.optJSONObject(i));
        } catch (Exception ignored) { /* Ignore unrecognized telemetry. */ }
    }

    private static void observe(JSONObject row) {
        if (row == null) return;
        String host = NetworkPolicy.domain(row.optString("cur_host"));
        if (host == null) host = NetworkPolicy.host(row.optString("effective_url", row.optString("ori_url")));
        if (host == null) return;
        int status = row.optInt("reply_code", row.optInt("http_code", row.optInt("net_status_code", -1)));
        long bytes = row.optLong("down_size", row.optLong("dl_size", -1));
        long ms = row.optLong("active_dl_dur", row.optLong("download_duration", -1));
        synchronized (NetworkHooks.class) {
            long now = SystemClock.elapsedRealtime();
            network(now);
            if (active != null) policy.observe(host, status, bytes, ms, now);
        }
    }

    public static boolean queue(boolean value) {
        return value || (Utils.getContext() != null && Settings.FEED_QUEUE.get());
    }

    public static int mediaOption(int key, int value) {
        return key == 7352 ? mediaQuic(value) : value;
    }

    public static int mediaQuic(int value) {
        return value > 0 && Utils.getContext() != null && Settings.MEDIA_QUIC_OFF.get() ? 0 : value;
    }

    private static WeakReference<Window> requested = new WeakReference<>(null);
    private static float before, applied;

    public static void resume(Activity screen) {
        if (screen == null || Build.VERSION.SDK_INT < 23 || Utils.getContext() == null
                || Looper.myLooper() != Looper.getMainLooper()) return;
        try {
            String mode = Settings.REFRESH.get();
            if ("auto".equals(mode)) return;
            int target = Integer.parseInt(mode);
            Window window = screen.getWindow();
            Display display = screen.getWindowManager().getDefaultDisplay();
            Display.Mode current = display.getMode();
            for (Display.Mode m : display.getSupportedModes()) {
                if (current.getPhysicalWidth() != m.getPhysicalWidth()
                        || current.getPhysicalHeight() != m.getPhysicalHeight()
                        || Math.abs(m.getRefreshRate() - target) > 1) continue;
                WindowManager.LayoutParams params = window.getAttributes();
                if (requested.get() != window) before = params.preferredRefreshRate;
                applied = m.getRefreshRate();
                params.preferredRefreshRate = applied;
                window.setAttributes(params);
                requested = new WeakReference<>(window);
                break;
            }
        } catch (RuntimeException ignored) {}
    }

    public static void pause(Activity screen) {
        if (screen == null || requested.get() == null || Looper.myLooper() != Looper.getMainLooper()) return;
        try {
            Window window = screen.getWindow();
            if (window != requested.get()) return;
            requested.clear();
            WindowManager.LayoutParams params = window.getAttributes();
            if (params.preferredRefreshRate == applied) {
                params.preferredRefreshRate = before;
                window.setAttributes(params);
            }
        } catch (RuntimeException ignored) {}
    }

    public static synchronized String stats(boolean ru) {
        return (ru ? "\nИзменений списка качества — " : "\nQuality list changes — ") + limited
                + (ru ? "\nЗамеров CDN в этой сети — " : "\nCDN samples on this network — ") + policy.samples
                + (ru ? "\nПерестановок ссылок — " : "\nReordered lists — ") + policy.changes
                + (ru ? "\nОтветов DoH — " : "\nDoH answers — ") + dnsHits
                + (ru ? "\nНеудачных запросов DoH — " : "\nFailed DoH requests — ") + dnsMisses;
    }

    public static synchronized void reset() {
        limited = 0;
        clearNetwork();
        nextCheck = 0;
    }
}
