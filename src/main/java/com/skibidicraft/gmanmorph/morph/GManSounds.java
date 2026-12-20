package com.skibidicraft.gmanmorph.morph;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

public final class GManSounds {
    private static final ResourceLocation DNZ_LASER = new ResourceLocation("dnz_skibiditoiletmod", "g-toilet_lazerbeam");
    private static final ResourceLocation DNZ_UPG_LASER = new ResourceLocation("dnz_skibiditoiletmod", "upgraded_g_toilet_laser");
    private static final ResourceLocation DNZ_RAGE = new ResourceLocation("dnz_skibiditoiletmod", "g3rage");
    private static final ResourceLocation DNZ_SPAWN = new ResourceLocation("dnz_skibiditoiletmod", "g-toiletspawn");
    private static final ResourceLocation DNZ_G3_SPAWN = new ResourceLocation("dnz_skibiditoiletmod", "g3spawn");
    private static final ResourceLocation DNZ_TTM_RED = new ResourceLocation("dnz_skibiditoiletmod", "ttm_redlight");
    private static final ResourceLocation DNZ_TCM_CORE = new ResourceLocation("dnz_skibiditoiletmod", "titan_cameraman_core");
    private static final ResourceLocation DNZ_TSM_LASER = new ResourceLocation("dnz_skibiditoiletmod", "titan_speakerman_lazer");
    private static final ResourceLocation DNZ_GLITCH = new ResourceLocation("dnz_skibiditoiletmod", "glitch_toilet_rush");
    private static final ResourceLocation DNZ_VACUUM = new ResourceLocation("dnz_skibiditoiletmod", "vacuum_toilet");
    private static final ResourceLocation VIT_LASER = new ResourceLocation("skibidi_toilet_vit", "lasir");
    private static final ResourceLocation VIT_SPEAKER = new ResourceLocation("skibidi_toilet_vit", "speaker");
    private static final ResourceLocation VIT_BIG_SKIBIDI = new ResourceLocation("skibidi_toilet_vit", "bigskibidi");
    private static final ResourceLocation VIT_EXPLODE = new ResourceLocation("skibidi_toilet_vit", "vzriv");
    private static final ResourceLocation VIT_STUN = new ResourceLocation("skibidi_toilet_vit", "stungunzvuk");
    private static final ResourceLocation VIT_PUSH = new ResourceLocation("skibidi_toilet_vit", "otbros");

    private GManSounds() {}

    public static SoundEvent resolve(ResourceLocation id, SoundEvent fallback) {
        SoundEvent ev = ForgeRegistries.SOUND_EVENTS.getValue(id);
        return ev != null ? ev : fallback;
    }

    public static void playAt(Level level, double x, double y, double z, SoundEvent sound, float vol, float pitch) {
        level.playSound(null, x, y, z, sound, SoundSource.PLAYERS, vol, pitch);
    }

    public static void playMorph(Entity e, CharacterDef def) {
        ResourceLocation id = (def.faction == Faction.ASTRO || def.scaleClass == ScaleClass.TITAN || def.scaleClass == ScaleClass.COLOSSAL)
                ? DNZ_G3_SPAWN : DNZ_SPAWN;
        SoundEvent ev = resolve(id, SoundEvents.BEACON_ACTIVATE);
        playAt(e.level(), e.getX(), e.getY(), e.getZ(), ev, 1.15f, 0.95f);
    }

    public static void playLaser(Entity e, CharacterDef def, boolean ult) {
        SoundEvent ev;
        if (def.id.contains("cameraman")) {
            ev = resolve(DNZ_TCM_CORE, resolve(VIT_LASER, SoundEvents.BEACON_AMBIENT));
        } else if (def.id.contains("speakerman")) {
            ev = resolve(DNZ_TSM_LASER, resolve(VIT_LASER, SoundEvents.BEACON_AMBIENT));
        } else if (ult || def.faction == Faction.ASTRO || def.scaleClass == ScaleClass.TITAN) {
            ev = resolve(DNZ_UPG_LASER, resolve(VIT_LASER, SoundEvents.BEACON_AMBIENT));
        } else {
            ev = resolve(DNZ_LASER, resolve(VIT_LASER, SoundEvents.BEACON_AMBIENT));
        }
        playAt(e.level(), e.getX(), e.getY(), e.getZ(), ev, ult ? 1.4f : 0.85f, ult ? 0.8f : 1.0f);
    }

    public static void playTvScreen(Entity e) {
        SoundEvent ev = resolve(DNZ_TTM_RED, SoundEvents.ELDER_GUARDIAN_CURSE);
        playAt(e.level(), e.getX(), e.getY(), e.getZ(), ev, 1.1f, 0.9f);
    }

    public static void playSonic(Entity e) {
        SoundEvent ev = resolve(VIT_SPEAKER, resolve(DNZ_RAGE, SoundEvents.WARDEN_SONIC_BOOM));
        playAt(e.level(), e.getX(), e.getY(), e.getZ(), ev, 1.4f, 0.95f);
    }

    public static void playVacuum(Entity e) {
        SoundEvent ev = resolve(DNZ_VACUUM, SoundEvents.ELYTRA_FLYING);
        playAt(e.level(), e.getX(), e.getY(), e.getZ(), ev, 0.9f, 0.8f);
    }

    public static void playDash(Entity e, boolean astro) {
        SoundEvent ev = astro ? resolve(VIT_PUSH, SoundEvents.WARDEN_SONIC_BOOM)
                : resolve(DNZ_GLITCH, SoundEvents.FIREWORK_ROCKET_LAUNCH);
        playAt(e.level(), e.getX(), e.getY(), e.getZ(), ev, 1.2f, astro ? 0.85f : 1.1f);
    }

    public static void playTeleport(Entity e) {
        playAt(e.level(), e.getX(), e.getY(), e.getZ(), SoundEvents.ENDERMAN_TELEPORT, 1.2f, 0.75f);
    }

    public static void playSlash(Entity e) {
        playAt(e.level(), e.getX(), e.getY(), e.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, 1.2f, 0.75f);
    }

    public static void playHeal(Entity e) {
        playAt(e.level(), e.getX(), e.getY(), e.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 1.2f);
    }

    public static void playRoar(Entity e) {
        SoundEvent ev = resolve(DNZ_RAGE, resolve(VIT_BIG_SKIBIDI, SoundEvents.RAVAGER_ROAR));
        playAt(e.level(), e.getX(), e.getY(), e.getZ(), ev, 1.4f, 0.9f);
    }

    public static void playExplode(Level level, double x, double y, double z) {
        playAt(level, x, y, z, resolve(VIT_EXPLODE, SoundEvents.GENERIC_EXPLODE), 1.3f, 0.95f);
    }

    public static void playStun(Level level, double x, double y, double z) {
        playAt(level, x, y, z, resolve(VIT_STUN, SoundEvents.BLAZE_SHOOT), 1.1f, 1.15f);
    }

    public static void playEmp(Level level, double x, double y, double z) {
        playAt(level, x, y, z, resolve(VIT_PUSH, SoundEvents.WARDEN_SONIC_BOOM), 1.2f, 0.85f);
    }

    public static void playShield(Entity e) {
        playAt(e.level(), e.getX(), e.getY(), e.getZ(), SoundEvents.BEACON_POWER_SELECT, 1.0f, 1.35f);
    }

    public static void playShieldBlock(Entity e) {
        playAt(e.level(), e.getX(), e.getY(), e.getZ(), SoundEvents.SHIELD_BLOCK, 1.0f, 0.85f);
    }
}
