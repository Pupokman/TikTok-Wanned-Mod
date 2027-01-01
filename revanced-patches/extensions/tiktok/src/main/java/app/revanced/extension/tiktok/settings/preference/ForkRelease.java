package app.revanced.extension.tiktok.settings.preference;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class ForkRelease {
    static final String REPO = "Pupokman/tiktok-rv_testing";
    // A release built on GitHub can still find its project after a repository rename.
    static final String REPO_ID = "local";
    static final String URL = "https://github.com/" + REPO;
    static final String TAG = "local"; // Replaced by the release workflow before compilation.
    private static final Pattern FORMAT = Pattern.compile("v([0-9]+)\\.([0-9]+)\\.([0-9]+)-fixed\\.([0-9]+)(?:-beta\\.([0-9]+))?");

    static String releasesApi(boolean beta, String id) {
        String route = id.matches("[1-9][0-9]*") ? "repositories/" + id : "repos/" + REPO;
        return "https://api.github.com/" + route + (beta ? "/releases?per_page=10" : "/releases/latest");
    }

    static boolean newer(String remote, String installed) {
        Matcher left = FORMAT.matcher(remote);
        Matcher right = FORMAT.matcher(installed);
        if (!left.matches() || !right.matches()) throw new IllegalArgumentException("Unknown release tag");
        for (int i = 1; i <= 4; i++) {
            int a = Integer.parseInt(left.group(i));
            int b = Integer.parseInt(right.group(i));
            if (a != b) return a > b;
        }
        if (right.group(5) == null) return false;
        return left.group(5) == null || Integer.parseInt(left.group(5)) > Integer.parseInt(right.group(5));
    }

    private ForkRelease() {}
}
