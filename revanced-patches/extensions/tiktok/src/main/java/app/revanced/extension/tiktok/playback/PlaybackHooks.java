package app.revanced.extension.tiktok.playback;

import android.os.SystemClock;
import app.revanced.extension.shared.Utils;
import app.revanced.extension.tiktok.settings.Settings;

public final class PlaybackHooks {
    private PlaybackHooks() {}

    // Some network configuration runs before the extension receives the app context.
    public static int preload(int bytes) {
        return PlaybackPolicy.preload(bytes, Utils.getContext() != null && Settings.LIGHT_PRELOAD.get());
    }

    public static int concurrency(int tasks) {
        return PlaybackPolicy.concurrency(tasks, Utils.getContext() != null && Settings.LIGHT_PRELOAD.get());
    }

    public static int buffer(int time) {
        return PlaybackPolicy.buffer(time, Utils.getContext() != null && Settings.EXTRA_BUFFER.get());
    }

    public static int retries(int count) {
        return PlaybackPolicy.retries(count, Utils.getContext() != null && Settings.MEDIA_RETRY.get());
    }

    public static boolean dash(boolean original) {
        return original || (Utils.getContext() != null && Settings.DASH_ABR.get());
    }

    public static boolean quic(boolean original) {
        return original && (Utils.getContext() == null || !Settings.NO_CRONET_QUIC.get());
    }

    private static int stalls, decoderWaits, retryEvents, errors, starts;
    private static long preparedAt, totalStartMs;
    private static String pending;

    public static synchronized void prepare(String id) {
        pending = id;
        preparedAt = SystemClock.elapsedRealtime();
    }

    public static synchronized void frame(String id) {
        if (pending == null || !pending.equals(id)) return;
        long elapsed = SystemClock.elapsedRealtime() - preparedAt;
        pending = null;
        if (elapsed >= 0 && elapsed < 60000) {
            totalStartMs += elapsed;
            starts++;
        }
    }

    public static synchronized void waiting(boolean active) { if (active) stalls++; }
    public static synchronized void decoding(boolean active) { if (active) decoderWaits++; }
    public static synchronized void retried() { retryEvents++; }
    public static synchronized void failed() { errors++; }

    public static synchronized String stats(boolean ru) {
        String mean = starts == 0 ? "—" : (totalStartMs / starts) + (ru ? " мс" : " ms");
        return (ru ? "Первый кадр в среднем — " : "Mean time to first frame — ") + mean
                + (ru ? "\nИзмерений — " : "\nSamples — ") + starts
                + (ru ? "\nСобытия буферизации — " : "\nBuffering events — ") + stalls
                + (ru ? "\nОжидания декодера — " : "\nDecoder waits — ") + decoderWaits
                + (ru ? "\nПовторные попытки — " : "\nRetry events — ") + retryEvents
                + (ru ? "\nОшибки плеера — " : "\nPlayer errors — ") + errors + NetworkHooks.stats(ru);
    }

    public static synchronized void reset() {
        NetworkHooks.reset();
        stalls = decoderWaits = retryEvents = errors = starts = 0;
        totalStartMs = 0;
        pending = null;
    }
}
