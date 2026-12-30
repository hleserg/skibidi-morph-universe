package com.skibidicraft.gmanmorph.morph;

import java.util.*;

public final class CharacterRegistry {
    private static final float[][] MUZ_EYES = {{-0.07f, 0.68f, 0.28f}, {0.07f, 0.68f, 0.28f}};
    private static final float[][] MUZ_SINGLE = {{0.0f, 0.68f, 0.34f}};
    private static final float[][] MUZ_2_CANNON = {{-0.07f, 0.68f, 0.28f}, {0.07f, 0.68f, 0.28f}, {-0.34f, 0.45f, 0.36f}, {0.34f, 0.45f, 0.36f}};
    private static final float[][] MUZ_4_ASTRO = {{-0.36f, 0.72f, 0.36f}, {0.36f, 0.72f, 0.36f}, {-0.36f, 0.44f, 0.36f}, {0.36f, 0.44f, 0.36f}};
    private static final float[][] MUZ_6_CANNON = {{-0.07f, 0.68f, 0.28f}, {0.07f, 0.68f, 0.28f}, {-0.32f, 0.74f, 0.28f}, {0.32f, 0.74f, 0.28f}, {-0.34f, 0.48f, 0.34f}, {0.34f, 0.48f, 0.34f}, {-0.32f, 0.24f, 0.40f}, {0.32f, 0.24f, 0.40f}};
    private static final float[][] MUZ_TITAN_CORE = {{0.0f, 0.56f, 0.32f}, {-0.22f, 0.76f, 0.28f}, {0.22f, 0.76f, 0.28f}};
    private static final float[][] MUZ_TITAN_ARMS = {{-0.36f, 0.52f, 0.36f}, {0.36f, 0.52f, 0.36f}, {0.0f, 0.56f, 0.30f}};
    private static final float[][] MUZ_MOTHERSHIP = {{0.0f, 0.25f, 0.0f}, {-0.48f, 0.42f, 0.32f}, {0.48f, 0.42f, 0.32f}};

    private static final Map<String, CharacterDef> BY_ID = new LinkedHashMap<>();
    private static final List<CharacterDef> ALL = new ArrayList<>();

    public static final CharacterDef HUMAN = reg(new CharacterDef(
            "human", Faction.HUMAN, Faction.AllianceSide.NEUTRAL, null,
            null, null, null, null,
            null, null, null, null, null,
            1.8f, 0.9f, ScaleClass.AGENT, 20.0, 0.0, 0.0, false, false, false,
            new float[0][0], 0xAAAAAA, 4.0f, 0.0f, new SkillSpec[0]
    ));

