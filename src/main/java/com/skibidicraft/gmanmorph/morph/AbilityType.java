package com.skibidicraft.gmanmorph.morph;

public enum AbilityType {
    // Hold-to-fire continuous abilities
    LASER_BEAM(true),
    TV_SCREEN(true),
    VACUUM_PULL(true),
    ACID_STREAM(true),

    // Instant ranged / melee / utility / ultimate abilities
    ENERGY_ORB(false),
    TRIPLE_ORB(false),
    EMP_CANNON(false),
    ROCKET_VOLLEY(false),
    ENERGY_WHIP(false),
    SONIC_WAVE(false),
    MELEE_SLAM(false),
    BLADE_SLASH(false),
    TELEPORT(false),
    HOLO_SHIELD(false),
    ASTRO_WARP(false),
    RAM_DASH(false),
    RAGE_BUFF(false),
    HEAL_PULSE(false),
    SUMMON_SQUAD(false),
    CORE_GIGA_BEAM(false),
    ORBITAL_BEAM(false),
    ORB_BARRAGE(false),
    TITAN_SLAM(false),
    DUCHESS_WRATH(false),
    BAZOOKA_VOLLEY(false);

    public final boolean hold;

    AbilityType(boolean hold) {
        this.hold = hold;
    }
}
