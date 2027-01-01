package app.revanced.extension.tiktok.playback;

public class PlaybackPolicyTest {
    public static void main(String[] args) {
        for (int i : new int[]{-1, 0, 1, 2, 5000, 12000, 819200}) {
            if (PlaybackPolicy.preload(i, false) != i || PlaybackPolicy.concurrency(i, false) != i
                    || PlaybackPolicy.buffer(i, false) != i || PlaybackPolicy.retries(i, false) != i
                    || PlaybackPolicy.preload(i, true) != Math.min(i, 393216)
                    || PlaybackPolicy.concurrency(i, true) != Math.min(i, 1)
                    || PlaybackPolicy.buffer(i, true) != (i == 5000 ? 8000 : i)
                    || PlaybackPolicy.retries(i, true) != (i == 0 ? 1 : i)) throw new AssertionError(i);
        }
        System.out.println("Playback policy tests passed");
    }
}
