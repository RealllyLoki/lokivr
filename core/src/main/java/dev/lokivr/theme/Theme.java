package dev.lokivr.theme;

/**
 * The three shipped themes (spec 4). IDs are the config values.
 */
public enum Theme {
    /** Tema 1 - pure black / white / grey, maximum contrast. */
    MONOCHROME("monochrome", "lokivr.theme.monochrome"),
    /** Tema 2 - dark glass with blue/violet accents. */
    HORIZON_GLASS("horizon_glass", "lokivr.theme.horizon_glass"),
    /** Tema 3 - Backrooms amber / liminal fluorescent. */
    BACKROOMS_AMBER("backrooms_amber", "lokivr.theme.backrooms_amber");

    public final String id;
    public final String translationKey;

    Theme(String id, String translationKey) {
        this.id = id;
        this.translationKey = translationKey;
    }

    public static Theme byId(String id) {
        for (Theme t : values()) if (t.id.equalsIgnoreCase(id)) return t;
        return HORIZON_GLASS;
    }

    public Theme next() { return values()[(ordinal() + 1) % values().length]; }
}
