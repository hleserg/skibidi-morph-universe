package com.skibidicraft.gmanmorph.morph;

import net.minecraft.network.chat.Component;

public enum Faction {
    HUMAN("human", 0xAAAAAA, AllianceSide.NEUTRAL),
    ASTRO("astro", 0xFF3355, AllianceSide.ASTRO),
    GMAN("gman", 0xFFD93D, AllianceSide.SKIBIDI),
    TITANS("titans", 0x44BBFF, AllianceSide.ALLIANCE),
    SCIENTISTS("scientists", 0x66FF44, AllianceSide.SKIBIDI),
    AGENTS("agents", 0xAA66FF, AllianceSide.ALLIANCE),
    SKIBIDI_ZOO("zoo", 0xFF9922, AllianceSide.SKIBIDI);

    public enum AllianceSide {
        NEUTRAL, SKIBIDI, ASTRO, ALLIANCE
    }

    public final String id;
    public final int color;
    public final AllianceSide defaultSide;

    Faction(String id, int color, AllianceSide defaultSide) {
        this.id = id;
        this.color = color;
        this.defaultSide = defaultSide;
    }

    public Component displayName() {
        return Component.translatable("faction.gman_morph." + id);
    }
}
