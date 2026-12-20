package com.skibidicraft.gmanmorph.morph;

import net.minecraft.network.chat.Component;

public enum SizeTier {
    AUTO("auto", 0f, 0f, 0f, 1.0f, 0, 0, 1.0f),
    NORMAL("normal", 3.0f, 1.3f, 2.8f, 1.85f, 1.0, 2.0, 0.9f),
    LARGE("large", 6.8f, 2.6f, 5.8f, 3.6f, 2.0, 5.0, 1.1f),
    TITAN("titan", 15.5f, 4.2f, 12.0f, 7.5f, 3.0, 10.0, 1.45f);

    public final String id;
    public final float baseHeight;
    public final float hitboxWidth;
    public final float hitboxHeight;
    public final float cameraMult;
    public final double stepAdd;
    public final double reachAdd;
    public final float damageMult;

    SizeTier(String id, float baseHeight, float hitboxWidth, float hitboxHeight,
             float cameraMult, double stepAdd, double reachAdd, float damageMult) {
        this.id = id;
        this.baseHeight = baseHeight;
        this.hitboxWidth = hitboxWidth;
        this.hitboxHeight = hitboxHeight;
        this.cameraMult = cameraMult;
        this.stepAdd = stepAdd;
        this.reachAdd = reachAdd;
        this.damageMult = damageMult;
    }

    public SizeTier next() {
        SizeTier[] vals = values();
        return vals[(ordinal() + 1) % vals.length];
    }

    public static SizeTier byId(String id) {
        if (id == null) return AUTO;
        for (SizeTier t : values()) {
            if (t.id.equalsIgnoreCase(id)) return t;
        }
        return AUTO;
    }

    public Component displayName() {
        return Component.translatable("size.gman_morph." + id);
    }

    public Component shortTag() {
        return Component.translatable("size.gman_morph." + id + ".tag");
    }
}