    static {
        reg(new CharacterDef("astro_bastion", Faction.ASTRO, Faction.AllianceSide.ASTRO, "gman_morph",
                "geo/astro_bastion.geo.json", "textures/entities/astro_bastion.png", "textures/entities/astro_bastion_glow.png", "animations/astro_bastion.animation.json",
                "idle", "walk", "attack", null, null,
                Bastion.RAW_HEIGHT, 0.83f, ScaleClass.TITAN, 920.0, 28.0, 0.95, true, true, true,
                Bastion.MUZZLES, 0xFF721E, 32f, 0.88f, new SkillSpec[]{
                        new SkillSpec(AbilityType.BAZOOKA_VOLLEY, "skill.gman_morph.astro_bastion.0", 0xFF721E, 1.45f, 18, OrbType.ORANGE, 1),
                        new SkillSpec(AbilityType.BLADE_SLASH, "skill.gman_morph.astro_bastion.1", 0xFF5117, 2.4f, 14, null, 1),
                        new SkillSpec(AbilityType.ASTRO_WARP, "skill.gman_morph.astro_bastion.2", 0x2CDFFF, 1.5f, 65, null, 1),
                        new SkillSpec(AbilityType.ORB_BARRAGE, "skill.gman_morph.astro_bastion.3", 0x36CFFF, 1.95f, 190, OrbType.BLUE, 1)
                }));
        reg(new CharacterDef("astro_duchess", Faction.ASTRO, Faction.AllianceSide.ASTRO, "gman_morph",
                "geo/astro_duchess.geo.json", "textures/entities/astro_duchess.png", "textures/entities/astro_duchess_glow.png", "animations/astro_duchess.animation.json",
                "idle", "walk", "attack", null, null,
                2.62f, 0.74f, ScaleClass.TITAN, 750.0, 24.0, 0.9, true, true, true,
                MUZ_4_ASTRO, 0xFF2244, 24f, 0.9f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.astro_duchess.0", 0xFF2244, 1.45f, 0, null, 1),
                        new SkillSpec(AbilityType.ENERGY_WHIP, "skill.gman_morph.astro_duchess.1", 0xFF3366, 1.5f, 28, null, 1),
                        new SkillSpec(AbilityType.ASTRO_WARP, "skill.gman_morph.astro_duchess.2", 0xFF4455, 1.3f, 65, null, 1),
                        new SkillSpec(AbilityType.DUCHESS_WRATH, "skill.gman_morph.astro_duchess.3", 0xFF1133, 1.7f, 220, null, 1)
                }));
        reg(new CharacterDef("titan_astro_duchess", Faction.ASTRO, Faction.AllianceSide.ASTRO, "gman_morph",
                "geo/titan_astro_duchess.geo.json", "textures/entities/titan_astro_duchess.png", "textures/entities/titan_astro_duchess_glow.png", "animations/titan_astro_duchess.animation.json",
                "idle", "walk", "attack", null, null,
                6.0f, 0.86f, ScaleClass.TITAN, 1200.0, 30.0, 1.0, true, true, true,
                MUZ_4_ASTRO, 0xFF1A3C, 36f, 0.95f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.titan_astro_duchess.0", 0xFF1A3C, 1.75f, 0, null, 1),
                        new SkillSpec(AbilityType.ENERGY_WHIP, "skill.gman_morph.titan_astro_duchess.1", 0xFF2266, 1.85f, 24, null, 1),
                        new SkillSpec(AbilityType.HOLO_SHIELD, "skill.gman_morph.titan_astro_duchess.2", 0xFF3355, 1.5f, 120, null, 1),
                        new SkillSpec(AbilityType.DUCHESS_WRATH, "skill.gman_morph.titan_astro_duchess.3", 0xFF0033, 2.1f, 240, null, 1)
                }));
        reg(new CharacterDef("astro_juggernaut", Faction.ASTRO, Faction.AllianceSide.ASTRO, "skibidi_craft",
                "geo/astrojuggernaut.geo.json", "textures/entities/juggernaut.png", null, "animations/astrojuggernaut.animation.json",
                "idle", "walking", "attack", null, null,
                16.38f, 0.82f, ScaleClass.TITAN, 1300.0, 32.0, 1.0, true, true, true,
                MUZ_TITAN_ARMS, 0xFF3322, 42f, 0.92f, new SkillSpec[]{
                        new SkillSpec(AbilityType.EMP_CANNON, "skill.gman_morph.astro_juggernaut.0", 0xFF2233, 1.9f, 26, OrbType.CRIMSON, 1),
                        new SkillSpec(AbilityType.MELEE_SLAM, "skill.gman_morph.astro_juggernaut.1", 0xFF5522, 1.8f, 35, null, 1),
                        new SkillSpec(AbilityType.ASTRO_WARP, "skill.gman_morph.astro_juggernaut.2", 0xFF3344, 1.5f, 70, null, 1),
                        new SkillSpec(AbilityType.TITAN_SLAM, "skill.gman_morph.astro_juggernaut.3", 0xFF1122, 2.1f, 240, OrbType.CRIMSON, 1)
                }));
        reg(new CharacterDef("astro_detainer", Faction.ASTRO, Faction.AllianceSide.ASTRO, "skibidi_craft",
                "geo/astrodetainer.geo.json", "textures/entities/detainer.png", null, "animations/astrodetainer.animation.json",
                "idle", "walking", "attack", null, null,
                11.3f, 0.72f, ScaleClass.TITAN, 820.0, 24.0, 0.9, true, true, true,
                MUZ_4_ASTRO, 0xFF8822, 26f, 0.88f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.astro_detainer.0", 0xFF8822, 1.4f, 0, null, 1),
                        new SkillSpec(AbilityType.ENERGY_WHIP, "skill.gman_morph.astro_detainer.1", 0xFFAA22, 1.5f, 25, null, 1),
                        new SkillSpec(AbilityType.ASTRO_WARP, "skill.gman_morph.astro_detainer.2", 0xFF9933, 1.6f, 55, null, 1),
                        new SkillSpec(AbilityType.ORB_BARRAGE, "skill.gman_morph.astro_detainer.3", 0xFF7711, 1.7f, 200, OrbType.ORANGE, 1)
                }));
        reg(new CharacterDef("astro_scorpio", Faction.ASTRO, Faction.AllianceSide.ASTRO, "skibidi_toilet_vit",
                "geo/astro_toilet_scorpio.geo.json", "textures/entities/astro_toilet_scorpiotexture.png", "textures/entities/astro_toilet_scorpiotexture2.png", "animations/astro_toilet_scorpio.animation.json",
                "idle", null, "atak", null, null,
                8.93f, 0.68f, ScaleClass.TITAN, 760.0, 22.0, 0.85, true, true, true,
                MUZ_4_ASTRO, 0xFF7722, 24f, 0.85f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.astro_scorpio.0", 0xFF7722, 1.35f, 0, null, 1),
                        new SkillSpec(AbilityType.ENERGY_WHIP, "skill.gman_morph.astro_scorpio.1", 0xFF9922, 1.45f, 25, null, 1),
                        new SkillSpec(AbilityType.ASTRO_WARP, "skill.gman_morph.astro_scorpio.2", 0xFFAA33, 1.5f, 60, null, 1),
                        new SkillSpec(AbilityType.ORB_BARRAGE, "skill.gman_morph.astro_scorpio.3", 0xFF6611, 1.6f, 200, OrbType.ORANGE, 1)
                }));
        reg(new CharacterDef("astro_assailant", Faction.ASTRO, Faction.AllianceSide.ASTRO, "skibidi_craft",
                "geo/assilielentastrotoilet.geo.json", "textures/entities/silent.png", null, "animations/assilielentastrotoilet.animation.json",
                "idle", "walking", "attack", null, null,
                10.31f, 0.72f, ScaleClass.LARGE_UNIT, 450.0, 18.0, 0.7, true, true, true,
                MUZ_SINGLE, 0xFF6611, 16f, 0.8f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.astro_assailant.0", 0xFF6611, 1.25f, 0, null, 1),
                        new SkillSpec(AbilityType.ENERGY_ORB, "skill.gman_morph.astro_assailant.1", 0xFF7711, 1.3f, 18, OrbType.ORANGE, 1),
                        new SkillSpec(AbilityType.ASTRO_WARP, "skill.gman_morph.astro_assailant.2", 0xFF8822, 1.7f, 40, null, 1),
                        new SkillSpec(AbilityType.ORB_BARRAGE, "skill.gman_morph.astro_assailant.3", 0xFF5500, 1.5f, 180, OrbType.ORANGE, 1)
                }));
        reg(new CharacterDef("astro_ufo_vit", Faction.ASTRO, Faction.AllianceSide.ASTRO, "skibidi_toilet_vit",
                "geo/astro-nlo.geo.json", "textures/entities/astro-nlo-toilettexture.png", null, "animations/astro-nlo.animation.json",
                "idle", null, "atak", null, null,
                6.93f, 0.7f, ScaleClass.LARGE_UNIT, 520.0, 20.0, 0.75, true, true, true,
                MUZ_SINGLE, 0xFF5522, 18f, 0.8f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.astro_ufo_vit.0", 0xFF4422, 1.3f, 0, null, 1),
                        new SkillSpec(AbilityType.SUMMON_SQUAD, "skill.gman_morph.astro_ufo_vit.1", 0xFF7722, 1.0f, 160, null, 1),
                        new SkillSpec(AbilityType.ASTRO_WARP, "skill.gman_morph.astro_ufo_vit.2", 0xFF8822, 1.7f, 42, null, 1),
                        new SkillSpec(AbilityType.CORE_GIGA_BEAM, "skill.gman_morph.astro_ufo_vit.3", 0xFF4411, 1.6f, 200, null, 1)
                }));
        reg(new CharacterDef("astro_mothership", Faction.ASTRO, Faction.AllianceSide.ASTRO, "gman_morph",
                "geo/astro_mothership.geo.json", "textures/entities/astro_mothership.png", "textures/entities/astro_mothership_glow.png", "animations/astro_mothership.animation.json",
                "idle", "walk", "attack", null, null,
                3.75f, 0.55f, ScaleClass.COLOSSAL, 2000.0, 36.0, 1.0, true, true, true,
                MUZ_MOTHERSHIP, 0xFF6600, 40f, 0.95f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.astro_mothership.0", 0xFF7711, 1.9f, 0, null, 1),
                        new SkillSpec(AbilityType.TRIPLE_ORB, "skill.gman_morph.astro_mothership.1", 0xFF8811, 1.8f, 25, OrbType.ORANGE, 1),
                        new SkillSpec(AbilityType.HOLO_SHIELD, "skill.gman_morph.astro_mothership.2", 0xFF9922, 1.6f, 120, null, 1),
                        new SkillSpec(AbilityType.ORBITAL_BEAM, "skill.gman_morph.astro_mothership.3", 0xFF4400, 2.4f, 240, null, 1)
                }));
        reg(new CharacterDef("astro_carrier", Faction.ASTRO, Faction.AllianceSide.ASTRO, "gman_morph",
                "geo/astro_carrier.geo.json", "textures/entities/astro_carrier.png", "textures/entities/astro_carrier_glow.png", "animations/astro_carrier.animation.json",
                "idle", "walk", "attack", null, null,
                1.88f, 0.62f, ScaleClass.COLOSSAL, 1400.0, 30.0, 1.0, true, true, true,
                MUZ_4_ASTRO, 0xFF8811, 30f, 0.9f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.astro_carrier.0", 0xFF8811, 1.7f, 0, null, 1),
                        new SkillSpec(AbilityType.TRIPLE_ORB, "skill.gman_morph.astro_carrier.1", 0xFF7711, 1.6f, 26, OrbType.ORANGE, 1),
                        new SkillSpec(AbilityType.ASTRO_WARP, "skill.gman_morph.astro_carrier.2", 0xFFAA22, 1.5f, 70, null, 1),
                        new SkillSpec(AbilityType.SUMMON_SQUAD, "skill.gman_morph.astro_carrier.3", 0xFF6600, 1.5f, 180, null, 1)
                }));
        reg(new CharacterDef("astro_interceptor", Faction.ASTRO, Faction.AllianceSide.ASTRO, "gman_morph",
                "geo/astro_interceptor.geo.json", "textures/entities/astro_interceptor.png", "textures/entities/astro_interceptor_glow.png", "animations/astro_interceptor.animation.json",
                "idle", "walk", "attack", null, null,
                1.31f, 0.68f, ScaleClass.LARGE_UNIT, 380.0, 16.0, 0.6, true, true, true,
                MUZ_2_CANNON, 0xFF9922, 16f, 0.75f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.astro_interceptor.0", 0xFF8822, 1.2f, 0, null, 1),
                        new SkillSpec(AbilityType.ENERGY_ORB, "skill.gman_morph.astro_interceptor.1", 0xFF7711, 1.2f, 14, OrbType.ORANGE, 1),
                        new SkillSpec(AbilityType.ASTRO_WARP, "skill.gman_morph.astro_interceptor.2", 0xFFAA22, 1.8f, 32, null, 1),
                        new SkillSpec(AbilityType.ORB_BARRAGE, "skill.gman_morph.astro_interceptor.3", 0xFF6611, 1.4f, 170, OrbType.ORANGE, 1)
                }));
        reg(new CharacterDef("astro_obliterator", Faction.ASTRO, Faction.AllianceSide.ASTRO, "gman_morph",
                "geo/astro_obliterator.geo.json", "textures/entities/astro_obliterator.png", "textures/entities/astro_obliterator_glow.png", "animations/astro_obliterator.animation.json",
                "idle", "walk", "attack", null, null,
                Obliterator.RAW_HEIGHT, 0.96f, ScaleClass.COLOSSAL, 920.0, 26.0, 0.9, true, true, true,
                Obliterator.MUZZLES, 0xFF6622, 26f, 0.85f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.astro_obliterator.0", 0xFF6622, 1.55f, 0, null, 1),
                        new SkillSpec(AbilityType.TRIPLE_ORB, "skill.gman_morph.astro_obliterator.1", 0xFF7711, 1.5f, 24, OrbType.ORANGE, 1),
                        new SkillSpec(AbilityType.ASTRO_WARP, "skill.gman_morph.astro_obliterator.2", 0xFF8822, 1.4f, 65, null, 1),
                        new SkillSpec(AbilityType.CORE_GIGA_BEAM, "skill.gman_morph.astro_obliterator.3", 0xFF4411, 1.85f, 220, null, 1)
                }));
        reg(new CharacterDef("infected_titan_tv", Faction.ASTRO, Faction.AllianceSide.ASTRO, "gman_morph",
                "geo/infected_titan_tv.geo.json", "textures/entities/expedition.png", "textures/entities/expedition_glow.png", "animations/infected_titan_tv.animation.json",
                "idle", "walk", "attack", null, null,
                4.04f, 0.85f, ScaleClass.COLOSSAL, 1024.0, 30.0, 1.0, true, true, true,
                MUZ_TITAN_CORE, 0xFF1428, 72f, 0.96f, new SkillSpec[]{
                        new SkillSpec(AbilityType.BLADE_SLASH, "skill.gman_morph.infected_titan_tv.0", 0xFF1833, 3.8f, 10, null, 1),
                        new SkillSpec(AbilityType.TV_SCREEN, "skill.gman_morph.infected_titan_tv.1", 0xFF2222, 3.4f, 0, null, 3),
                        new SkillSpec(AbilityType.TELEPORT, "skill.gman_morph.infected_titan_tv.2", 0xFF3022, 2.8f, 28, null, 1),
                        new SkillSpec(AbilityType.CORE_GIGA_BEAM, "skill.gman_morph.infected_titan_tv.3", 0xFF1622, 2.6f, 140, null, 1)
                }));
        reg(new CharacterDef("canyon_reaper", Faction.ASTRO, Faction.AllianceSide.ASTRO, "gman_morph",
                "geo/canyon_reaper.geo.json", "textures/entities/expedition.png", "textures/entities/expedition_glow.png", "animations/canyon_reaper.animation.json",
                "idle", "walk", "attack", null, null,
                2.5f, 0.48f, ScaleClass.LARGE_UNIT, 680.0, 24.0, 0.85, true, true, true,
                MUZ_2_CANNON, 0xFFBC28, 32f, 0.86f, new SkillSpec[]{
                        new SkillSpec(AbilityType.BLADE_SLASH, "skill.gman_morph.canyon_reaper.0", 0xFFBB11, 2.35f, 10, null, 1),
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.canyon_reaper.1", 0x55FF55, 1.7f, 0, null, 1),
                        new SkillSpec(AbilityType.ASTRO_WARP, "skill.gman_morph.canyon_reaper.2", 0xFF2222, 1.8f, 34, null, 1),
                        new SkillSpec(AbilityType.ORB_BARRAGE, "skill.gman_morph.canyon_reaper.3", 0xFFAA22, 2.2f, 135, OrbType.ORANGE, 1)
                }));
        reg(new CharacterDef("gman_1_0", Faction.GMAN, Faction.AllianceSide.SKIBIDI, "skibidi_toilet_vit",
                "geo/geiman.geo.json", "textures/entities/geiman.texture.png", "textures/entities/geiman2.texture.png", "animations/geiman.animation.json",
                "idle", null, "atakc", null, null,
                16.38f, 0.68f, ScaleClass.TITAN, 240.0, 10.0, 0.4, false, false, false,
                MUZ_EYES, 0xFFE24A, 16f, 0.5f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.gman_1_0.0", 0xFFE24A, 0.9f, 0, null, 1),
                        new SkillSpec(AbilityType.SONIC_WAVE, "skill.gman_morph.gman_1_0.1", 0xFFAA22, 1.1f, 40, null, 1),
                        new SkillSpec(AbilityType.RAM_DASH, "skill.gman_morph.gman_1_0.2", 0xFFD93D, 1.1f, 65, null, 1),
                        new SkillSpec(AbilityType.RAGE_BUFF, "skill.gman_morph.gman_1_0.3", 0xFF6622, 1.3f, 180, null, 1)
                }));
        reg(new CharacterDef("gman_1_rage", Faction.GMAN, Faction.AllianceSide.SKIBIDI, "dnz_skibiditoiletmod",
                "geo/g-toilet1.geo.json", "textures/entities/g-toilet_rage_texture.png", null, "animations/g-toilet1.animation.json",
                "g1_idle", null, "g1_eyebeam", null, "g1_rage",
                2.31f, 0.56f, ScaleClass.TITAN, 300.0, 12.0, 0.5, false, false, false,
                MUZ_EYES, 0xFF7722, 20f, 0.55f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.gman_1_rage.0", 0xFF8822, 1.1f, 0, null, 1),
                        new SkillSpec(AbilityType.SONIC_WAVE, "skill.gman_morph.gman_1_rage.1", 0xFF5511, 1.3f, 38, null, 1),
                        new SkillSpec(AbilityType.RAM_DASH, "skill.gman_morph.gman_1_rage.2", 0xFF7722, 1.3f, 60, null, 1),
                        new SkillSpec(AbilityType.RAGE_BUFF, "skill.gman_morph.gman_1_rage.3", 0xFF4411, 1.5f, 180, null, 1)
                }));
        reg(new CharacterDef("gman_2_0", Faction.GMAN, Faction.AllianceSide.SKIBIDI, "skibidi_toilet_vit",
                "geo/gimin2.geo.json", "textures/entities/gimin2.png", "textures/entities/gimin.texture22.png", "animations/gimin2.animation.json",
                "idle", null, "atakc", null, null,
                17.78f, 0.68f, ScaleClass.TITAN, 420.0, 14.0, 0.6, true, false, false,
                MUZ_2_CANNON, 0xFFE63B, 20f, 0.6f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.gman_2_0.0", 0xFFE63B, 1.15f, 0, null, 1),
                        new SkillSpec(AbilityType.ENERGY_ORB, "skill.gman_morph.gman_2_0.1", 0xFFD93D, 1.15f, 20, OrbType.YELLOW, 1),
                        new SkillSpec(AbilityType.RAM_DASH, "skill.gman_morph.gman_2_0.2", 0xFFD93D, 1.25f, 65, null, 1),
                        new SkillSpec(AbilityType.CORE_GIGA_BEAM, "skill.gman_morph.gman_2_0.3", 0xFFE63B, 1.5f, 200, null, 1)
                }));
        reg(new CharacterDef("gman_3_0", Faction.GMAN, Faction.AllianceSide.SKIBIDI, "skibidi_toilet_vit",
                "geo/gimin3.geo.json", "textures/entities/gm3.png", "textures/entities/gimin3.texture22.png", "animations/gimin3.animation.json",
                "idle", null, "atakc", null, null,
                17.78f, 0.68f, ScaleClass.TITAN, 560.0, 18.0, 0.7, true, true, false,
                MUZ_6_CANNON, 0xFFDF2B, 22f, 0.7f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.gman_3_0.0", 0xFFDF2B, 1.3f, 0, null, 1),
                        new SkillSpec(AbilityType.ENERGY_ORB, "skill.gman_morph.gman_3_0.1", 0xFFD93D, 1.25f, 20, null, 2),
                        new SkillSpec(AbilityType.HOLO_SHIELD, "skill.gman_morph.gman_3_0.2", 0xFFD93D, 1.0f, 140, null, 1),
                        new SkillSpec(AbilityType.SUMMON_SQUAD, "skill.gman_morph.gman_3_0.3", 0xFFD93D, 1.2f, 180, null, 1)
                }));
        reg(new CharacterDef("gman_3_5_dnz", Faction.GMAN, Faction.AllianceSide.SKIBIDI, "dnz_skibiditoiletmod",
                "geo/upgraded_g-toilet.geo.json", "textures/entities/g-toiletupgraded_texture.png", "textures/entities/gtoiletupgaded_glow.png", "animations/upgraded_g-toilet.animation.json",
                "g3_idle", "g3_fly", "g3_lazer", null, "g3_fly",
                2.31f, 0.55f, ScaleClass.TITAN, 620.0, 19.0, 0.75, true, true, false,
                MUZ_6_CANNON, 0xFFD020, 24f, 0.75f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.gman_3_5_dnz.0", 0xFFD020, 1.35f, 0, null, 1),
                        new SkillSpec(AbilityType.ENERGY_ORB, "skill.gman_morph.gman_3_5_dnz.1", 0xFFD93D, 1.3f, 20, null, 2),
                        new SkillSpec(AbilityType.HOLO_SHIELD, "skill.gman_morph.gman_3_5_dnz.2", 0xFFD93D, 1.1f, 140, null, 1),
                        new SkillSpec(AbilityType.SUMMON_SQUAD, "skill.gman_morph.gman_3_5_dnz.3", 0xFFD020, 1.3f, 180, null, 1)
                }));
        reg(new CharacterDef("gman_4_0", Faction.GMAN, Faction.AllianceSide.SKIBIDI, "skibidi_toilet_vit",
                "geo/giveman.geo.json", "textures/entities/g-man_4.0.texture.png", "textures/entities/g-man_4.0.texturesvit.png", "animations/giveman.animation.json",
                "idle", null, "atak", "hit", "taran",
                16.2f, 0.68f, ScaleClass.TITAN, 900.0, 24.0, 0.9, true, true, true,
                MUZ_6_CANNON, 0xFFE94D, 28f, 0.85f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.gman_4_0.0", 0xFFE94D, 1.5f, 0, null, 1),
                        new SkillSpec(AbilityType.ENERGY_ORB, "skill.gman_morph.gman_4_0.1", 0xFFD93D, 1.4f, 18, null, 3),
                        new SkillSpec(AbilityType.HOLO_SHIELD, "skill.gman_morph.gman_4_0.2", 0xFFE033, 1.3f, 130, null, 1),
                        new SkillSpec(AbilityType.CORE_GIGA_BEAM, "skill.gman_morph.gman_4_0.3", 0xFFE94D, 1.9f, 210, null, 1)
                }));
        reg(new CharacterDef("gman_4_5", Faction.GMAN, Faction.AllianceSide.SKIBIDI, "skibidi_toilet_vit",
                "geo/gm45.geo.json", "textures/entities/geman4.png", "textures/entities/gimin4.texture3.png", "animations/gm45.animation.json",
                "idle", null, "atak", null, null,
                16.2f, 0.68f, ScaleClass.TITAN, 850.0, 22.0, 0.9, true, true, true,
                MUZ_6_CANNON, 0xFF9922, 30f, 0.8f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.gman_4_5.0", 0xFFAE24, 1.65f, 0, null, 1),
                        new SkillSpec(AbilityType.TRIPLE_ORB, "skill.gman_morph.gman_4_5.1", 0xFF9922, 1.4f, 24, null, 3),
                        new SkillSpec(AbilityType.RAM_DASH, "skill.gman_morph.gman_4_5.2", 0xFF8811, 1.5f, 60, null, 1),
                        new SkillSpec(AbilityType.ORB_BARRAGE, "skill.gman_morph.gman_4_5.3", 0xFF8811, 1.8f, 200, null, 1)
                }));
        reg(new CharacterDef("gman_5_0", Faction.GMAN, Faction.AllianceSide.SKIBIDI, "skibidi_craft",
                "geo/titngman.geo.json", "textures/entities/titan_gman.png", null, "animations/titngman.animation.json",
                "idle", "walking", "attack", null, null,
                11.44f, 0.84f, ScaleClass.TITAN, 1350.0, 30.0, 1.0, true, true, true,
                MUZ_6_CANNON, 0xFFF066, 38f, 0.95f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.gman_5_0.0", 0xFFF066, 1.8f, 0, null, 1),
                        new SkillSpec(AbilityType.TRIPLE_ORB, "skill.gman_morph.gman_5_0.1", 0xFFD93D, 1.55f, 22, null, 3),
                        new SkillSpec(AbilityType.ASTRO_WARP, "skill.gman_morph.gman_5_0.2", 0xFFE94D, 1.6f, 65, null, 1),
                        new SkillSpec(AbilityType.TITAN_SLAM, "skill.gman_morph.gman_5_0.3", 0xFFF066, 2.1f, 220, null, 1)
                }));
        reg(new CharacterDef("titan_cameraman_1", Faction.TITANS, Faction.AllianceSide.ALLIANCE, "skibidi_toilet_vit",
                "geo/titan-cameramanew.geo.json", "textures/entities/titan-cameramanew.texture.png", "textures/entities/14888.png", "animations/titan-cameramanew.animation.json",
                "idle", "walk", "atak", null, null,
                15.25f, 0.86f, ScaleClass.TITAN, 800.0, 24.0, 0.9, true, true, true,
                MUZ_TITAN_CORE, 0x22BBFF, 30f, 0.82f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.titan_cameraman_1.0", 0x22BBFF, 1.35f, 0, null, 1),
                        new SkillSpec(AbilityType.MELEE_SLAM, "skill.gman_morph.titan_cameraman_1.1", 0x33CCFF, 1.5f, 32, null, 1),
                        new SkillSpec(AbilityType.HOLO_SHIELD, "skill.gman_morph.titan_cameraman_1.2", 0x22AAFF, 1.2f, 130, null, 1),
                        new SkillSpec(AbilityType.CORE_GIGA_BEAM, "skill.gman_morph.titan_cameraman_1.3", 0x00CCFF, 1.8f, 210, null, 1)
                }));
        reg(new CharacterDef("titan_cameraman_2", Faction.TITANS, Faction.AllianceSide.ALLIANCE, "skibidi_toilet_vit",
                "geo/titan-cameramanew2.0.geo.json", "textures/entities/titan-cameramanew2.0.texture.png", "textures/entities/titan-cameramanewswit_2.0.png", "animations/titan-cameramanew2.0.animation.json",
                "idle", "walk", "atak", "hit", null,
                15.25f, 0.86f, ScaleClass.TITAN, 1150.0, 28.0, 1.0, true, true, true,
                MUZ_TITAN_ARMS, 0x11CCFF, 38f, 0.9f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.titan_cameraman_2.0", 0x11CCFF, 1.65f, 0, null, 1),
                        new SkillSpec(AbilityType.MELEE_SLAM, "skill.gman_morph.titan_cameraman_2.1", 0x44DDFF, 1.9f, 28, null, 1),
                        new SkillSpec(AbilityType.HOLO_SHIELD, "skill.gman_morph.titan_cameraman_2.2", 0x22BBFF, 1.4f, 125, null, 1),
                        new SkillSpec(AbilityType.CORE_GIGA_BEAM, "skill.gman_morph.titan_cameraman_2.3", 0x00DDFF, 2.0f, 220, null, 1)
                }));
        reg(new CharacterDef("titan_cameraman_astro", Faction.TITANS, Faction.AllianceSide.ALLIANCE, "skibidi_craft",
                "geo/titancameramanastrohand.geo.json", "textures/entities/astrocamera.png", null, "animations/titancameramanastrohand.animation.json",
                "idle", "Walking", "Attack", null, null,
                16.31f, 0.86f, ScaleClass.TITAN, 1200.0, 28.0, 1.0, true, true, true,
                MUZ_TITAN_ARMS, 0x33DDFF, 38f, 0.92f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.titan_cameraman_astro.0", 0x33CCFF, 1.7f, 0, null, 1),
                        new SkillSpec(AbilityType.ENERGY_WHIP, "skill.gman_morph.titan_cameraman_astro.1", 0xFF9922, 1.75f, 24, null, 1),
                        new SkillSpec(AbilityType.ASTRO_WARP, "skill.gman_morph.titan_cameraman_astro.2", 0x22BBFF, 1.5f, 65, null, 1),
                        new SkillSpec(AbilityType.TITAN_SLAM, "skill.gman_morph.titan_cameraman_astro.3", 0x22CCFF, 2.0f, 220, OrbType.BLUE, 1)
                }));
        reg(new CharacterDef("titan_cameraman_dnz", Faction.TITANS, Faction.AllianceSide.ALLIANCE, "dnz_skibiditoiletmod",
                "geo/upgraded_titan_cameraman.geo.json", "textures/entities/upgadedtitancameramantexture.png", "textures/entities/upgadedtitancameramantexture_glow.png", "animations/upgraded_titan_cameraman.animation.json",
                "titan_cameraman2_idle", "titan_cameraman2_walk", "titan_cameraman2_attack", null, null,
                2.92f, 0.85f, ScaleClass.TITAN, 1050.0, 26.0, 0.95, true, true, true,
                MUZ_TITAN_ARMS, 0x22BBFF, 34f, 0.88f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.titan_cameraman_dnz.0", 0x22BBFF, 1.55f, 0, null, 1),
                        new SkillSpec(AbilityType.MELEE_SLAM, "skill.gman_morph.titan_cameraman_dnz.1", 0x44CCFF, 1.75f, 30, null, 1),
                        new SkillSpec(AbilityType.HOLO_SHIELD, "skill.gman_morph.titan_cameraman_dnz.2", 0x22BBFF, 1.3f, 130, null, 1),
                        new SkillSpec(AbilityType.CORE_GIGA_BEAM, "skill.gman_morph.titan_cameraman_dnz.3", 0x11CCFF, 1.9f, 210, null, 1)
                }));
        reg(new CharacterDef("titan_speakerman_1", Faction.TITANS, Faction.AllianceSide.ALLIANCE, "skibidi_toilet_vit",
                "geo/titan-spikermanew.geo.json", "textures/entities/titan-spikermanew.texture.png", "textures/entities/titan-spikermanewsvit.texture.png", "animations/titan-spikermanew.animation.json",
                "idle", "walk", "atak", null, null,
                12.2f, 0.85f, ScaleClass.TITAN, 760.0, 22.0, 0.85, true, true, false,
                MUZ_TITAN_ARMS, 0xFF3333, 26f, 0.75f, new SkillSpec[]{
                        new SkillSpec(AbilityType.ENERGY_ORB, "skill.gman_morph.titan_speakerman_1.0", 0xFF3333, 1.35f, 16, OrbType.CRIMSON, 1),
                        new SkillSpec(AbilityType.SONIC_WAVE, "skill.gman_morph.titan_speakerman_1.1", 0xFF4444, 1.5f, 35, null, 1),
                        new SkillSpec(AbilityType.RAM_DASH, "skill.gman_morph.titan_speakerman_1.2", 0xFF3333, 1.5f, 55, null, 1),
                        new SkillSpec(AbilityType.ORB_BARRAGE, "skill.gman_morph.titan_speakerman_1.3", 0xFF2222, 1.7f, 190, OrbType.CRIMSON, 1)
                }));
        reg(new CharacterDef("titan_speakerman_2", Faction.TITANS, Faction.AllianceSide.ALLIANCE, "skibidi_toilet_vit",
                "geo/titan-spikermanew2.0.geo.json", "textures/entities/titan-spikermanew2.0tex.png", "textures/entities/titan-spikermanew2.0texturesvit.png", "animations/titan-spikermanew2.0.animation.json",
                "idle", "walk", "atakclasir", null, null,
                11.12f, 0.85f, ScaleClass.TITAN, 1050.0, 26.0, 0.95, true, true, true,
                MUZ_TITAN_ARMS, 0xFF2233, 32f, 0.82f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.titan_speakerman_2.0", 0xFF2233, 1.55f, 0, null, 1),
                        new SkillSpec(AbilityType.TRIPLE_ORB, "skill.gman_morph.titan_speakerman_2.1", 0xFF2244, 1.5f, 22, OrbType.CRIMSON, 1),
                        new SkillSpec(AbilityType.SONIC_WAVE, "skill.gman_morph.titan_speakerman_2.2", 0xFF4444, 1.7f, 38, null, 1),
                        new SkillSpec(AbilityType.CORE_GIGA_BEAM, "skill.gman_morph.titan_speakerman_2.3", 0xFF1122, 1.95f, 210, null, 1)
                }));
        reg(new CharacterDef("titan_speakerman_craft", Faction.TITANS, Faction.AllianceSide.ALLIANCE, "skibidi_craft",
                "geo/titanspeakerman.geo.json", "textures/entities/titanspeakermant.png", null, "animations/titanspeakerman.animation.json",
                "idle", "walking", "attack", null, null,
                18.12f, 0.85f, ScaleClass.TITAN, 1050.0, 26.0, 0.95, true, true, true,
                MUZ_TITAN_ARMS, 0xFF2233, 32f, 0.82f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.titan_speakerman_craft.0", 0xFF2233, 1.55f, 0, null, 1),
                        new SkillSpec(AbilityType.TRIPLE_ORB, "skill.gman_morph.titan_speakerman_craft.1", 0xFF2244, 1.45f, 22, OrbType.CRIMSON, 1),
                        new SkillSpec(AbilityType.SONIC_WAVE, "skill.gman_morph.titan_speakerman_craft.2", 0xFF4444, 1.65f, 38, null, 1),
                        new SkillSpec(AbilityType.ORB_BARRAGE, "skill.gman_morph.titan_speakerman_craft.3", 0xFF1122, 1.85f, 200, OrbType.CRIMSON, 1)
                }));
        reg(new CharacterDef("titan_tvman_1", Faction.TITANS, Faction.AllianceSide.ALLIANCE, "skibidi_toilet_vit",
                "geo/titan-tvmanew.geo.json", "textures/entities/titan-tvmanew.text.png", "textures/entities/333.png", "animations/titan-tvmanew.animation.json",
                "idle", "walk", "red", null, null,
                18.41f, 0.86f, ScaleClass.TITAN, 950.0, 26.0, 0.95, true, true, true,
                MUZ_TITAN_CORE, 0xBB44FF, 34f, 0.82f, new SkillSpec[]{
                        new SkillSpec(AbilityType.BLADE_SLASH, "skill.gman_morph.titan_tvman_1.0", 0xCC55FF, 1.6f, 18, null, 1),
                        new SkillSpec(AbilityType.TV_SCREEN, "skill.gman_morph.titan_tvman_1.1", 0xFF2233, 1.5f, 0, null, 1),
                        new SkillSpec(AbilityType.TELEPORT, "skill.gman_morph.titan_tvman_1.2", 0xAA33FF, 1.3f, 45, null, 1),
                        new SkillSpec(AbilityType.SONIC_WAVE, "skill.gman_morph.titan_tvman_1.3", 0xFF2244, 1.9f, 190, null, 1)
                }));
        reg(new CharacterDef("titan_tvman_2", Faction.TITANS, Faction.AllianceSide.ALLIANCE, "skibidi_toilet_vit",
                "geo/titan-tvmanew2.0.geo.json", "textures/entities/titan-tvmanew2.0tex.png", "textures/entities/titan-tvmanew2.0svit.texture.png", "animations/titan-tvmanew2.0.animation.json",
                "idle", "walk", "red", null, null,
                18.41f, 0.86f, ScaleClass.TITAN, 1200.0, 28.0, 1.0, true, true, true,
                MUZ_TITAN_CORE, 0xBB44FF, 40f, 0.88f, new SkillSpec[]{
                        new SkillSpec(AbilityType.BLADE_SLASH, "skill.gman_morph.titan_tvman_2.0", 0xCC44FF, 1.85f, 16, null, 1),
                        new SkillSpec(AbilityType.TV_SCREEN, "skill.gman_morph.titan_tvman_2.1", 0xFF2244, 1.65f, 0, null, 3),
                        new SkillSpec(AbilityType.TELEPORT, "skill.gman_morph.titan_tvman_2.2", 0x9933FF, 1.4f, 42, null, 1),
                        new SkillSpec(AbilityType.CORE_GIGA_BEAM, "skill.gman_morph.titan_tvman_2.3", 0xBB33FF, 2.05f, 220, null, 1)
                }));
        reg(new CharacterDef("titan_tvman_3", Faction.TITANS, Faction.AllianceSide.ALLIANCE, "skibidi_toilet_vit",
                "geo/titan-tvmanew3.0.geo.json", "textures/entities/titan-nvmanew.texture.png", "textures/entities/228999.png", "animations/titan-tvmanew3.0.animation.json",
                "idle", "walk", "red", null, null,
                15.91f, 0.86f, ScaleClass.TITAN, 1350.0, 30.0, 1.0, true, true, true,
                MUZ_TITAN_CORE, 0xCC55FF, 44f, 0.92f, new SkillSpec[]{
                        new SkillSpec(AbilityType.BLADE_SLASH, "skill.gman_morph.titan_tvman_3.0", 0xCC55FF, 2.0f, 15, null, 1),
                        new SkillSpec(AbilityType.TV_SCREEN, "skill.gman_morph.titan_tvman_3.1", 0xFF2233, 1.8f, 0, null, 3),
                        new SkillSpec(AbilityType.TELEPORT, "skill.gman_morph.titan_tvman_3.2", 0xAA44FF, 1.5f, 40, null, 1),
                        new SkillSpec(AbilityType.CORE_GIGA_BEAM, "skill.gman_morph.titan_tvman_3.3", 0xCC33FF, 2.2f, 220, null, 1)
                }));
        reg(new CharacterDef("titan_tvman_craft", Faction.TITANS, Faction.AllianceSide.ALLIANCE, "skibidi_craft",
                "geo/titantvman.geo.json", "textures/entities/tvmantitan.png", null, "animations/titantvman.animation.json",
                "idle", "walking", "attack", null, null,
                16.69f, 0.86f, ScaleClass.TITAN, 1250.0, 28.0, 1.0, true, true, true,
                MUZ_TITAN_CORE, 0xBB44FF, 40f, 0.9f, new SkillSpec[]{
                        new SkillSpec(AbilityType.BLADE_SLASH, "skill.gman_morph.titan_tvman_craft.0", 0xCC44FF, 1.9f, 16, null, 1),
                        new SkillSpec(AbilityType.TV_SCREEN, "skill.gman_morph.titan_tvman_craft.1", 0xFF2233, 1.7f, 0, null, 3),
                        new SkillSpec(AbilityType.TELEPORT, "skill.gman_morph.titan_tvman_craft.2", 0x9933FF, 1.4f, 42, null, 1),
                        new SkillSpec(AbilityType.CORE_GIGA_BEAM, "skill.gman_morph.titan_tvman_craft.3", 0xBB33FF, 2.1f, 220, null, 1)
                }));
        reg(new CharacterDef("scientist_toilet_1", Faction.SCIENTISTS, Faction.AllianceSide.SKIBIDI, "skibidi_toilet_vit",
                "geo/scientist_toilet.geo.json", "textures/entities/scientist_toilet_texture.png", null, "animations/scientist_toilet.animation.json",
                "idle", null, "atak", null, null,
                4.5f, 0.68f, ScaleClass.LARGE_UNIT, 280.0, 12.0, 0.5, false, true, false,
                MUZ_SINGLE, 0x66FF44, 16f, 0.65f, new SkillSpec[]{
                        new SkillSpec(AbilityType.ACID_STREAM, "skill.gman_morph.scientist_toilet_1.0", 0x66FF44, 1.1f, 0, null, 1),
                        new SkillSpec(AbilityType.ENERGY_ORB, "skill.gman_morph.scientist_toilet_1.1", 0x66FF22, 1.2f, 20, OrbType.ACID, 1),
                        new SkillSpec(AbilityType.TELEPORT, "skill.gman_morph.scientist_toilet_1.2", 0xAA66FF, 1.2f, 55, null, 1),
                        new SkillSpec(AbilityType.SUMMON_SQUAD, "skill.gman_morph.scientist_toilet_1.3", 0x66FF44, 1.2f, 170, null, 1)
                }));
        reg(new CharacterDef("scientist_mech_2", Faction.SCIENTISTS, Faction.AllianceSide.SKIBIDI, "skibidi_toilet_vit",
                "geo/chinistew.geo.json", "textures/entities/chinistew.tex.png", "textures/entities/chinistew.texsvit.png", "animations/chinistew.animation.json",
                "idle", "walk", "atak", null, null,
                14.58f, 0.78f, ScaleClass.TITAN, 1100.0, 28.0, 1.0, true, true, true,
                MUZ_4_ASTRO, 0x77FF33, 34f, 0.88f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.scientist_mech_2.0", 0xFF4433, 1.65f, 0, null, 1),
                        new SkillSpec(AbilityType.TRIPLE_ORB, "skill.gman_morph.scientist_mech_2.1", 0x66FF22, 1.5f, 22, OrbType.ACID, 1),
                        new SkillSpec(AbilityType.SONIC_WAVE, "skill.gman_morph.scientist_mech_2.2", 0xFF3344, 1.75f, 42, null, 1),
                        new SkillSpec(AbilityType.TV_SCREEN, "skill.gman_morph.scientist_mech_2.3", 0xFF2222, 1.9f, 0, null, 1)
                }));
        reg(new CharacterDef("scientist_toilet_3", Faction.SCIENTISTS, Faction.AllianceSide.SKIBIDI, "skibidi_toilet_vit",
                "geo/scientist_toilet_2.0.geo.json", "textures/entities/scientist_toilet_2.0tex.png", null, "animations/scientist_toilet_2.0.animation.json",
                "idle", "walk", "atak", null, null,
                4.63f, 0.68f, ScaleClass.LARGE_UNIT, 460.0, 16.0, 0.7, true, true, false,
                MUZ_2_CANNON, 0x88FF44, 20f, 0.75f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.scientist_toilet_3.0", 0xFFCC33, 1.3f, 0, null, 1),
                        new SkillSpec(AbilityType.ENERGY_ORB, "skill.gman_morph.scientist_toilet_3.1", 0x66FF22, 1.35f, 20, OrbType.ACID, 1),
                        new SkillSpec(AbilityType.TELEPORT, "skill.gman_morph.scientist_toilet_3.2", 0xAA55FF, 1.3f, 48, null, 1),
                        new SkillSpec(AbilityType.SUMMON_SQUAD, "skill.gman_morph.scientist_toilet_3.3", 0x88FF44, 1.3f, 175, null, 1)
                }));
        reg(new CharacterDef("scientist_toilet_4", Faction.SCIENTISTS, Faction.AllianceSide.SKIBIDI, "skibidi_toilet_vit",
                "geo/scientist_toilet_4.0.geo.json", "textures/entities/scientist_toilet_4.0.png", "textures/entities/scientist_toilet_4.0_svit_texture.png", "animations/scientist_toilet_4.0.animation.json",
                "idle", null, "atak", null, null,
                3.44f, 0.66f, ScaleClass.TITAN, 780.0, 22.0, 0.85, true, true, true,
                MUZ_4_ASTRO, 0xAAFF33, 24f, 0.82f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.scientist_toilet_4.0", 0xFFDD33, 1.5f, 0, null, 1),
                        new SkillSpec(AbilityType.ROCKET_VOLLEY, "skill.gman_morph.scientist_toilet_4.1", 0x66FF22, 1.5f, 24, OrbType.ACID, 1),
                        new SkillSpec(AbilityType.HOLO_SHIELD, "skill.gman_morph.scientist_toilet_4.2", 0x88FF44, 1.2f, 130, null, 1),
                        new SkillSpec(AbilityType.ORB_BARRAGE, "skill.gman_morph.scientist_toilet_4.3", 0x66FF22, 1.8f, 200, OrbType.ACID, 1)
                }));
        reg(new CharacterDef("scientist_dnz", Faction.SCIENTISTS, Faction.AllianceSide.SKIBIDI, "dnz_skibiditoiletmod",
                "geo/scientist_toilet2.geo.json", "textures/entities/scientist_toilet2.png", null, "animations/scientist_toilet2.animation.json",
                "idle", "walk", "attack", null, null,
                1.75f, 0.65f, ScaleClass.LARGE_UNIT, 420.0, 16.0, 0.65, true, true, false,
                MUZ_2_CANNON, 0x66EE44, 18f, 0.72f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.scientist_dnz.0", 0xFFCC33, 1.25f, 0, null, 1),
                        new SkillSpec(AbilityType.ENERGY_ORB, "skill.gman_morph.scientist_dnz.1", 0x66FF22, 1.25f, 20, OrbType.ACID, 1),
                        new SkillSpec(AbilityType.TELEPORT, "skill.gman_morph.scientist_dnz.2", 0xAA55FF, 1.2f, 50, null, 1),
                        new SkillSpec(AbilityType.SUMMON_SQUAD, "skill.gman_morph.scientist_dnz.3", 0x66EE44, 1.2f, 175, null, 1)
                }));
        reg(new CharacterDef("scientist_cameraman", Faction.SCIENTISTS, Faction.AllianceSide.ALLIANCE, "skibidi_toilet_vit",
                "geo/scientist_cameraman1.geo.json", "textures/entities/scientist_cameraman1.texture.png", "textures/entities/scientist_cameramansvet1.texture.png", "animations/scientist_cameraman1.animation.json",
                "Skibiditoilet_idle", "Skibiditoilet_walk", null, null, null,
                1.89f, 0.86f, ScaleClass.AGENT, 160.0, 10.0, 0.3, false, true, false,
                MUZ_SINGLE, 0x33CCFF, 12f, 0.75f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.scientist_cameraman.0", 0x33DDFF, 1.0f, 0, null, 1),
                        new SkillSpec(AbilityType.ENERGY_ORB, "skill.gman_morph.scientist_cameraman.1", 0x22CCFF, 1.1f, 20, OrbType.BLUE, 1),
                        new SkillSpec(AbilityType.HEAL_PULSE, "skill.gman_morph.scientist_cameraman.2", 0x44FF88, 1.2f, 80, null, 1),
                        new SkillSpec(AbilityType.SUMMON_SQUAD, "skill.gman_morph.scientist_cameraman.3", 0x33CCFF, 1.1f, 170, null, 1)
                }));
        reg(new CharacterDef("scientist_large_cameraman", Faction.SCIENTISTS, Faction.AllianceSide.ALLIANCE, "skibidi_toilet_vit",
                "geo/scientist_large_cameraman.geo.json", "textures/entities/scientist_large_cameraman.texture.png", "textures/entities/scientist_large_cameramansvet.texture.png", "animations/scientist_large_cameraman.animation.json",
                "Skibiditoilet_idle", "Skibiditoilet_walk", null, null, null,
                2.85f, 0.86f, ScaleClass.LARGE_UNIT, 320.0, 16.0, 0.6, false, true, false,
                MUZ_SINGLE, 0x22BBFF, 18f, 0.8f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.scientist_large_cameraman.0", 0x22CCFF, 1.25f, 0, null, 1),
                        new SkillSpec(AbilityType.TRIPLE_ORB, "skill.gman_morph.scientist_large_cameraman.1", 0x22CCFF, 1.25f, 24, OrbType.BLUE, 1),
                        new SkillSpec(AbilityType.HOLO_SHIELD, "skill.gman_morph.scientist_large_cameraman.2", 0x33CCFF, 1.1f, 130, null, 1),
                        new SkillSpec(AbilityType.SUMMON_SQUAD, "skill.gman_morph.scientist_large_cameraman.3", 0x22BBFF, 1.25f, 175, null, 1)
                }));
        reg(new CharacterDef("plungerman", Faction.AGENTS, Faction.AllianceSide.ALLIANCE, "skibidi_toilet_vit",
                "geo/vantyz_man.geo.json", "textures/entities/vantyzmen-texture.png", "textures/entities/vantyzmen-texture2.png", "animations/vantyz_man.animation.json",
                "idle", "walk", "atakc", null, null,
                1.92f, 0.86f, ScaleClass.AGENT, 260.0, 14.0, 0.5, true, true, false,
                MUZ_SINGLE, 0x33AAFF, 22f, 0.7f, new SkillSpec[]{
                        new SkillSpec(AbilityType.BLADE_SLASH, "skill.gman_morph.plungerman.0", 0x33BBFF, 1.4f, 12, null, 1),
                        new SkillSpec(AbilityType.RAM_DASH, "skill.gman_morph.plungerman.1", 0x22DDFF, 1.6f, 38, null, 1),
                        new SkillSpec(AbilityType.HEAL_PULSE, "skill.gman_morph.plungerman.2", 0x44FF99, 1.1f, 90, null, 1),
                        new SkillSpec(AbilityType.RAGE_BUFF, "skill.gman_morph.plungerman.3", 0x22AAFF, 1.6f, 170, null, 1)
                }));
        reg(new CharacterDef("dark_speakerman", Faction.AGENTS, Faction.AllianceSide.ALLIANCE, "skibidi_toilet_vit",
                "geo/dark-spiker.geo.json", "textures/entities/dark-spiker-texture2.png", null, "animations/dark-spiker.animation.json",
                "idle", "walk", "atak", null, null,
                2.28f, 0.86f, ScaleClass.AGENT, 260.0, 14.0, 0.5, true, true, false,
                MUZ_SINGLE, 0xFF3344, 22f, 0.7f, new SkillSpec[]{
                        new SkillSpec(AbilityType.BLADE_SLASH, "skill.gman_morph.dark_speakerman.0", 0xFF3344, 1.45f, 12, null, 1),
                        new SkillSpec(AbilityType.SONIC_WAVE, "skill.gman_morph.dark_speakerman.1", 0xFF4455, 1.35f, 32, null, 1),
                        new SkillSpec(AbilityType.RAM_DASH, "skill.gman_morph.dark_speakerman.2", 0xFF2233, 1.5f, 42, null, 1),
                        new SkillSpec(AbilityType.RAGE_BUFF, "skill.gman_morph.dark_speakerman.3", 0xFF2244, 1.6f, 170, null, 1)
                }));
        reg(new CharacterDef("tv_woman", Faction.AGENTS, Faction.AllianceSide.ALLIANCE, "skibidi_toilet_vit",
                "geo/tvwoman.geo.json", "textures/entities/tvwomantexture.png", "textures/entities/2tvwomantexture.png", "animations/tvwoman.animation.json",
                "speakerman_idle", "speakerman_walk", "speakerman_attack ", null, null,
                2.1f, 0.86f, ScaleClass.AGENT, 260.0, 14.0, 0.4, true, true, true,
                MUZ_SINGLE, 0xFF7722, 18f, 0.75f, new SkillSpec[]{
                        new SkillSpec(AbilityType.TV_SCREEN, "skill.gman_morph.tv_woman.0", 0xFF7722, 1.35f, 0, null, 3),
                        new SkillSpec(AbilityType.ENERGY_ORB, "skill.gman_morph.tv_woman.1", 0xBB44FF, 1.25f, 20, OrbType.PURPLE, 1),
                        new SkillSpec(AbilityType.TELEPORT, "skill.gman_morph.tv_woman.2", 0xAA44FF, 1.3f, 35, null, 1),
                        new SkillSpec(AbilityType.ORB_BARRAGE, "skill.gman_morph.tv_woman.3", 0xFF6611, 1.6f, 175, OrbType.ORANGE, 1)
                }));
        reg(new CharacterDef("camera_woman", Faction.AGENTS, Faction.AllianceSide.ALLIANCE, "skibidi_toilet_vit",
                "geo/camerawoman.geo.json", "textures/entities/camerawomantexture.png", null, "animations/camerawoman.animation.json",
                "idle", "walk", "atakc", null, null,
                1.7f, 0.86f, ScaleClass.AGENT, 240.0, 14.0, 0.4, true, true, false,
                MUZ_SINGLE, 0x44CCFF, 16f, 0.72f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.camera_woman.0", 0x44CCFF, 1.3f, 0, null, 1),
                        new SkillSpec(AbilityType.TRIPLE_ORB, "skill.gman_morph.camera_woman.1", 0x22CCFF, 1.2f, 20, OrbType.BLUE, 1),
                        new SkillSpec(AbilityType.RAM_DASH, "skill.gman_morph.camera_woman.2", 0x33BBFF, 1.4f, 45, null, 1),
                        new SkillSpec(AbilityType.CORE_GIGA_BEAM, "skill.gman_morph.camera_woman.3", 0x22DDFF, 1.6f, 180, null, 1)
                }));
        reg(new CharacterDef("speaker_woman", Faction.AGENTS, Faction.AllianceSide.ALLIANCE, "skibidi_toilet_vit",
                "geo/spirerwoman.geo.json", "textures/entities/spikwoman-texture.png", null, "animations/spirerwoman.animation.json",
                "idle", "walk", "atak", null, null,
                2.03f, 0.86f, ScaleClass.AGENT, 240.0, 14.0, 0.4, true, true, false,
                MUZ_SINGLE, 0xFF4466, 20f, 0.72f, new SkillSpec[]{
                        new SkillSpec(AbilityType.BLADE_SLASH, "skill.gman_morph.speaker_woman.0", 0xFF4466, 1.35f, 12, null, 1),
                        new SkillSpec(AbilityType.SONIC_WAVE, "skill.gman_morph.speaker_woman.1", 0xFF5577, 1.4f, 30, null, 1),
                        new SkillSpec(AbilityType.RAM_DASH, "skill.gman_morph.speaker_woman.2", 0xFF4466, 1.5f, 40, null, 1),
                        new SkillSpec(AbilityType.RAGE_BUFF, "skill.gman_morph.speaker_woman.3", 0xFF3355, 1.5f, 170, null, 1)
                }));
        reg(new CharacterDef("polycephaly_3", Faction.AGENTS, Faction.AllianceSide.ALLIANCE, "skibidi_toilet_vit",
                "geo/bigteletnvmana30.geo.json", "textures/entities/titan-nvmanew.texture.png", "textures/entities/228999.png", "animations/bigteletnvmana30.animation.json",
                "idle", null, "atak", null, null,
                3.97f, 0.84f, ScaleClass.LARGE_UNIT, 520.0, 18.0, 0.75, true, true, true,
                MUZ_TITAN_CORE, 0xCC66FF, 24f, 0.8f, new SkillSpec[]{
                        new SkillSpec(AbilityType.TV_SCREEN, "skill.gman_morph.polycephaly_3.0", 0xFFFFFF, 1.45f, 0, null, 3),
                        new SkillSpec(AbilityType.BLADE_SLASH, "skill.gman_morph.polycephaly_3.1", 0xBB44FF, 1.5f, 18, null, 1),
                        new SkillSpec(AbilityType.TELEPORT, "skill.gman_morph.polycephaly_3.2", 0xAA44FF, 1.3f, 40, null, 1),
                        new SkillSpec(AbilityType.CORE_GIGA_BEAM, "skill.gman_morph.polycephaly_3.3", 0xCC55FF, 1.7f, 190, null, 1)
                }));
        reg(new CharacterDef("large_tvman", Faction.AGENTS, Faction.AllianceSide.ALLIANCE, "skibidi_toilet_vit",
                "geo/big-tvman.geo.json", "textures/entities/big-tvman-texture.png", "textures/entities/big-tvman2-texture.png", "animations/big-tvman.animation.json",
                "animation.big-idle", "animation.big-walk", "animation.big-atak", null, null,
                9.19f, 0.85f, ScaleClass.LARGE_UNIT, 400.0, 16.0, 0.65, false, true, false,
                MUZ_SINGLE, 0xAA44FF, 20f, 0.75f, new SkillSpec[]{
                        new SkillSpec(AbilityType.TV_SCREEN, "skill.gman_morph.large_tvman.0", 0xEEEEFF, 1.35f, 0, null, 3),
                        new SkillSpec(AbilityType.MELEE_SLAM, "skill.gman_morph.large_tvman.1", 0xAA44FF, 1.4f, 24, null, 1),
                        new SkillSpec(AbilityType.TELEPORT, "skill.gman_morph.large_tvman.2", 0x9933FF, 1.2f, 42, null, 1),
                        new SkillSpec(AbilityType.SONIC_WAVE, "skill.gman_morph.large_tvman.3", 0xCC66FF, 1.5f, 170, null, 1)
                }));
        reg(new CharacterDef("tvman", Faction.AGENTS, Faction.AllianceSide.ALLIANCE, "skibidi_toilet_vit",
                "geo/tv-man1.geo.json", "textures/entities/tv-man-texture.png", "textures/entities/2tv-man-texture.png", "animations/tv-man1.animation.json",
                "speakerman_idle", "speakerman_walk", "speakerman_attack ", null, null,
                2.03f, 0.86f, ScaleClass.AGENT, 180.0, 10.0, 0.3, false, true, false,
                MUZ_SINGLE, 0xAA44FF, 14f, 0.65f, new SkillSpec[]{
                        new SkillSpec(AbilityType.TV_SCREEN, "skill.gman_morph.tvman.0", 0xAA44FF, 1.1f, 0, null, 1),
                        new SkillSpec(AbilityType.ENERGY_ORB, "skill.gman_morph.tvman.1", 0xB84DFF, 1.1f, 20, OrbType.PURPLE, 1),
                        new SkillSpec(AbilityType.TELEPORT, "skill.gman_morph.tvman.2", 0x9933FF, 1.2f, 38, null, 1),
                        new SkillSpec(AbilityType.RAGE_BUFF, "skill.gman_morph.tvman.3", 0xBB44FF, 1.4f, 160, null, 1)
                }));
        reg(new CharacterDef("large_cameraman", Faction.AGENTS, Faction.AllianceSide.ALLIANCE, "skibidi_toilet_vit",
                "geo/large_cameraman.geo.json", "textures/entities/large_cameraman.texture.png", null, "animations/large_cameraman.animation.json",
                "Skibiditoilet_idle", "Skibiditoilet_walk", null, null, null,
                2.66f, 0.86f, ScaleClass.LARGE_UNIT, 340.0, 16.0, 0.6, false, false, false,
                MUZ_SINGLE, 0x33AAFF, 20f, 0.7f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.large_cameraman.0", 0x33BBFF, 1.2f, 0, null, 1),
                        new SkillSpec(AbilityType.MELEE_SLAM, "skill.gman_morph.large_cameraman.1", 0x33AAFF, 1.4f, 24, null, 1),
                        new SkillSpec(AbilityType.RAM_DASH, "skill.gman_morph.large_cameraman.2", 0x33BBFF, 1.3f, 50, null, 1),
                        new SkillSpec(AbilityType.ORB_BARRAGE, "skill.gman_morph.large_cameraman.3", 0x22CCFF, 1.5f, 175, OrbType.BLUE, 1)
                }));
        reg(new CharacterDef("large_speakerman", Faction.AGENTS, Faction.AllianceSide.ALLIANCE, "skibidi_toilet_vit",
                "geo/big_speakerman.geo.json", "textures/entities/big_speakerman.texture.png", null, "animations/big_speakerman.animation.json",
                "Skibiditoilet_idle", "Skibiditoilet_walk", null, null, null,
                8.06f, 0.86f, ScaleClass.LARGE_UNIT, 380.0, 18.0, 0.7, false, true, false,
                MUZ_SINGLE, 0xFF4444, 24f, 0.72f, new SkillSpec[]{
                        new SkillSpec(AbilityType.MELEE_SLAM, "skill.gman_morph.large_speakerman.0", 0xFF4444, 1.5f, 22, null, 1),
                        new SkillSpec(AbilityType.SONIC_WAVE, "skill.gman_morph.large_speakerman.1", 0xFF3333, 1.5f, 32, null, 1),
                        new SkillSpec(AbilityType.RAM_DASH, "skill.gman_morph.large_speakerman.2", 0xFF4444, 1.3f, 55, null, 1),
                        new SkillSpec(AbilityType.RAGE_BUFF, "skill.gman_morph.large_speakerman.3", 0xFF2222, 1.6f, 175, null, 1)
                }));
        reg(new CharacterDef("engineer_cameraman", Faction.AGENTS, Faction.AllianceSide.ALLIANCE, "skibidi_toilet_vit",
                "geo/engineer_cameraman.geo.json", "textures/entities/engineer_cameraman.texture.png", null, "animations/engineer_cameraman.animation.json",
                "Skibiditoilet_idle", "Skibiditoilet_walk", null, null, null,
                1.98f, 0.86f, ScaleClass.AGENT, 180.0, 12.0, 0.3, false, true, false,
                MUZ_SINGLE, 0x44DDFF, 12f, 0.75f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.engineer_cameraman.0", 0x44DDFF, 1.0f, 0, null, 1),
                        new SkillSpec(AbilityType.HEAL_PULSE, "skill.gman_morph.engineer_cameraman.1", 0x44FF88, 1.3f, 75, null, 1),
                        new SkillSpec(AbilityType.HOLO_SHIELD, "skill.gman_morph.engineer_cameraman.2", 0x33CCFF, 1.1f, 130, null, 1),
                        new SkillSpec(AbilityType.SUMMON_SQUAD, "skill.gman_morph.engineer_cameraman.3", 0x44CCFF, 1.2f, 170, null, 1)
                }));
        reg(new CharacterDef("cameraman", Faction.AGENTS, Faction.AllianceSide.ALLIANCE, "skibidi_toilet_vit",
                "geo/cameraman500.geo.json", "textures/entities/cameraman.texture.png", null, "animations/cameraman500.animation.json",
                "Skibiditoilet_idle", "Skibiditoilet_walk", null, null, null,
                1.89f, 0.86f, ScaleClass.AGENT, 120.0, 8.0, 0.2, false, false, false,
                MUZ_SINGLE, 0x44AAFF, 12f, 0.6f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.cameraman.0", 0x44BBFF, 0.9f, 0, null, 1),
                        new SkillSpec(AbilityType.ENERGY_ORB, "skill.gman_morph.cameraman.1", 0x22CCFF, 1.0f, 20, OrbType.BLUE, 1),
                        new SkillSpec(AbilityType.RAM_DASH, "skill.gman_morph.cameraman.2", 0x44AAFF, 1.2f, 48, null, 1),
                        new SkillSpec(AbilityType.SUMMON_SQUAD, "skill.gman_morph.cameraman.3", 0x44AAFF, 1.0f, 160, null, 1)
                }));
        reg(new CharacterDef("speakerman", Faction.AGENTS, Faction.AllianceSide.ALLIANCE, "skibidi_toilet_vit",
                "geo/spikerman.geo.json", "textures/entities/spikerman.texture.png", null, "animations/spikerman.animation.json",
                "Skibiditoilet_idle", "animation.gojihmd.walk", "animation.gojihmd.attack2", null, null,
                1.91f, 0.86f, ScaleClass.AGENT, 130.0, 8.0, 0.2, false, true, false,
                MUZ_SINGLE, 0xFF5555, 13f, 0.6f, new SkillSpec[]{
                        new SkillSpec(AbilityType.BLADE_SLASH, "skill.gman_morph.speakerman.0", 0xFF5555, 1.0f, 14, null, 1),
                        new SkillSpec(AbilityType.SONIC_WAVE, "skill.gman_morph.speakerman.1", 0xFF4444, 1.2f, 32, null, 1),
                        new SkillSpec(AbilityType.RAM_DASH, "skill.gman_morph.speakerman.2", 0xFF5555, 1.25f, 48, null, 1),
                        new SkillSpec(AbilityType.RAGE_BUFF, "skill.gman_morph.speakerman.3", 0xFF3333, 1.4f, 160, null, 1)
                }));
        reg(new CharacterDef("strider_camera", Faction.AGENTS, Faction.AllianceSide.ALLIANCE, "skibidi_toilet_vit",
                "geo/striderrr-camera.geo.json", "textures/entities/strider_camera.texture.png", "textures/entities/strider_camera.texture2.png", "animations/striderrr-camera.animation.json",
                "Skibiditoilet_idle", "Skibiditoilet_walk", null, null, null,
                3.48f, 0.65f, ScaleClass.LARGE_UNIT, 380.0, 18.0, 0.7, true, true, false,
                MUZ_2_CANNON, 0x22BBFF, 18f, 0.75f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.strider_camera.0", 0x22CCFF, 1.35f, 0, null, 1),
                        new SkillSpec(AbilityType.TRIPLE_ORB, "skill.gman_morph.strider_camera.1", 0x22CCFF, 1.3f, 22, OrbType.BLUE, 1),
                        new SkillSpec(AbilityType.HOLO_SHIELD, "skill.gman_morph.strider_camera.2", 0x33BBFF, 1.1f, 130, null, 1),
                        new SkillSpec(AbilityType.CORE_GIGA_BEAM, "skill.gman_morph.strider_camera.3", 0x11CCFF, 1.65f, 190, null, 1)
                }));
        reg(new CharacterDef("strider_speaker", Faction.AGENTS, Faction.AllianceSide.ALLIANCE, "skibidi_toilet_vit",
                "geo/strider_speaker.geo.json", "textures/entities/strider_speaker.texture.png", null, "animations/strider_speaker.animation.json",
                "Skibiditoilet_idle", "Skibiditoilet_walk", null, null, null,
                4.93f, 0.65f, ScaleClass.LARGE_UNIT, 380.0, 18.0, 0.7, true, true, false,
                MUZ_SINGLE, 0xFF4444, 18f, 0.75f, new SkillSpec[]{
                        new SkillSpec(AbilityType.SONIC_WAVE, "skill.gman_morph.strider_speaker.0", 0xFF3333, 1.6f, 26, null, 1),
                        new SkillSpec(AbilityType.ENERGY_ORB, "skill.gman_morph.strider_speaker.1", 0xFF2244, 1.3f, 18, OrbType.CRIMSON, 1),
                        new SkillSpec(AbilityType.RAM_DASH, "skill.gman_morph.strider_speaker.2", 0xFF4444, 1.4f, 48, null, 1),
                        new SkillSpec(AbilityType.TITAN_SLAM, "skill.gman_morph.strider_speaker.3", 0xFF2222, 1.6f, 190, OrbType.CRIMSON, 1)
                }));
        reg(new CharacterDef("camera_dropship", Faction.AGENTS, Faction.AllianceSide.ALLIANCE, "dnz_skibiditoiletmod",
                "geo/camera_dropper.geo.json", "textures/entities/cameradropper.png", null, "animations/camera_dropper.animation.json",
                "camera_dropper_idle", "camera_dropper_fly", null, null, null,
                1.38f, 0.55f, ScaleClass.LARGE_UNIT, 340.0, 16.0, 0.6, true, true, false,
                MUZ_2_CANNON, 0x44CCFF, 14f, 0.75f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.camera_dropship.0", 0x44CCFF, 1.25f, 0, null, 1),
                        new SkillSpec(AbilityType.ENERGY_ORB, "skill.gman_morph.camera_dropship.1", 0x22CCFF, 1.3f, 20, OrbType.BLUE, 1),
                        new SkillSpec(AbilityType.RAM_DASH, "skill.gman_morph.camera_dropship.2", 0x44CCFF, 1.5f, 45, null, 1),
                        new SkillSpec(AbilityType.SUMMON_SQUAD, "skill.gman_morph.camera_dropship.3", 0x33BBFF, 1.3f, 160, null, 1)
                }));
        reg(new CharacterDef("buzzsaw_mutant", Faction.SKIBIDI_ZOO, Faction.AllianceSide.SKIBIDI, "skibidi_toilet_vit",
                "geo/buzzsaw_mutant_skibidi_toilet.geo.json", "textures/entities/buzzsaw_mutant_skibidi_toilet_texture.png", null, "animations/buzzsaw_mutant_skibidi_toilet.animation.json",
                "animation.big-cammen", "animation.big-walk", "animation.big-atak", null, null,
                2.72f, 0.85f, ScaleClass.LARGE_UNIT, 480.0, 18.0, 0.75, true, true, false,
                MUZ_SINGLE, 0xFFAA22, 28f, 0.75f, new SkillSpec[]{
                        new SkillSpec(AbilityType.BLADE_SLASH, "skill.gman_morph.buzzsaw_mutant.0", 0xFFAA22, 1.6f, 12, null, 1),
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.buzzsaw_mutant.1", 0xFFD93D, 1.25f, 0, null, 1),
                        new SkillSpec(AbilityType.RAM_DASH, "skill.gman_morph.buzzsaw_mutant.2", 0xFF9911, 1.5f, 45, null, 1),
                        new SkillSpec(AbilityType.RAGE_BUFF, "skill.gman_morph.buzzsaw_mutant.3", 0xFF8800, 1.75f, 175, null, 1)
                }));
        reg(new CharacterDef("prototype_mutant", Faction.SKIBIDI_ZOO, Faction.AllianceSide.SKIBIDI, "skibidi_toilet_vit",
                "geo/prototype_skibidi_mutant3.geo.json", "textures/entities/prototype_skibidi_mutant3.texture.png", null, "animations/prototype_skibidi_mutant3.animation.json",
                "Skibiditoilet_idle", "Skibiditoilet_walk", null, null, null,
                7.44f, 0.85f, ScaleClass.LARGE_UNIT, 520.0, 20.0, 0.8, false, false, false,
                MUZ_SINGLE, 0xFF8833, 30f, 0.72f, new SkillSpec[]{
                        new SkillSpec(AbilityType.MELEE_SLAM, "skill.gman_morph.prototype_mutant.0", 0xFF8833, 1.65f, 20, null, 1),
                        new SkillSpec(AbilityType.SONIC_WAVE, "skill.gman_morph.prototype_mutant.1", 0xFFAA22, 1.4f, 34, null, 1),
                        new SkillSpec(AbilityType.RAM_DASH, "skill.gman_morph.prototype_mutant.2", 0xFF8833, 1.45f, 50, null, 1),
                        new SkillSpec(AbilityType.RAGE_BUFF, "skill.gman_morph.prototype_mutant.3", 0xFF6622, 1.7f, 175, null, 1)
                }));
        reg(new CharacterDef("glitch_toilet", Faction.SKIBIDI_ZOO, Faction.AllianceSide.SKIBIDI, "skibidi_toilet_vit",
                "geo/glitch_toilet.geo.json", "textures/entities/glitch_toilet.texture.png", null, "animations/glitch_toilet.animation.json",
                "Glitchtoilet_idle", null, null, null, null,
                1.84f, 0.65f, ScaleClass.AGENT, 320.0, 14.0, 0.5, true, true, false,
                MUZ_SINGLE, 0x44FFFF, 24f, 0.7f, new SkillSpec[]{
                        new SkillSpec(AbilityType.RAM_DASH, "skill.gman_morph.glitch_toilet.0", 0x44FFFF, 1.85f, 22, null, 1),
                        new SkillSpec(AbilityType.ENERGY_ORB, "skill.gman_morph.glitch_toilet.1", 0x22CCFF, 1.3f, 16, OrbType.BLUE, 1),
                        new SkillSpec(AbilityType.TELEPORT, "skill.gman_morph.glitch_toilet.2", 0x44FFFF, 1.5f, 28, null, 1),
                        new SkillSpec(AbilityType.RAGE_BUFF, "skill.gman_morph.glitch_toilet.3", 0x00FFFF, 1.8f, 150, null, 1)
                }));
        reg(new CharacterDef("terminator_toilet", Faction.SKIBIDI_ZOO, Faction.AllianceSide.SKIBIDI, "skibidi_toilet_vit",
                "geo/terminator-toilet.geo.json", "textures/entities/terminator-toilettexture.png", null, "animations/terminator-toilet.animation.json",
                "animation.big-cammen", "animation.big-walk", "animation.big-atak", null, null,
                2.48f, 0.84f, ScaleClass.LARGE_UNIT, 500.0, 20.0, 0.8, true, true, true,
                MUZ_2_CANNON, 0xFF4433, 26f, 0.78f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.terminator_toilet.0", 0xFF3322, 1.4f, 0, null, 1),
                        new SkillSpec(AbilityType.BLADE_SLASH, "skill.gman_morph.terminator_toilet.1", 0xFF5533, 1.5f, 16, null, 1),
                        new SkillSpec(AbilityType.RAM_DASH, "skill.gman_morph.terminator_toilet.2", 0xFF4433, 1.6f, 38, null, 1),
                        new SkillSpec(AbilityType.ORB_BARRAGE, "skill.gman_morph.terminator_toilet.3", 0xFF2222, 1.7f, 185, OrbType.CRIMSON, 1)
                }));
        reg(new CharacterDef("mafia_toilet", Faction.SKIBIDI_ZOO, Faction.AllianceSide.SKIBIDI, "skibidi_toilet_vit",
                "geo/mafia_skibidi_toilet2.geo.json", "textures/entities/mafia_skibidi_toilet1.png", null, "animations/mafia_skibidi_toilet2.animation.json",
                "Skibiditoilet_idle", "Skibiditoilet_walk", null, null, null,
                1.76f, 0.65f, ScaleClass.LARGE_UNIT, 440.0, 18.0, 0.7, true, false, false,
                MUZ_SINGLE, 0x88FF33, 20f, 0.75f, new SkillSpec[]{
                        new SkillSpec(AbilityType.ACID_STREAM, "skill.gman_morph.mafia_toilet.0", 0x66FF22, 1.25f, 0, null, 1),
                        new SkillSpec(AbilityType.ENERGY_ORB, "skill.gman_morph.mafia_toilet.1", 0x66FF22, 1.35f, 20, OrbType.ACID, 1),
                        new SkillSpec(AbilityType.HOLO_SHIELD, "skill.gman_morph.mafia_toilet.2", 0xFFCC44, 1.1f, 130, null, 1),
                        new SkillSpec(AbilityType.ORB_BARRAGE, "skill.gman_morph.mafia_toilet.3", 0x66FF22, 1.65f, 185, OrbType.ACID, 1)
                }));
        reg(new CharacterDef("swat_toilet", Faction.SKIBIDI_ZOO, Faction.AllianceSide.SKIBIDI, "skibidi_toilet_vit",
                "geo/swat_toilet.geo.json", "textures/entities/swat_toilet_texture.png", null, "animations/swat_toilet.animation.json",
                "idle", "walk", "atak", "hit", null,
                5.44f, 0.82f, ScaleClass.LARGE_UNIT, 520.0, 22.0, 0.8, true, true, false,
                MUZ_2_CANNON, 0xFFCC33, 26f, 0.85f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.swat_toilet.0", 0xFFCC33, 1.35f, 0, null, 1),
                        new SkillSpec(AbilityType.ROCKET_VOLLEY, "skill.gman_morph.swat_toilet.1", 0xFFAA22, 1.4f, 24, OrbType.YELLOW, 1),
                        new SkillSpec(AbilityType.HOLO_SHIELD, "skill.gman_morph.swat_toilet.2", 0xFFCC33, 1.3f, 120, null, 1),
                        new SkillSpec(AbilityType.TITAN_SLAM, "skill.gman_morph.swat_toilet.3", 0xFFBB22, 1.65f, 190, OrbType.YELLOW, 1)
                }));
        reg(new CharacterDef("acid_claw_toilet", Faction.SKIBIDI_ZOO, Faction.AllianceSide.SKIBIDI, "skibidi_toilet_vit",
                "geo/balaclava_acid_claw_toilet.geo.json", "textures/entities/balaclava_acid_claw_toilet_texture.png", null, "animations/balaclava_acid_claw_toilet.animation.json",
                "idle", "walk", "atak", null, null,
                4.54f, 0.68f, ScaleClass.LARGE_UNIT, 420.0, 16.0, 0.65, false, false, false,
                MUZ_SINGLE, 0x55FF33, 22f, 0.7f, new SkillSpec[]{
                        new SkillSpec(AbilityType.ACID_STREAM, "skill.gman_morph.acid_claw_toilet.0", 0x55FF33, 1.3f, 0, null, 1),
                        new SkillSpec(AbilityType.ENERGY_WHIP, "skill.gman_morph.acid_claw_toilet.1", 0x66FF22, 1.4f, 24, null, 1),
                        new SkillSpec(AbilityType.RAM_DASH, "skill.gman_morph.acid_claw_toilet.2", 0x55FF33, 1.35f, 48, null, 1),
                        new SkillSpec(AbilityType.ORB_BARRAGE, "skill.gman_morph.acid_claw_toilet.3", 0x66FF22, 1.65f, 180, OrbType.ACID, 1)
                }));
        reg(new CharacterDef("acid_skull_toilet", Faction.SKIBIDI_ZOO, Faction.AllianceSide.SKIBIDI, "skibidi_toilet_vit",
                "geo/skelet-toiletew.geo.json", "textures/entities/skelet-toiletewtexture.png", null, "animations/skelet-toiletew.animation.json",
                "idle", null, "atak", null, null,
                4.75f, 0.68f, ScaleClass.LARGE_UNIT, 380.0, 14.0, 0.6, true, true, true,
                MUZ_SINGLE, 0x44FF22, 18f, 0.7f, new SkillSpec[]{
                        new SkillSpec(AbilityType.ACID_STREAM, "skill.gman_morph.acid_skull_toilet.0", 0x44FF22, 1.35f, 0, null, 1),
                        new SkillSpec(AbilityType.TRIPLE_ORB, "skill.gman_morph.acid_skull_toilet.1", 0x66FF22, 1.3f, 22, OrbType.ACID, 1),
                        new SkillSpec(AbilityType.RAM_DASH, "skill.gman_morph.acid_skull_toilet.2", 0x44FF22, 1.4f, 50, null, 1),
                        new SkillSpec(AbilityType.ORB_BARRAGE, "skill.gman_morph.acid_skull_toilet.3", 0x44FF22, 1.65f, 180, OrbType.ACID, 1)
                }));
        reg(new CharacterDef("katana_toilet", Faction.SKIBIDI_ZOO, Faction.AllianceSide.SKIBIDI, "skibidi_toilet_vit",
                "geo/katana-toilet.geo.json", "textures/entities/katana-toilettexture.png", null, "animations/katana-toilet.animation.json",
                "idle", "walk", "atak", null, null,
                15.41f, 0.68f, ScaleClass.TITAN, 640.0, 20.0, 0.8, true, false, false,
                MUZ_SINGLE, 0xFF5544, 32f, 0.78f, new SkillSpec[]{
                        new SkillSpec(AbilityType.BLADE_SLASH, "skill.gman_morph.katana_toilet.0", 0xFF5544, 1.7f, 14, null, 1),
                        new SkillSpec(AbilityType.RAM_DASH, "skill.gman_morph.katana_toilet.1", 0xFF6644, 1.6f, 40, null, 1),
                        new SkillSpec(AbilityType.HOLO_SHIELD, "skill.gman_morph.katana_toilet.2", 0xFFAA44, 1.2f, 110, null, 1),
                        new SkillSpec(AbilityType.RAGE_BUFF, "skill.gman_morph.katana_toilet.3", 0xFF3333, 1.85f, 180, null, 1)
                }));
        reg(new CharacterDef("hydra_toilet", Faction.SKIBIDI_ZOO, Faction.AllianceSide.SKIBIDI, "dnz_skibiditoiletmod",
                "geo/hydratoilet.geo.json", "textures/entities/hydratoilettexture.png", null, "animations/hydratoilet.animation.json",
                "hydratoilet_idle", "hydratoilet_walk", "hydratoilet_attack", null, null,
                2.5f, 0.65f, ScaleClass.TITAN, 720.0, 20.0, 0.85, false, false, false,
                MUZ_4_ASTRO, 0xFFBB33, 26f, 0.75f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.hydra_toilet.0", 0xFFBB33, 1.4f, 0, null, 1),
                        new SkillSpec(AbilityType.SONIC_WAVE, "skill.gman_morph.hydra_toilet.1", 0xFFAA22, 1.6f, 34, null, 1),
                        new SkillSpec(AbilityType.HEAL_PULSE, "skill.gman_morph.hydra_toilet.2", 0x44FF66, 1.3f, 95, null, 1),
                        new SkillSpec(AbilityType.ORB_BARRAGE, "skill.gman_morph.hydra_toilet.3", 0xFFAA22, 1.75f, 190, OrbType.YELLOW, 1)
                }));
        reg(new CharacterDef("multihead_toilet", Faction.SKIBIDI_ZOO, Faction.AllianceSide.SKIBIDI, "skibidi_toilet_vit",
                "geo/multi-head_toilet3.geo.json", "textures/entities/multi-head_toilet.texture.png", null, "animations/multi-head_toilet3.animation.json",
                "Skibiditoilet_idle", "Skibiditoilet_walk", null, null, null,
                3.97f, 0.68f, ScaleClass.LARGE_UNIT, 480.0, 16.0, 0.7, false, false, false,
                MUZ_2_CANNON, 0xFFCC44, 22f, 0.7f, new SkillSpec[]{
                        new SkillSpec(AbilityType.SONIC_WAVE, "skill.gman_morph.multihead_toilet.0", 0xFFCC44, 1.45f, 32, null, 1),
                        new SkillSpec(AbilityType.TRIPLE_ORB, "skill.gman_morph.multihead_toilet.1", 0xFFD93D, 1.3f, 22, OrbType.YELLOW, 1),
                        new SkillSpec(AbilityType.RAM_DASH, "skill.gman_morph.multihead_toilet.2", 0xFFBB33, 1.35f, 50, null, 1),
                        new SkillSpec(AbilityType.RAGE_BUFF, "skill.gman_morph.multihead_toilet.3", 0xFFAA22, 1.6f, 175, null, 1)
                }));
        reg(new CharacterDef("triple_boss", Faction.SKIBIDI_ZOO, Faction.AllianceSide.SKIBIDI, "dnz_skibiditoiletmod",
                "geo/triple_toilet.geo.json", "textures/entities/triple_toilet.png", null, "animations/triple_toilet.animation.json",
                "tripletoilet_idle", null, "tripletoilet_attack", null, null,
                1.75f, 0.62f, ScaleClass.TITAN, 680.0, 20.0, 0.85, false, false, false,
                MUZ_4_ASTRO, 0xFFCC22, 26f, 0.75f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.triple_boss.0", 0xFFCC22, 1.45f, 0, null, 1),
                        new SkillSpec(AbilityType.SONIC_WAVE, "skill.gman_morph.triple_boss.1", 0xFFAA22, 1.55f, 34, null, 1),
                        new SkillSpec(AbilityType.RAM_DASH, "skill.gman_morph.triple_boss.2", 0xFFBB22, 1.4f, 55, null, 1),
                        new SkillSpec(AbilityType.TITAN_SLAM, "skill.gman_morph.triple_boss.3", 0xFFCC22, 1.8f, 200, OrbType.YELLOW, 1)
                }));
        reg(new CharacterDef("holy_toilet", Faction.SKIBIDI_ZOO, Faction.AllianceSide.SKIBIDI, "dnz_skibiditoiletmod",
                "geo/holy_toilet.geo.json", "textures/entities/holy_toilet.png", null, "animations/holy_toilet.animation.json",
                "idle", null, null, null, null,
                1.75f, 0.65f, ScaleClass.LARGE_UNIT, 450.0, 18.0, 0.7, true, true, true,
                MUZ_EYES, 0xFFFFAA, 20f, 0.82f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.holy_toilet.0", 0xFFFFAA, 1.35f, 0, null, 1),
                        new SkillSpec(AbilityType.HEAL_PULSE, "skill.gman_morph.holy_toilet.1", 0xFFEE88, 1.5f, 70, null, 1),
                        new SkillSpec(AbilityType.HOLO_SHIELD, "skill.gman_morph.holy_toilet.2", 0xFFFF99, 1.3f, 120, null, 1),
                        new SkillSpec(AbilityType.ORBITAL_BEAM, "skill.gman_morph.holy_toilet.3", 0xFFFFBB, 1.75f, 200, null, 1)
                }));
        reg(new CharacterDef("angel_toilet", Faction.SKIBIDI_ZOO, Faction.AllianceSide.SKIBIDI, "skibidi_toilet_vit",
                "geo/angel-toilet2.geo.json", "textures/entities/angel-toilet2_texture.png", "textures/entities/angel-toilet_svet_texture.png", "animations/angel-toilet2.animation.json",
                "Skibiditoilet_idle", null, null, null, null,
                1.76f, 0.68f, ScaleClass.LARGE_UNIT, 420.0, 16.0, 0.6, true, true, true,
                MUZ_EYES, 0xFFF5AA, 18f, 0.8f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.angel_toilet.0", 0xFFF5AA, 1.3f, 0, null, 1),
                        new SkillSpec(AbilityType.HEAL_PULSE, "skill.gman_morph.angel_toilet.1", 0xFFEE88, 1.4f, 70, null, 1),
                        new SkillSpec(AbilityType.HOLO_SHIELD, "skill.gman_morph.angel_toilet.2", 0xFFFFAA, 1.2f, 125, null, 1),
                        new SkillSpec(AbilityType.ORBITAL_BEAM, "skill.gman_morph.angel_toilet.3", 0xFFFFCC, 1.7f, 200, null, 1)
                }));
        reg(new CharacterDef("demon_toilet", Faction.SKIBIDI_ZOO, Faction.AllianceSide.SKIBIDI, "skibidi_toilet_vit",
                "geo/demon-toilet.geo.json", "textures/entities/semon-toilet-texture.png", null, "animations/demon-toilet.animation.json",
                "speakerman_idle", null, "speakerman_attack", null, null,
                10.73f, 0.68f, ScaleClass.TITAN, 740.0, 22.0, 0.85, true, true, true,
                MUZ_EYES, 0xFF3311, 28f, 0.78f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.demon_toilet.0", 0xFF3311, 1.5f, 0, null, 1),
                        new SkillSpec(AbilityType.TRIPLE_ORB, "skill.gman_morph.demon_toilet.1", 0xFF4411, 1.45f, 22, OrbType.ORANGE, 1),
                        new SkillSpec(AbilityType.RAM_DASH, "skill.gman_morph.demon_toilet.2", 0xFF2211, 1.5f, 50, null, 1),
                        new SkillSpec(AbilityType.TITAN_SLAM, "skill.gman_morph.demon_toilet.3", 0xFF2200, 1.9f, 200, OrbType.ORANGE, 1)
                }));
        reg(new CharacterDef("vacuum_toilet", Faction.SKIBIDI_ZOO, Faction.AllianceSide.SKIBIDI, "dnz_skibiditoiletmod",
                "geo/vacuum_toilet.geo.json", "textures/entities/texturevacuum.png", null, "animations/vacuum_toilet.animation.json",
                "vaccum_idle", null, "vaccum_attack", null, null,
                3.2f, 0.65f, ScaleClass.TITAN, 650.0, 20.0, 0.85, false, false, false,
                MUZ_SINGLE, 0xAA66FF, 26f, 0.78f, new SkillSpec[]{
                        new SkillSpec(AbilityType.VACUUM_PULL, "skill.gman_morph.vacuum_toilet.0", 0xAA66FF, 1.4f, 0, null, 1),
                        new SkillSpec(AbilityType.MELEE_SLAM, "skill.gman_morph.vacuum_toilet.1", 0x9955EE, 1.5f, 24, null, 1),
                        new SkillSpec(AbilityType.HOLO_SHIELD, "skill.gman_morph.vacuum_toilet.2", 0xAA66FF, 1.2f, 130, null, 1),
                        new SkillSpec(AbilityType.TITAN_SLAM, "skill.gman_morph.vacuum_toilet.3", 0x8833FF, 1.85f, 200, OrbType.PURPLE, 1)
                }));
        reg(new CharacterDef("rocket_toilet", Faction.SKIBIDI_ZOO, Faction.AllianceSide.SKIBIDI, "dnz_skibiditoiletmod",
                "geo/rocket_toilet.geo.json", "textures/entities/rocket_toilet.png", null, "animations/rocket_toilet.animation.json",
                "rocket_idle", null, "rocket_attack", null, null,
                1.94f, 0.65f, ScaleClass.LARGE_UNIT, 380.0, 16.0, 0.65, true, false, true,
                MUZ_2_CANNON, 0xFF8822, 18f, 0.7f, new SkillSpec[]{
                        new SkillSpec(AbilityType.ROCKET_VOLLEY, "skill.gman_morph.rocket_toilet.0", 0xFF8822, 1.4f, 18, OrbType.YELLOW, 1),
                        new SkillSpec(AbilityType.ENERGY_ORB, "skill.gman_morph.rocket_toilet.1", 0xFF6611, 1.4f, 18, OrbType.ORANGE, 1),
                        new SkillSpec(AbilityType.RAM_DASH, "skill.gman_morph.rocket_toilet.2", 0xFF8822, 1.65f, 42, null, 1),
                        new SkillSpec(AbilityType.ORB_BARRAGE, "skill.gman_morph.rocket_toilet.3", 0xFF5511, 1.8f, 185, OrbType.YELLOW, 1)
                }));
        reg(new CharacterDef("camo_tank_toilet", Faction.SKIBIDI_ZOO, Faction.AllianceSide.SKIBIDI, "skibidi_toilet_vit",
                "geo/giant_camo_skibidi_toilet.geo.json", "textures/entities/giant_camo_skibidi_toilet.texture.png", "textures/entities/giant_camo_skibidi_toilet_svet.texture.png", "animations/giant_camo_skibidi_toilet.animation.json",
                "Skibiditoilet_idle", null, null, null, null,
                1.76f, 0.68f, ScaleClass.TITAN, 780.0, 26.0, 0.9, false, false, true,
                MUZ_2_CANNON, 0x99CC44, 24f, 0.85f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.camo_tank_toilet.0", 0xFFCC33, 1.45f, 0, null, 1),
                        new SkillSpec(AbilityType.ROCKET_VOLLEY, "skill.gman_morph.camo_tank_toilet.1", 0xFFAA22, 1.5f, 24, OrbType.YELLOW, 1),
                        new SkillSpec(AbilityType.HOLO_SHIELD, "skill.gman_morph.camo_tank_toilet.2", 0x88BB44, 1.3f, 120, null, 1),
                        new SkillSpec(AbilityType.ORB_BARRAGE, "skill.gman_morph.camo_tank_toilet.3", 0xFFAA22, 1.8f, 195, OrbType.YELLOW, 1)
                }));
        reg(new CharacterDef("spider_toilet", Faction.SKIBIDI_ZOO, Faction.AllianceSide.SKIBIDI, "skibidi_toilet_vit",
                "geo/strider_skibidi_toilet.geo.json", "textures/entities/strider_skibidi_toilet_texture.png", null, "animations/strider_skibidi_toilet.animation.json",
                "Skibiditoilet_idle", "Skibiditoilet_walk", null, null, null,
                4.11f, 0.68f, ScaleClass.LARGE_UNIT, 380.0, 16.0, 0.65, false, false, false,
                MUZ_SINGLE, 0xFFAA44, 20f, 0.7f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.spider_toilet.0", 0xFFBB33, 1.2f, 0, null, 1),
                        new SkillSpec(AbilityType.MELEE_SLAM, "skill.gman_morph.spider_toilet.1", 0xFFAA44, 1.35f, 22, null, 1),
                        new SkillSpec(AbilityType.RAM_DASH, "skill.gman_morph.spider_toilet.2", 0xFFAA44, 1.45f, 45, null, 1),
                        new SkillSpec(AbilityType.SUMMON_SQUAD, "skill.gman_morph.spider_toilet.3", 0xFFAA44, 1.2f, 170, null, 1)
                }));
        reg(new CharacterDef("police_toilet", Faction.SKIBIDI_ZOO, Faction.AllianceSide.SKIBIDI, "skibidi_toilet_vit",
                "geo/police_toilet2.geo.json", "textures/entities/police-toilet_texture2.png", "textures/entities/polikesvet3.png", "animations/police_toilet2.animation.json",
                "Skibiditoilet_idle", null, null, null, null,
                1.76f, 0.65f, ScaleClass.LARGE_UNIT, 340.0, 16.0, 0.6, false, true, false,
                MUZ_SINGLE, 0x3377FF, 18f, 0.75f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.police_toilet.0", 0x3388FF, 1.2f, 0, null, 1),
                        new SkillSpec(AbilityType.SONIC_WAVE, "skill.gman_morph.police_toilet.1", 0xFF3355, 1.35f, 30, null, 1),
                        new SkillSpec(AbilityType.HOLO_SHIELD, "skill.gman_morph.police_toilet.2", 0x3388FF, 1.2f, 120, null, 1),
                        new SkillSpec(AbilityType.SUMMON_SQUAD, "skill.gman_morph.police_toilet.3", 0x3388FF, 1.2f, 165, null, 1)
                }));
        reg(new CharacterDef("heli_toilet", Faction.SKIBIDI_ZOO, Faction.AllianceSide.SKIBIDI, "skibidi_toilet_vit",
                "geo/nelicopter-toilet.geo.json", "textures/entities/nelicopter-toilet_texture.png", null, "animations/nelicopter-toilet.animation.json",
                "Skibiditoilet_idle", null, null, null, null,
                1.93f, 0.65f, ScaleClass.LARGE_UNIT, 300.0, 14.0, 0.5, true, false, false,
                MUZ_SINGLE, 0xFFCC44, 16f, 0.65f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.heli_toilet.0", 0xFFCC33, 1.15f, 0, null, 1),
                        new SkillSpec(AbilityType.ROCKET_VOLLEY, "skill.gman_morph.heli_toilet.1", 0xFFAA22, 1.25f, 22, OrbType.YELLOW, 1),
                        new SkillSpec(AbilityType.RAM_DASH, "skill.gman_morph.heli_toilet.2", 0xFFCC44, 1.5f, 42, null, 1),
                        new SkillSpec(AbilityType.SUMMON_SQUAD, "skill.gman_morph.heli_toilet.3", 0xFFCC44, 1.2f, 165, null, 1)
                }));
        reg(new CharacterDef("saw_toilet", Faction.SKIBIDI_ZOO, Faction.AllianceSide.SKIBIDI, "skibidi_toilet_vit",
                "geo/fly-toilet-pila1.geo.json", "textures/entities/poms.png", null, "animations/fly-toilet-pila1.animation.json",
                "idle", null, "atakc", null, null,
                5.0f, 0.65f, ScaleClass.LARGE_UNIT, 360.0, 16.0, 0.6, true, false, false,
                MUZ_SINGLE, 0xFF9933, 24f, 0.7f, new SkillSpec[]{
                        new SkillSpec(AbilityType.BLADE_SLASH, "skill.gman_morph.saw_toilet.0", 0xFF9933, 1.5f, 14, null, 1),
                        new SkillSpec(AbilityType.SONIC_WAVE, "skill.gman_morph.saw_toilet.1", 0xFFAA33, 1.25f, 32, null, 1),
                        new SkillSpec(AbilityType.RAM_DASH, "skill.gman_morph.saw_toilet.2", 0xFF9933, 1.45f, 45, null, 1),
                        new SkillSpec(AbilityType.RAGE_BUFF, "skill.gman_morph.saw_toilet.3", 0xFF7722, 1.65f, 170, null, 1)
                }));
        reg(new CharacterDef("parasite_toilet", Faction.SKIBIDI_ZOO, Faction.AllianceSide.SKIBIDI, "skibidi_toilet_vit",
                "geo/parasit-toilet1.geo.json", "textures/entities/parasit-toilet_texture.png", null, "animations/parasit-toilet1.animation.json",
                "Skibiditoilet_idle", "Skibiditoilet_walk", null, null, null,
                1.87f, 0.65f, ScaleClass.AGENT, 120.0, 8.0, 0.2, true, false, false,
                MUZ_SINGLE, 0xBB55FF, 14f, 0.55f, new SkillSpec[]{
                        new SkillSpec(AbilityType.RAM_DASH, "skill.gman_morph.parasite_toilet.0", 0xBB55FF, 1.5f, 25, null, 1),
                        new SkillSpec(AbilityType.ENERGY_ORB, "skill.gman_morph.parasite_toilet.1", 0xB84DFF, 1.15f, 20, OrbType.PURPLE, 1),
                        new SkillSpec(AbilityType.TELEPORT, "skill.gman_morph.parasite_toilet.2", 0xAA44FF, 1.2f, 38, null, 1),
                        new SkillSpec(AbilityType.SUMMON_SQUAD, "skill.gman_morph.parasite_toilet.3", 0xBB55FF, 1.1f, 155, null, 1)
                }));
        reg(new CharacterDef("skibidi_toilet", Faction.SKIBIDI_ZOO, Faction.AllianceSide.SKIBIDI, "skibidi_toilet_vit",
                "geo/skibidi_toilet.geo.json", "textures/entities/skibidi_toilet_texture.png", null, "animations/skibidi_toilet.animation.json",
                "Skibiditoilet_idle", null, null, null, null,
                1.81f, 0.65f, ScaleClass.AGENT, 140.0, 8.0, 0.3, false, false, false,
                MUZ_SINGLE, 0xEEEEEE, 14f, 0.5f, new SkillSpec[]{
                        new SkillSpec(AbilityType.MELEE_SLAM, "skill.gman_morph.skibidi_toilet.0", 0xFFDD66, 1.1f, 16, null, 1),
                        new SkillSpec(AbilityType.SONIC_WAVE, "skill.gman_morph.skibidi_toilet.1", 0xFFE24A, 1.2f, 32, null, 1),
                        new SkillSpec(AbilityType.RAM_DASH, "skill.gman_morph.skibidi_toilet.2", 0xFFDD66, 1.3f, 45, null, 1),
                        new SkillSpec(AbilityType.SUMMON_SQUAD, "skill.gman_morph.skibidi_toilet.3", 0xFFD93D, 1.2f, 160, null, 1)
                }));
        reg(new CharacterDef("big_toilet", Faction.SKIBIDI_ZOO, Faction.AllianceSide.SKIBIDI, "skibidi_toilet_vit",
                "geo/big-toilet.geo.json", "textures/entities/big_toilet_texture1.png", null, "animations/big-toilet.animation.json",
                "Skibiditoilet_idle", null, null, null, null,
                1.76f, 0.65f, ScaleClass.LARGE_UNIT, 340.0, 14.0, 0.65, false, false, false,
                MUZ_EYES, 0xFFDD55, 20f, 0.6f, new SkillSpec[]{
                        new SkillSpec(AbilityType.LASER_BEAM, "skill.gman_morph.big_toilet.0", 0xFFE24A, 1.05f, 0, null, 1),
                        new SkillSpec(AbilityType.SONIC_WAVE, "skill.gman_morph.big_toilet.1", 0xFFCC33, 1.35f, 34, null, 1),
                        new SkillSpec(AbilityType.RAM_DASH, "skill.gman_morph.big_toilet.2", 0xFFDD55, 1.35f, 50, null, 1),
                        new SkillSpec(AbilityType.RAGE_BUFF, "skill.gman_morph.big_toilet.3", 0xFFAA22, 1.5f, 170, null, 1)
                }));
        reg(new CharacterDef("fast_armored_toilet", Faction.SKIBIDI_ZOO, Faction.AllianceSide.SKIBIDI, "skibidi_toilet_vit",
                "geo/fastarmored.geo.json", "textures/entities/fastarmoredtexture.png", null, "animations/fastarmored.animation.json",
                "Skibiditoilet_spawn", "Skibiditoilet_walk", null, null, null,
                6.69f, 0.68f, ScaleClass.LARGE_UNIT, 440.0, 22.0, 0.8, false, true, true,
                MUZ_SINGLE, 0x99AACC, 22f, 0.85f, new SkillSpec[]{
                        new SkillSpec(AbilityType.RAM_DASH, "skill.gman_morph.fast_armored_toilet.0", 0x99BBDD, 1.65f, 30, null, 1),
                        new SkillSpec(AbilityType.MELEE_SLAM, "skill.gman_morph.fast_armored_toilet.1", 0xAABBDD, 1.45f, 22, null, 1),
                        new SkillSpec(AbilityType.HOLO_SHIELD, "skill.gman_morph.fast_armored_toilet.2", 0x99BBDD, 1.3f, 115, null, 1),
                        new SkillSpec(AbilityType.RAGE_BUFF, "skill.gman_morph.fast_armored_toilet.3", 0xAACCFF, 1.65f, 175, null, 1)
                }));
    }

    private CharacterRegistry() {}

    private static CharacterDef reg(CharacterDef def) {
        BY_ID.put(def.id, def);
        ALL.add(def);
        return def;
    }

    public static CharacterDef byId(String id) {
        if (id == null) return HUMAN;
        return BY_ID.getOrDefault(id.toLowerCase(Locale.ROOT), HUMAN);
    }

    public static CharacterDef byIdOrNull(String id) {
        if (id == null) return null;
        return BY_ID.get(id.toLowerCase(Locale.ROOT));
    }

    public static List<CharacterDef> all() {
        return Collections.unmodifiableList(ALL);
    }

    public static List<CharacterDef> available(boolean includeHuman) {
        List<CharacterDef> list = new ArrayList<>();
        for (CharacterDef d : ALL) {
            if (!includeHuman && d == HUMAN) continue;
            if (d.isAvailable()) list.add(d);
        }
        return list;
    }

    public static List<CharacterDef> byFaction(Faction faction) {
        List<CharacterDef> list = new ArrayList<>();
        for (CharacterDef d : ALL) {
            if (d.faction == faction && d.isAvailable()) list.add(d);
        }
        return list;
    }

    public static CharacterDef nextAvailable(CharacterDef cur) {
        List<CharacterDef> list = available(true);
        if (list.isEmpty()) return HUMAN;
        int i = list.indexOf(cur);
        return list.get((i + 1) % list.size());
    }

    public static CharacterDef prevAvailable(CharacterDef cur) {
        List<CharacterDef> list = available(true);
        if (list.isEmpty()) return HUMAN;
        int i = list.indexOf(cur);
        return list.get((i - 1 + list.size()) % list.size());
    }

    public static CharacterDef randomAvailable(Random rnd) {
        List<CharacterDef> list = available(false);
        return list.isEmpty() ? HUMAN : list.get(rnd.nextInt(list.size()));
    }
}
