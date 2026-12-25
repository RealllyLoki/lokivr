package dev.lokivr.render;

import dev.lokivr.config.LokiConfig;

/**
 * Hotbar 1-9 -> which arm fires it (spec 7).
 * Kept in core so both the HUD (arm chips) and the input layer read one truth.
 */
public final class HotbarArmAtlas {

    public enum Arm { RIGHT, LEFT, BOTH, NONE }

    private final LokiConfig cfg;

    public HotbarArmAtlas(LokiConfig cfg) { this.cfg = cfg; }

    public Arm armForSlot(int slot) {
        if (slot < 0 || slot > 8 || cfg.hotbarArms.size() != 9) return Arm.RIGHT;
        try {
            return Arm.valueOf(cfg.hotbarArms.get(slot));
        } catch (IllegalArgumentException e) {
            return Arm.RIGHT;
        }
    }

    public void setArm(int slot, Arm arm) {
        if (slot < 0 || slot > 8) return;
        while (cfg.hotbarArms.size() < 9) cfg.hotbarArms.add("RIGHT");
        cfg.hotbarArms.set(slot, arm.name());
    }

    public Arm nextArm(int slot) {
        Arm[] all = Arm.values();
        return all[(armForSlot(slot).ordinal() + 1) % all.length];
    }

    /** Should the left trigger use this slot? */
    public boolean firesLeft(int slot) {
        Arm a = armForSlot(slot);
        return a == Arm.LEFT || a == Arm.BOTH;
    }

    /** Should the right trigger use this slot? */
    public boolean firesRight(int slot) {
        Arm a = armForSlot(slot);
        return a == Arm.RIGHT || a == Arm.BOTH;
    }
}
