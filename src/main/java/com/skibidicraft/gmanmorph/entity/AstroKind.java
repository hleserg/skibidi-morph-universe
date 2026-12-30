package com.skibidicraft.gmanmorph.entity;

import com.skibidicraft.gmanmorph.GManMorphMod;
import com.skibidicraft.gmanmorph.morph.Obliterator;
import com.skibidicraft.gmanmorph.morph.OrbType;
import com.skibidicraft.gmanmorph.morph.ScaleClass;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.BossEvent;
import org.jetbrains.annotations.Nullable;

public enum AstroKind {
    BASTION(
            "astro_bastion",
            "geo/astro_bastion.geo.json",
            "textures/entities/astro_bastion.png",
            "textures/entities/astro_bastion_glow.png",
            "animations/astro_bastion.animation.json",
            1.5f, 4.4f, 6.0f, 2.4f,
            920, 28, 32, 0.43, 82, 19, 3.8,
            0xFF721E, OrbType.ORANGE, null,
            1, 1, 82,
            0x192837, 0xFF721E, 200, true
    ),
    INTERCEPTOR(
            "astro_interceptor",
            "geo/astro_interceptor.geo.json",
            "textures/entities/astro_interceptor.png",
            "textures/entities/astro_interceptor_glow.png",
            "animations/astro_interceptor.animation.json",
            1.45f, 2.2f, 1.5f, 1.1f,
            180.0, 12.0, 14.0, 0.56, 72.0, 16.0, 4.5,
            0xFF8822, OrbType.ORANGE, null,
            1, 3, 64,
            0x2A2D38, 0xFF8822, 35, false
    ),
    OBLITERATOR(
            "astro_obliterator",
            "geo/astro_obliterator.geo.json",
            "textures/entities/astro_obliterator.png",
            "textures/entities/astro_obliterator_glow.png",
            "animations/astro_obliterator.animation.json",
            ScaleClass.COLOSSAL.visualHeight / Obliterator.RAW_HEIGHT, 8.0f, 10.5f, 4f,
            340.0, 18.0, 20.0, 0.44, 80.0, 20.0, 6.0,
            0xFF6611, OrbType.ORANGE, null,
            2, 2, 80,
            0x2B2422, 0xFF5511, 65, true
    ),
    DUCHESS(
            "astro_duchess",
            "geo/astro_duchess.geo.json",
            "textures/entities/astro_duchess.png",
            "textures/entities/astro_duchess_glow.png",
            "animations/astro_duchess.animation.json",
            2.15f, 2.4f, 4.4f, 1.5f,
            520.0, 22.0, 24.0, 0.48, 86.0, 15.0, 3.2,
            0xFF2244, OrbType.CRIMSON, null,
            3, 1, 120,
            0x3A1622, 0xFF2244, 110, true
    ),
    CARRIER(
            "astro_carrier",
            "geo/astro_carrier.geo.json",
            "textures/entities/astro_carrier.png",
            "textures/entities/astro_carrier_glow.png",
            "animations/astro_carrier.animation.json",
            2.8f, 5.2f, 3.4f, 2.8f,
            680.0, 24.0, 24.0, 0.34, 96.0, 24.0, 11.0,
            0xFF4411, OrbType.CRIMSON, null,
            4, 1, 140,
            0x222530, 0xFF4411, 140, true
    ),
    TITAN_DUCHESS(
            "titan_astro_duchess",
            "geo/titan_astro_duchess.geo.json",
            "textures/entities/titan_astro_duchess.png",
            "textures/entities/titan_astro_duchess_glow.png",
            "animations/titan_astro_duchess.animation.json",
            2.65f, 4.2f, 10.5f, 2.8f,
            1150.0, 28.0, 34.0, 0.40, 110.0, 19.0, 4.0,
            0xFF1A3C, OrbType.CRIMSON, BossEvent.BossBarColor.RED,
            8, 1, 180,
            0x2B0C18, 0xFFD93D, 320, true
    ),
    MOTHERSHIP(
            "astro_mothership",
            "geo/astro_mothership.geo.json",
            "textures/entities/astro_mothership.png",
            "textures/entities/astro_mothership_glow.png",
            "animations/astro_mothership.animation.json",
            3.6f, 8.5f, 5.2f, 4.2f,
            1650.0, 32.0, 42.0, 0.28, 128.0, 30.0, 17.0,
            0xFFAA22, OrbType.ORANGE, BossEvent.BossBarColor.YELLOW,
            12, 1, 220,
            0x231E18, 0xFFAA22, 500, true
    ),
    WATCHMAN("infected_titan_tv", 2.65f, 4.2f, 10.5f, 2.8f,
            1024, 30, 52, 0.39, 68, 18, 2, 0xFF1622, OrbType.CRIMSON, BossEvent.BossBarColor.RED, 550),
    REAPER("canyon_reaper", 1.65f, 3.8f, 3.9f, 1.8f,
            620, 22, 24, 0.53, 38, 11, 3, 0xFFBA18, OrbType.ORANGE, BossEvent.BossBarColor.YELLOW, 180),
    PRISM("void_prism", 2.3f, 2.8f, 3.2f, 1.5f,
            480, 20, 15, 0.35, 18, 9, 3, 0xCF22FF, OrbType.PURPLE, BossEvent.BossBarColor.PURPLE, 180),
    WALKER("siege_walker", 2.3f, 4.4f, 3.5f, 2.3f,
            370, 18, 18, 0.33, 36, 16, 0.5, 0xFF253B, OrbType.CRIMSON, null, 90),
    SENTRY("sky_sentry", 1.55f, 3.2f, 2.7f, 1.5f,
            520, 20, 21, 0.43, 26, 13, 2, 0x38EEFF, OrbType.BLUE, null, 130);

