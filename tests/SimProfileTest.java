package app.revanced.extension.tiktok.settings;

public class SimProfileTest {
    static void check(boolean ok) {
        if (!ok) throw new AssertionError("Unexpected SIM profile");
    }

    public static void main(String[] args) {
        for (int i = 0; i < SimProfile.CHOICES.length; i++) {
            SimProfile p = SimProfile.CHOICES[i];
            check(i == SimProfile.index(p.iso, p.code, p.name));
            check(p.iso.matches("[a-z]{2}") && p.code.matches("[0-9]{5,6}"));
        }
        check(SimProfile.index("by", "25701", "A1") == 0);
        check(SimProfile.upgrade(null, null, null) == SimProfile.DEFAULT);
        check(SimProfile.upgrade("lv", "24701", "LMT") == SimProfile.DEFAULT);
        check(SimProfile.upgrade(null, "24701", null) == SimProfile.DEFAULT);
        check(SimProfile.upgrade("by", null, null).code.equals("25701"));
        check(SimProfile.upgrade(null, "25702", null).name.equals("MTS"));
        check(SimProfile.upgrade("xx", "12345", "My SIM").name.equals("My SIM"));
        check(SimProfile.index("xx", "12345", "My SIM") == SimProfile.CHOICES.length);
        System.out.println("SIM profile selection and upgrade tests passed");
    }
}
