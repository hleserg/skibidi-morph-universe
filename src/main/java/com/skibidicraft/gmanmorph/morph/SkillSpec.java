package com.skibidicraft.gmanmorph.morph;

import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public final class SkillSpec {
    public final AbilityType type;
    public final String nameKey;
    public final int colorRgb;
    public final float powerMult;
    public final int cooldownTicks;
    public final boolean hold;
    @Nullable public final OrbType orbOverride;
    public final int modeCount; // >1 means Shift+RMB cycles mode (orb color or TV screen color)

    public SkillSpec(AbilityType type, String nameKey, int colorRgb, float powerMult,
                     int cooldownTicks, @Nullable OrbType orbOverride, int modeCount) {
        this.type = type;
        this.nameKey = nameKey;
        this.colorRgb = colorRgb;
        this.powerMult = powerMult;
        this.cooldownTicks = cooldownTicks;
        this.hold = type.hold;
        this.orbOverride = orbOverride;
        this.modeCount = modeCount;
    }

    public static SkillSpec of(AbilityType type, String nameKey, int colorRgb, float powerMult, int cooldownTicks) {
        return new SkillSpec(type, nameKey, colorRgb, powerMult, cooldownTicks, null, 1);
    }

    public static SkillSpec orb(AbilityType type, String nameKey, int colorRgb, float powerMult, int cooldownTicks, OrbType orb) {
        return new SkillSpec(type, nameKey, colorRgb, powerMult, cooldownTicks, orb, 1);
    }

    public static SkillSpec multiMode(AbilityType type, String nameKey, int colorRgb, float powerMult, int cooldownTicks, int modes) {
        return new SkillSpec(type, nameKey, colorRgb, powerMult, cooldownTicks, null, modes);
    }

    public Component displayName() {
        return Component.translatable(nameKey);
    }
}
