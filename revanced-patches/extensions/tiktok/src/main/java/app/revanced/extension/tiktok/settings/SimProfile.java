package app.revanced.extension.tiktok.settings;

public final class SimProfile {
    public static final SimProfile DEFAULT = new SimProfile("by", "25701", "A1");
    public static final SimProfile MTS = new SimProfile("by", "25702", "MTS");
    public static final SimProfile LATVIA = new SimProfile("lv", "24701", "LMT");

    // PLMN codes from the MCC/MNC register. Keep each country and carrier together.
    public static final SimProfile[] CHOICES = {
            DEFAULT, MTS, new SimProfile("de", "26201", "Telekom"),
            new SimProfile("kz", "40102", "Kcell"), LATVIA,
            new SimProfile("nl", "20408", "KPN"), new SimProfile("pl", "26003", "Orange"),
            new SimProfile("us", "310260", "T-Mobile"), new SimProfile("fi", "24421", "Elisa"),
            new SimProfile("jp", "44010", "NTT DOCOMO")
    };

    public static int index(String iso, String code, String name) {
        for (int i = 0; i < CHOICES.length; i++) {
            SimProfile p = CHOICES[i];
            if (p.iso.equalsIgnoreCase(iso) && p.code.equals(code) && p.name.equalsIgnoreCase(name)) return i;
        }
        return CHOICES.length;
    }

    public final String iso, code, name;

    private SimProfile(String iso, String code, String name) {
        this.iso = iso;
        this.code = code;
        this.name = name;
    }

    // Older releases removed individual keys equal to the Latvian defaults.
    static SimProfile upgrade(String iso, String code, String name) {
        if ((iso == null || LATVIA.iso.equalsIgnoreCase(iso))
                && (code == null || LATVIA.code.equals(code))
                && (name == null || LATVIA.name.equalsIgnoreCase(name))) return DEFAULT;
        SimProfile base = LATVIA;
        if ("by".equalsIgnoreCase(iso) || (code != null && code.startsWith("257"))) {
            base = MTS.code.equals(code) || "MTS".equalsIgnoreCase(name) ? MTS : DEFAULT;
        }
        return new SimProfile(iso == null ? base.iso : iso,
                code == null ? base.code : code, name == null ? base.name : name);
    }
}
