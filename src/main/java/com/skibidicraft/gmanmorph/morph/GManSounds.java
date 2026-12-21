package com.skibidicraft.gmanmorph.morph;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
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

    // Authentic meme, faction & base ambient sound IDs from installed Skibidi addon jars
    private static final ResourceLocation DNZ_SKIBIDI_IDLE = new ResourceLocation("dnz_skibiditoiletmod", "normalskibidiidle");
    private static final ResourceLocation DNZ_FLUSH = new ResourceLocation("dnz_skibiditoiletmod", "toilet_flush");
    private static final ResourceLocation DNZ_PLUNGER = new ResourceLocation("dnz_skibiditoiletmod", "plunger");
    private static final ResourceLocation DNZ_SPEAKER_1 = new ResourceLocation("dnz_skibiditoiletmod", "speakermanbass1");
    private static final ResourceLocation DNZ_SPEAKER_2 = new ResourceLocation("dnz_skibiditoiletmod", "speakermanbass2");
    private static final ResourceLocation DNZ_SPEAKER_STRIDER = new ResourceLocation("dnz_skibiditoiletmod", "striderspeakerbass");
    private static final ResourceLocation DNZ_SPEAKER_MAIN = new ResourceLocation("dnz_skibiditoiletmod", "speakerman");
    private static final ResourceLocation DNZ_TV_HYPNO = new ResourceLocation("dnz_skibiditoiletmod", "tvman_hypno");
    private static final ResourceLocation DNZ_TV_SCREEN = new ResourceLocation("dnz_skibiditoiletmod", "largetvmanscreen");
    private static final ResourceLocation DNZ_TV_WARP = new ResourceLocation("dnz_skibiditoiletmod", "tvman_teleport");
    private static final ResourceLocation DNZ_TCM_CALL = new ResourceLocation("dnz_skibiditoiletmod", "titancameraman_call");
    private static final ResourceLocation DNZ_TCM_SPAWN = new ResourceLocation("dnz_skibiditoiletmod", "titancameramanspawn");
    private static final ResourceLocation DNZ_SCIENTIST = new ResourceLocation("dnz_skibiditoiletmod", "scientist2spawn");
    private static final ResourceLocation DNZ_TRIPLE = new ResourceLocation("dnz_skibiditoiletmod", "tripleskibidispawn");
    private static final ResourceLocation DNZ_GLITCH_IDLE_1 = new ResourceLocation("dnz_skibiditoiletmod", "glitch_toilet_idle");
    private static final ResourceLocation DNZ_GLITCH_IDLE_2 = new ResourceLocation("dnz_skibiditoiletmod", "glitch_toilet_idle2");

    private static final ResourceLocation CRAFT_SKIBIDI = new ResourceLocation("skibidi_craft", "skibidi");
    private static final ResourceLocation CRAFT_JUGGY = new ResourceLocation("skibidi_craft", "juggyidle");
    private static final ResourceLocation CRAFT_DETAINER = new ResourceLocation("skibidi_craft", "detaineridle");
    private static final ResourceLocation CRAFT_UFO = new ResourceLocation("skibidi_craft", "ufoidle");

    private static final ResourceLocation VIT_SKIBIDI = new ResourceLocation("skibidi_toilet_vit", "skibidi");
    private static final ResourceLocation VIT_FLUSH = new ResourceLocation("skibidi_toilet_vit", "cmitie");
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

    public static void playAmbient(Level level, double x, double y, double z, SoundEvent sound, float vol, float pitch) {
        level.playSound(null, x, y, z, sound, SoundSource.AMBIENT, vol, pitch);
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

    // --- Living Base & Meme Sound Helpers ---

    public static void playSkibidiSong(Level level, double x, double y, double z, float vol, float pitch) {
        SoundEvent ev = resolve(DNZ_SKIBIDI_IDLE,
                resolve(VIT_SKIBIDI, resolve(CRAFT_SKIBIDI, SoundEvents.NOTE_BLOCK_CHIME.value())));
        playAmbient(level, x, y, z, ev, vol, pitch);
    }

    public static void playHolyChoir(Level level, double x, double y, double z, float vol) {
        SoundEvent ev = resolve(VIT_BIG_SKIBIDI,
                resolve(DNZ_TRIPLE, resolve(DNZ_SKIBIDI_IDLE, SoundEvents.BELL_BLOCK)));
        playAmbient(level, x, y, z, ev, vol, 0.78f);
    }

    public static void playFlush(Level level, double x, double y, double z, float vol) {
        SoundEvent ev = resolve(DNZ_FLUSH, resolve(VIT_FLUSH, SoundEvents.BUCKET_EMPTY));
        playAt(level, x, y, z, ev, vol, 1.0f);
    }

    public static void playPlunger(Level level, double x, double y, double z, float vol) {
        SoundEvent ev = resolve(DNZ_PLUNGER, resolve(DNZ_FLUSH, SoundEvents.SLIME_SQUISH));
        playAt(level, x, y, z, ev, vol, 1.05f);
    }

    public static void playSpeakerBass(Level level, double x, double y, double z, int variant, float vol) {
        ResourceLocation pick = switch (Math.floorMod(variant, 4)) {
            case 0 -> DNZ_SPEAKER_1;
            case 1 -> DNZ_SPEAKER_2;
            case 2 -> DNZ_SPEAKER_STRIDER;
            default -> DNZ_SPEAKER_MAIN;
        };
        SoundEvent ev = resolve(pick, resolve(VIT_SPEAKER, SoundEvents.NOTE_BLOCK_BASS.value()));
        playAmbient(level, x, y, z, ev, vol, 0.96f);
    }

    public static void playTvHum(Level level, double x, double y, double z, float vol) {
        SoundEvent ev = resolve(DNZ_TV_HYPNO, resolve(DNZ_TV_SCREEN, SoundEvents.BEACON_AMBIENT));
        playAmbient(level, x, y, z, ev, vol, 0.95f);
    }

    public static void playTvWarp(Level level, double x, double y, double z, float vol) {
        SoundEvent ev = resolve(DNZ_TV_WARP, SoundEvents.ENDERMAN_TELEPORT);
        playAt(level, x, y, z, ev, vol, 0.95f);
    }

    public static void playCameraHorn(Level level, double x, double y, double z, float vol) {
        SoundEvent ev = resolve(DNZ_TCM_CALL, resolve(DNZ_TCM_SPAWN, SoundEvents.RAID_HORN.value()));
        playAmbient(level, x, y, z, ev, vol, 0.95f);
    }

    public static void playScientist(Level level, double x, double y, double z, float vol) {
        SoundEvent ev = resolve(DNZ_SCIENTIST, resolve(DNZ_SPAWN, SoundEvents.VILLAGER_CELEBRATE));
        playAmbient(level, x, y, z, ev, vol, 0.95f);
    }

    public static void playAstroHum(Level level, double x, double y, double z, int variant, float vol) {
        ResourceLocation pick = switch (Math.floorMod(variant, 3)) {
            case 0 -> CRAFT_JUGGY;
            case 1 -> CRAFT_DETAINER;
            default -> CRAFT_UFO;
        };
        SoundEvent ev = resolve(pick, resolve(DNZ_G3_SPAWN, SoundEvents.BEACON_AMBIENT));
        playAmbient(level, x, y, z, ev, vol, 0.9f);
    }

    public static void playGlitch(Level level, double x, double y, double z, int variant, float vol) {
        ResourceLocation pick = switch (Math.floorMod(variant, 3)) {
            case 0 -> DNZ_GLITCH_IDLE_1;
            case 1 -> DNZ_GLITCH_IDLE_2;
            default -> DNZ_GLITCH;
        };
        SoundEvent ev = resolve(pick, SoundEvents.ENDERMAN_TELEPORT);
        playAmbient(level, x, y, z, ev, vol, 0.9f);
    }

    // --- Soviet ICBM Base & Nuclear Detonation Audio (audible from observation bunker!) ---

    public static void playToNearbyPlayers(ServerLevel sl, Vec3 origin, double maxDist,
                                           SoundEvent sound, float maxVol, float pitch) {
        for (ServerPlayer p : sl.players()) {
            double dist = p.position().distanceTo(origin);
            if (dist <= maxDist) {
                float vol = Math.max(0.28f, maxVol * (1.0f - (float) (dist / maxDist) * 0.65f));
                sl.playSound(null, p.getX(), p.getY(), p.getZ(), sound, SoundSource.MASTER, vol, pitch);
            }
        }
    }

    public static void playSovietSiren(ServerLevel sl, Vec3 origin, int step) {
        float pitch = (step % 2 == 0) ? 0.68f : 0.88f;
        playToNearbyPlayers(sl, origin, 190.0, SoundEvents.RAID_HORN.value(), 0.95f, pitch);
        playToNearbyPlayers(sl, origin, 160.0, SoundEvents.NOTE_BLOCK_PLING.value(), 0.75f, 1.35f + (step == 4 ? 0.35f : 0.0f));
    }

    public static void playMissileLiftoff(ServerLevel sl, Vec3 origin) {
        playToNearbyPlayers(sl, origin, 220.0, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.25f, 0.55f);
        playToNearbyPlayers(sl, origin, 220.0, SoundEvents.WARDEN_SONIC_BOOM, 1.15f, 0.62f);
        playToNearbyPlayers(sl, origin, 220.0, SoundEvents.BLAZE_SHOOT, 0.9f, 0.5f);
    }

    public static void playNukeDetonation(ServerLevel sl, Vec3 origin) {
        SoundEvent boom = resolve(VIT_EXPLODE, SoundEvents.GENERIC_EXPLODE);
        playToNearbyPlayers(sl, origin, 420.0, boom, 1.85f, 0.48f);
        playToNearbyPlayers(sl, origin, 420.0, SoundEvents.GENERIC_EXPLODE, 1.75f, 0.42f);
        playToNearbyPlayers(sl, origin, 420.0, SoundEvents.WITHER_SPAWN, 1.35f, 0.50f);
        playToNearbyPlayers(sl, origin, 420.0, SoundEvents.LIGHTNING_BOLT_THUNDER, 1.55f, 0.55f);
        playToNearbyPlayers(sl, origin, 420.0, SoundEvents.WARDEN_SONIC_BOOM, 1.25f, 0.52f);
    }

    public static void playNukeAftershock(ServerLevel sl, Vec3 origin) {
        playToNearbyPlayers(sl, origin, 420.0, SoundEvents.GENERIC_EXPLODE, 1.45f, 0.42f);
        playToNearbyPlayers(sl, origin, 420.0, SoundEvents.WARDEN_SONIC_BOOM, 1.35f, 0.50f);
        playToNearbyPlayers(sl, origin, 420.0, SoundEvents.LIGHTNING_BOLT_THUNDER, 1.30f, 0.55f);
    }
}
