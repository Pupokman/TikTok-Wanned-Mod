package app.revanced.extension.tiktok.settings.preference;

public class ForkReleaseTest {
    public static void main(String[] args) {
        if (!ForkRelease.releasesApi(true, "123").equals("https://api.github.com/repositories/123/releases?per_page=10")
                || !ForkRelease.releasesApi(false, "123").endsWith("/repositories/123/releases/latest")
                || !ForkRelease.releasesApi(false, "local").equals("https://api.github.com/repos/" + ForkRelease.REPO + "/releases/latest"))
            throw new AssertionError("release lookup endpoint");
        String current = "v48.3.3-fixed.2";
        for (String latest : new String[]{"v48.3.3-fixed.10", "v48.3.4-fixed.1",
                "v48.10.1-fixed.1", "v49.0.0-fixed.1"}) {
            if (!ForkRelease.newer(latest, current)) throw new AssertionError(latest);
            if (ForkRelease.newer(current, latest)) throw new AssertionError(current);
        }
        if (ForkRelease.newer(current, current)) throw new AssertionError("same build");
        String beta = current + "-beta.1";
        if (!ForkRelease.newer("v48.4.2-fixed.3", "v48.4.2-fixed.3-beta.2")
                || ForkRelease.newer("v48.4.2-fixed.3-beta.2", "v48.4.2-fixed.3")) throw new AssertionError("promotion");
        if (!ForkRelease.newer(current, beta) || ForkRelease.newer(beta, current)
                || ForkRelease.newer("v48.3.3-fixed.1", beta)
                || !ForkRelease.newer(current + "-beta.2", beta)) throw new AssertionError("beta order");
        try {
            ForkRelease.newer("v48.3.3-fixed.3/other", current);
            throw new AssertionError("invalid tag accepted");
        } catch (IllegalArgumentException expected) {
            System.out.println("Release comparison tests passed");
        }
    }
}
