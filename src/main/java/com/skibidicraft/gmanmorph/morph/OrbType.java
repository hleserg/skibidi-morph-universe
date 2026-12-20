package com.skibidicraft.gmanmorph.morph;

import net.minecraft.network.chat.Component;

public enum OrbType {
    YELLOW(0, "yellow", 0xFFD93D, 0xFFFFD6),
    GREEN(1, "green", 0x3CFF6B, 0xD6FFE0),
    PURPLE(2, "purple", 0xB84DFF, 0xF0D6FF),
    CRIMSON(3, "crimson", 0xFF2244, 0xFFD6DE),
    ORANGE(4, "orange", 0xFF7711, 0xFFE8C4),
    BLUE(5, "blue", 0x22CCFF, 0xD6F6FF),
    ACID(6, "acid", 0x66FF22, 0xE2FFD6);

    public final int index;
    public final String id;
    public final int rgb;
    public final int coreRgb;

    OrbType(int index, String id, int rgb, int coreRgb) {
        this.index = index;
        this.id = id;
        this.rgb = rgb;
        this.coreRgb = coreRgb;
    }

    public OrbType next(int maxTiers) {
        int cap = Math.max(1, Math.min(maxTiers, 3));
        return values()[(index + 1) % cap];
    }

    public OrbType clamp(int maxTiers) {
        int cap = Math.max(1, Math.min(maxTiers, 3));
        return index >= cap ? YELLOW : this;
    }

    public static OrbType byIndex(int idx) {
        OrbType[] v = values();
        return (idx >= 0 && idx < v.length) ? v[idx] : YELLOW;
    }

    public static OrbType byId(String id) {
        if (id == null) return YELLOW;
        for (OrbType t : values()) {
            if (t.id.equalsIgnoreCase(id)) return t;
        }
        return YELLOW;
    }

    public Component displayName() {
        return Component.translatable("orb.gman_morph." + id);
    }
}
