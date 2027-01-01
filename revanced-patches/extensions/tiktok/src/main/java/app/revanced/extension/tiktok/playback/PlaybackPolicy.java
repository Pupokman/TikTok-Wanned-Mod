package app.revanced.extension.tiktok.playback;

public final class PlaybackPolicy {
    private PlaybackPolicy() {}

    static int preload(int bytes, boolean enabled) {
        return enabled && bytes > 384 * 1024 ? 384 * 1024 : bytes;
    }

    static int concurrency(int tasks, boolean enabled) {
        return enabled && tasks > 1 ? 1 : tasks;
    }

    static int buffer(int time, boolean enabled) {
        return enabled && time == 5000 ? 8000 : time;
    }

    static int retries(int count, boolean enabled) {
        return enabled && count == 0 ? 1 : count;
    }
}
