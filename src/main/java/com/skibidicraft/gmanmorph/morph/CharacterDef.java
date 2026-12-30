package com.skibidicraft.gmanmorph.morph;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.ModList;
import org.jetbrains.annotations.Nullable;

public final class CharacterDef {
    public final String id;
    public final Faction faction;
    public final Faction.AllianceSide allianceSide;
    @Nullable public final String sourceModId;
    @Nullable public final ResourceLocation geo;
    @Nullable public final ResourceLocation texture;
    @Nullable public final ResourceLocation glowTexture;
    @Nullable public final ResourceLocation animation;
    @Nullable public final String idleAnim;
    @Nullable public final String walkAnim;
    @Nullable public final String attackAnim;
    @Nullable public final String shieldAnim;
    @Nullable public final String dashAnim;
    public final float rawHeight;
    public final float eyeRatio;
    public final ScaleClass scaleClass;
    public final double maxHealth;
    public final double armor;
    public final double knockbackResist;
    public final boolean canFly;
    public final boolean immuneBlindness;
    public final boolean immuneFire;
    public final float[][] muzzleOffsets;
    public final int accentColor;
    public final float meleeDamage;
    public final float shieldReduction;
    public final SkillSpec[] skills; // always length 4 for morphed forms

    public CharacterDef(
            String id, Faction faction, Faction.AllianceSide allianceSide,
            @Nullable String sourceModId,
            @Nullable String geoPath, @Nullable String texPath, @Nullable String glowPath, @Nullable String animPath,
            @Nullable String idleAnim, @Nullable String walkAnim, @Nullable String attackAnim,
            @Nullable String shieldAnim, @Nullable String dashAnim,
            float rawHeight, float eyeRatio, ScaleClass scaleClass,
            double maxHealth, double armor, double knockbackResist,
            boolean canFly, boolean immuneBlindness, boolean immuneFire,
            float[][] muzzleOffsets, int accentColor, float meleeDamage, float shieldReduction,
            SkillSpec[] skills
    ) {
        this.id = id;
        this.faction = faction;
        this.allianceSide = allianceSide;
        this.sourceModId = sourceModId;
        this.geo = (sourceModId != null && geoPath != null) ? new ResourceLocation(sourceModId, geoPath) : null;
        this.texture = (sourceModId != null && texPath != null) ? new ResourceLocation(sourceModId, texPath) : null;
        this.glowTexture = (sourceModId != null && glowPath != null) ? new ResourceLocation(sourceModId, glowPath) : null;
        this.animation = (sourceModId != null && animPath != null) ? new ResourceLocation(sourceModId, animPath) : null;
        this.idleAnim = idleAnim;
        this.walkAnim = walkAnim;
        this.attackAnim = attackAnim;
        this.shieldAnim = shieldAnim;
        this.dashAnim = dashAnim;
        this.rawHeight = Math.max(0.5f, rawHeight);
        this.eyeRatio = eyeRatio;
        this.scaleClass = scaleClass;
        this.maxHealth = maxHealth;
        this.armor = armor;
        this.knockbackResist = knockbackResist;
        this.canFly = canFly;
        this.immuneBlindness = immuneBlindness;
        this.immuneFire = immuneFire;
        this.muzzleOffsets = muzzleOffsets;
        this.accentColor = accentColor;
        this.meleeDamage = meleeDamage;
        this.shieldReduction = shieldReduction;
        this.skills = skills;
    }

    public boolean isBastion() {
        return id.equals("astro_bastion");
    }

    public boolean isObliterator() {
        return id.equals("astro_obliterator");
    }

    public boolean isWatchman() {
        return id.equals("infected_titan_tv");
    }

    public boolean isMorphed() {
        return faction != Faction.HUMAN;
    }

    public boolean isAvailable() {
        return sourceModId == null || sourceModId.equals("gman_morph") || ModList.get().isLoaded(sourceModId);
    }

    public float visualHeight(SizeTier tier) {
        if (tier == SizeTier.AUTO) return scaleClass.visualHeight;
        return tier.baseHeight;
    }

    public float hitboxWidth(SizeTier tier) {
        if (tier == SizeTier.AUTO) return scaleClass.hitboxWidth;
        return tier.hitboxWidth;
    }

    public float hitboxHeight(SizeTier tier) {
        if (tier == SizeTier.AUTO) return scaleClass.hitboxHeight;
        return tier.hitboxHeight;
    }

    public float cameraMult(SizeTier tier) {
        if (tier == SizeTier.AUTO) return scaleClass.cameraMult;
        return tier.cameraMult;
    }

    public double stepAdd(SizeTier tier) {
        if (tier == SizeTier.AUTO) return scaleClass.stepAdd;
        return tier.stepAdd;
    }

    public double reachAdd(SizeTier tier) {
        if (tier == SizeTier.AUTO) return scaleClass.reachAdd;
        return tier.reachAdd;
    }

    public float damageMult(SizeTier tier) {
        if (tier == SizeTier.AUTO) return scaleClass.damageMult;
        return tier.damageMult;
    }

    public float renderScale(SizeTier tier) {
        return visualHeight(tier) / rawHeight;
    }

    public SkillSpec skill(int slot) {
        if (skills == null || skills.length == 0) return null;
        return skills[Math.max(0, Math.min(slot, skills.length - 1))];
    }

    public boolean hasModeSwitch() {
        return skills != null && skills.length > 1 && skills[1].modeCount > 1;
    }

    public boolean isTvScreenMode() {
        return skills != null && skills.length > 1 && skills[1].type == AbilityType.TV_SCREEN && skills[1].modeCount > 1;
    }

    public Component displayName() {
        return Component.translatable("char.gman_morph." + id);
    }

    public Component shortName() {
        return Component.translatable("char.gman_morph." + id);
    }
}
