package app.revanced.extension.tiktok.feedfilter;

public final class FeedRulesTest {
    private static void check(boolean result) {
        if (!result) throw new AssertionError();
    }

    public static void main(String[] args) {
        FeedRules none = FeedRules.read("");
        check(!none.active(true) && !none.active(false));
        check(!FeedRules.read("truncated").active(false));
        check(!FeedRules.read("0|0|0|5|1|0|0|tag").active(false));
        check(!FeedRules.read("0|0|0|0|0|0|-1|tag").active(false));
        check(!FeedRules.read("0|9223372036854775808|0|0|0|0|0|").active(false));
        check(new FeedRules(" , ; ", true, 0, 0, 0, 0, 0, 0).encode().isEmpty());
        FeedRules terms = new FeedRules(" #КОТ, Розыгрыш призов\n@Abc; a|b; [.*", false, 0, 0, 0, 0, 0, 0);
        FeedRules rules = FeedRules.read(terms.encode());
        check(rules.encode().equals(terms.encode()));
        check(rules.active(false) && !rules.active(true));
        for (String caption : new String[]{"сегодня #Кот", "РоЗыГрЫш Призов!", "a|b", "[.*"}) {
            check(rules.matches(caption, null, 0, 0, 0, -1, -1));
        }
        check(rules.matches(null, "ABC", 0, 0, 0, -1, -1));
        check(!rules.matches("hello @abc", "abc2", 0, 0, 0, 0, 0));
        check(!rules.matches(null, null, 0, 0, 0, 0, 0));
        FeedRules r = FeedRules.read(new FeedRules("", true, 60, 3, 5, 100, 2, 10).encode());
        check(r.active(true) && r.active(false));
        long now = 1_800_000_000L, oldest = now - 3 * 86400;
        check(!r.matches(null, null, 60000, oldest, now, 5, 10));
        check(!r.matches(null, null, 0, now + 5, now, 100, 2));
        check(!r.matches(null, null, 0, 0, now, -1, -1));
        check(r.matches(null, null, 60001, now, now, 5, 10));
        check(r.matches(null, null, 1, oldest - 1, now, 5, 10));
        for (long[] counts : new long[][]{{0, 2}, {101, 2}, {6, 1}, {6, 11}}) {
            check(r.matches("", "", 1, now, now, counts[0], counts[1]));
        }
        check(!none.matches("#кот", "abc", 60001, oldest - 1, now, 1000, 1000));
        System.out.println("Feed filter tests passed");
    }
}