    // Expedition mobs only appear at their landmark or via an egg.
    AstroKind(String id, float scale, float width, float height, float shadow,
              double health, double armor, double damage, double speed, double range, double distance, double hover,
              int color, OrbType orb, @Nullable BossEvent.BossBarColor bar, int xp) {
        this(id, "geo/" + id + ".geo.json", "textures/entities/expedition.png",
                "textures/entities/expedition_glow.png", "animations/" + id + ".animation.json",
                scale, width, height, shadow, health, armor, damage, speed, range, distance, hover,
                color, orb, bar, 1, 1, range, 0x232331, color, xp, true);
    }

    public final String id;
    public final ResourceLocation geo;
    public final ResourceLocation texture;
    public final ResourceLocation glowTexture;
    public final ResourceLocation animation;
    public final float renderScale;
    public final float hitboxW;
    public final float hitboxH;
    public final float shadowRadius;
    public final double maxHealth;
    public final double armor;
    public final double attackDamage;
    public final double flySpeed;
    public final double followRange;
    public final double preferredDist;
    public final double hoverHeight;
    public final int accentColor;
    public final OrbType primaryOrb;
    @Nullable public final BossEvent.BossBarColor bossBarColor;
    public final int spawnRarityDivisor;
    public final int maxNearby;
    public final double densityRadius;
    public final int eggPrimary;
    public final int eggSecondary;
    public final int xpReward;
    public final boolean fireImmune;

    AstroKind(
            String id, String geoPath, String texPath, String glowPath, String animPath,
            float renderScale, float hitboxW, float hitboxH, float shadowRadius,
            double maxHealth, double armor, double attackDamage, double flySpeed, double followRange,
            double preferredDist, double hoverHeight,
            int accentColor, OrbType primaryOrb, @Nullable BossEvent.BossBarColor bossBarColor,
            int spawnRarityDivisor, int maxNearby, double densityRadius,
            int eggPrimary, int eggSecondary, int xpReward, boolean fireImmune
    ) {
        this.id = id;
        this.geo = new ResourceLocation(GManMorphMod.MOD_ID, geoPath);
        this.texture = new ResourceLocation(GManMorphMod.MOD_ID, texPath);
        this.glowTexture = new ResourceLocation(GManMorphMod.MOD_ID, glowPath);
        this.animation = new ResourceLocation(GManMorphMod.MOD_ID, animPath);
        this.renderScale = renderScale;
        this.hitboxW = hitboxW;
        this.hitboxH = hitboxH;
        this.shadowRadius = shadowRadius;
        this.maxHealth = maxHealth;
        this.armor = armor;
        this.attackDamage = attackDamage;
        this.flySpeed = flySpeed;
        this.followRange = followRange;
        this.preferredDist = preferredDist;
        this.hoverHeight = hoverHeight;
        this.accentColor = accentColor;
        this.primaryOrb = primaryOrb;
        this.bossBarColor = bossBarColor;
        this.spawnRarityDivisor = spawnRarityDivisor;
        this.maxNearby = maxNearby;
        this.densityRadius = densityRadius;
        this.eggPrimary = eggPrimary;
        this.eggSecondary = eggSecondary;
        this.xpReward = xpReward;
        this.fireImmune = fireImmune;
    }
}
