package com.skibidicraft.gmanmorph.event;

import com.skibidicraft.gmanmorph.battle.BattleSetup;
import com.skibidicraft.gmanmorph.battle.TitanBattleManager;
import com.skibidicraft.gmanmorph.command.GManCommand;
import com.skibidicraft.gmanmorph.entity.AstroEntity;
import com.skibidicraft.gmanmorph.entity.BaseNpcEntity;
import com.skibidicraft.gmanmorph.invasion.InvasionManager;
import com.skibidicraft.gmanmorph.invasion.WorldSiegeManager;
import com.skibidicraft.gmanmorph.morph.*;
import com.skibidicraft.gmanmorph.nuke.NukeMissileManager;
import com.skibidicraft.gmanmorph.portal.CityPortalManager;
import com.skibidicraft.gmanmorph.portal.CityPortalSavedData;
import com.skibidicraft.gmanmorph.portal.LandmarkKind;
import com.skibidicraft.gmanmorph.portal.PlayerBaseManager;
import com.skibidicraft.gmanmorph.portal.SovietMissileBaseBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket;
import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket.EffectKind;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import java.util.*;

public class GManCommonEvents {
    private static final class DummyStats {
        final Deque<long[]> hits = new ArrayDeque<>(); // [timeMs, dmgBits]
        long lastHitMs = 0L;
    }

    private static final Map<UUID, DummyStats> DUMMY_DPS = new HashMap<>();

    private static final Set<String> SKIBIDI_NAMESPACES = Set.of(
            "skibidi_toilet_vit", "dnz_skibiditoiletmod", "skibidi_craft", "fun_mod", "gman_morph"
    );

    @SubscribeEvent
    public void onServerStarted(ServerStartedEvent event) {
        // Bases, portals & temples are built on-demand in spaced distant districts when the player teleports!
    }

    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            MorphManager.loadFromPersistent(sp);
            CityPortalManager.syncLocations(sp);
            WorldSiegeManager.syncTo(sp);
        }
    }

    @SubscribeEvent
    public void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            MorphManager.cleanupTransientEntities(sp, MorphManager.get(sp));
            MorphManager.saveToPersistent(sp);
            MorphManager.removeServer(sp.getUUID());
        }
    }

    @SubscribeEvent
    public void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            MorphManager.loadFromPersistent(sp);
        }
    }

    @SubscribeEvent
    public void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            MorphManager.loadFromPersistent(sp);
            CityPortalManager.syncLocations(sp);
            WorldSiegeManager.syncTo(sp);
        }
    }

    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        MorphManager.copyPersistentOnClone(event.getOriginal(), event.getEntity());
    }

    @SubscribeEvent
    public void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer viewer) {
            MorphManager.syncTo(target, viewer);
        }
    }

    @SubscribeEvent
    public void onServerStopped(ServerStoppedEvent event) {
        InvasionManager.clearAll();
        TitanBattleManager.clearAll();
        NukeMissileManager.clearAll();
        WorldSiegeManager.clearAll();
        PlayerBaseManager.clearAll();
        DUMMY_DPS.clear();
        MorphManager.clearServer();
    }

    @SubscribeEvent
    public void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.level instanceof ServerLevel sl) {
            InvasionManager.tickServerLevel(sl);
            TitanBattleManager.tickServerLevel(sl);
            NukeMissileManager.tickServerLevel(sl);
            WorldSiegeManager.tickServerLevel(sl);
            PlayerBaseManager.tickServerLevel(sl);
            if (sl.getGameTime() % 20 == 0 && !DUMMY_DPS.isEmpty()) {
                long now = System.currentTimeMillis();
                Iterator<Map.Entry<UUID, DummyStats>> it = DUMMY_DPS.entrySet().iterator();
                while (it.hasNext()) {
                    Map.Entry<UUID, DummyStats> entry = it.next();
                    Entity e = sl.getEntity(entry.getKey());
                    if (e == null || !e.isAlive()) {
                        it.remove();
                        continue;
                    }
                    if (e instanceof LivingEntity le && le.getTags().contains(TitanBattleManager.DUMMY_TAG)
                            && now - entry.getValue().lastHitMs > 5000L) {
                        le.setHealth(le.getMaxHealth());
                        le.setCustomName(Component.translatable("entity.gman_morph.dps_dummy",
                                (int) le.getMaxHealth(), (int) le.getMaxHealth()));
                        it.remove();
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide) return;
        if (event.getEntity() instanceof ServerPlayer sp && sp.isShiftKeyDown()
                && event.getTarget().getTags().contains(TitanBattleManager.DUMMY_TAG)) {
            DUMMY_DPS.remove(event.getTarget().getUUID());
            event.getTarget().discard();
            sp.displayClientMessage(Component.translatable("msg.gman_morph.dummy_removed"), true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide) return;
        if (event.getSource().getEntity() instanceof ServerPlayer sp && event.getEntity() != sp) {
            MorphState state = MorphManager.get(sp);
            if (state.isMorphed()) {
                long now = System.currentTimeMillis();
                if (now - state.lastKillMs <= 7000L) {
                    state.killStreak++;
                } else {
                    state.killStreak = 1;
                }
                state.lastKillMs = now;
                if (state.killStreak >= 2) {
                    String key = state.killStreak >= 10 ? "msg.gman_morph.combo_10"
                            : (state.killStreak >= 5 ? "msg.gman_morph.combo_5" : "msg.gman_morph.combo_2");
                    sp.displayClientMessage(Component.translatable(key, state.killStreak), true);
                    float pitch = Math.min(2.0f, 0.85f + state.killStreak * 0.1f);
                    sp.level().playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                            SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.9f, pitch);
                    if (sp.level() instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
                                event.getEntity().getX(), event.getEntity().getEyeY(), event.getEntity().getZ(),
                                10, 0.5, 0.5, 0.5, 0.2);
                    }
                    if (state.evolutionMode) {
                        EvolutionManager.grantEnergy(sp, Math.min(30, 5 * state.killStreak));
                    }
                }
                MorphManager.sync(sp);
            }
            EvolutionManager.onMobKilled(sp, event.getEntity());
        }
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        GManCommand.register(event.getDispatcher());
    }

    private static boolean isNaturalWildSpawn(MobSpawnType type) {
        return type == MobSpawnType.NATURAL
                || type == MobSpawnType.CHUNK_GENERATION
                || type == MobSpawnType.PATROL
                || type == MobSpawnType.REINFORCEMENT
                || type == MobSpawnType.STRUCTURE;
    }

    private static boolean shouldBlockWildSpawn(MinecraftServer srv, Entity entity, MobSpawnType type) {
        if (srv == null || entity == null || !isNaturalWildSpawn(type)) return false;
        if (entity instanceof BaseNpcEntity) return false;
        if (!CityPortalSavedData.get(srv.overworld()).disableWildSpawns) return false;
        ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
        return key != null && CityPortalManager.SKIBIDI_NAMESPACES.contains(key.getNamespace());
    }

    // A remote repair can finish before the old chunk's entities arrive from disk.
    @SubscribeEvent
    public void onResidentLoaded(net.minecraftforge.event.entity.EntityJoinLevelEvent event) {
        if (!event.loadedFromDisk() || !(event.getLevel() instanceof ServerLevel sl)
                || !(event.getEntity() instanceof Mob mob)) return;
        var tag = mob.getPersistentData();
        if (!tag.contains("gman_site")) return;
        var record = CityPortalSavedData.get(sl.getServer().overworld()).landmarks.get(tag.getString("gman_site"));
        if (record != null && record.pos.asLong() == tag.getLong("gman_site_pos")
                && record.resetGen > tag.getInt("gman_site_gen")) event.setCanceled(true);
    }

    @SubscribeEvent
    public void onMobPositionCheck(MobSpawnEvent.PositionCheck event) {
        if (shouldBlockWildSpawn(event.getLevel().getServer(), event.getEntity(), event.getSpawnType())) {
            event.setResult(Event.Result.DENY);
        }
    }

    @SubscribeEvent
    public void onMobFinalizeSpawn(MobSpawnEvent.FinalizeSpawn event) {
        if (shouldBlockWildSpawn(event.getLevel().getServer(), event.getEntity(), event.getSpawnType())) {
            event.setSpawnCancelled(true);
        }
    }

    @SubscribeEvent
    public void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide || event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getEntity() instanceof ServerPlayer sp) || !(event.getLevel() instanceof ServerLevel sl)) return;
        BlockPos pos = event.getPos();
        Block block = sl.getBlockState(pos).getBlock();
        if (block != Blocks.LEVER && block != Blocks.BELL && block != Blocks.JUKEBOX
                && block != Blocks.NOTE_BLOCK && block != Blocks.WATER_CAULDRON && block != Blocks.TRIPWIRE_HOOK
                && block != Blocks.STONE_BUTTON) {
            return;
        }

        long now = System.currentTimeMillis();
        if (now < sp.getPersistentData().getLong("gman_gizmo_cd_ms")) return;

        CityPortalSavedData data = CityPortalSavedData.get(sp.server.overworld());
        boolean inCity = sl.dimension().equals(CityPortalManager.LOST_CITY_DIM);
        boolean inOw = sl.dimension().equals(Level.OVERWORLD);
        if (!inCity && !inOw) return;

        // 0. Soviet ICBM Base physical red Launch Button & Silo Hatch Lever!
        if (block == Blocks.STONE_BUTTON || block == Blocks.LEVER) {
            CityPortalSavedData.LandmarkRecord sov = data.landmarks.get(LandmarkKind.SOVIET_SILO.id);
            if (sov != null && (sov.inCity ? inCity : inOw) && pos.distSqr(sov.pos) <= 16.0 * 16.0) {
                sp.getPersistentData().putLong("gman_gizmo_cd_ms", now + 1500L);
                if (block == Blocks.STONE_BUTTON) {
                    NukeMissileManager.launchFromSilo(sp, pos, NukeMissileManager.Warhead.TSAR_BOMBA, 115, 0, true);
                } else {
                    boolean open = SovietMissileBaseBuilder.toggleSiloHatch(sl, sov.pos);
                    sp.displayClientMessage(Component.translatable(
                            open ? "msg.gman_morph.silo_hatch_open" : "msg.gman_morph.silo_hatch_closed"), true);
                }
                return;
            }
        }

        // 1. Saint Skibidi Cathedral Altar Lever & Bell Flush Meme!
        if (block == Blocks.LEVER || block == Blocks.BELL) {
            CityPortalSavedData.LandmarkRecord cath = data.landmarks.get(LandmarkKind.SKIBIDI_CATHEDRAL.id);
            if (cath != null && (cath.inCity ? inCity : inOw) && pos.distSqr(cath.pos) <= 16.0 * 16.0) {
                sp.getPersistentData().putLong("gman_gizmo_cd_ms", now + 1500L);
                Vec3 c = Vec3.atCenterOf(pos);
                GManSounds.playFlush(sl, c.x, c.y, c.z, 1.35f);
                GManSounds.playHolyChoir(sl, c.x, c.y + 1.0, c.z, 1.25f);
                sl.playSound(null, c.x, c.y, c.z, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.5f, 0.9f);
                sl.sendParticles(ParticleTypes.SPLASH, c.x, c.y + 1.0, c.z, 28, 1.6, 0.9, 1.6, 0.25);
                sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, c.x, c.y + 1.6, c.z, 26, 2.2, 1.4, 2.2, 0.25);
                S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, c.add(0, 0.3, 0), 0.0f, 13.0f, 0xFFDD44, 26);
                BaseNpcEntity.triggerNearbyDance(sl, c, 20.0, 140);
                sp.displayClientMessage(Component.translatable("msg.gman_morph.cathedral_flush"), true);
                return;
            }
        }

        // 2. Speaker Base DJ Rave Deck!
        if (block == Blocks.JUKEBOX || block == Blocks.NOTE_BLOCK) {
            CityPortalSavedData.LandmarkRecord spk = data.landmarks.get(LandmarkKind.SPEAKER_BASE.id);
            if (spk != null && (spk.inCity ? inCity : inOw) && pos.distSqr(spk.pos) <= 15.0 * 15.0) {
                sp.getPersistentData().putLong("gman_gizmo_cd_ms", now + 1500L);
                Vec3 c = Vec3.atCenterOf(pos);
                GManSounds.playSpeakerBass(sl, c.x, c.y, c.z, sp.tickCount, 1.4f);
                S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, c.add(0, 0.3, 0), 0.0f, 15.0f, 0xFF3344, 24);
                sl.sendParticles(ParticleTypes.NOTE, c.x, c.y + 1.5, c.z, 32, 4.0, 1.8, 4.0, 1.0);
                BaseNpcEntity.triggerNearbyDance(sl, c, 22.0, 200);
                for (Player p : sl.getEntitiesOfClass(Player.class, AABB.ofSize(c, 24.0, 12.0, 24.0))) {
                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 240, 1));
                    p.addEffect(new MobEffectInstance(MobEffects.JUMP, 240, 1));
                }
                sp.displayClientMessage(Component.translatable("msg.gman_morph.speaker_rave"), true);
                return;
            }
        }

        // 3. Ep.1 Bathroom Sinks & Alpha Hills Secret Lab Boiling Acid Cauldron!
        if (block == Blocks.WATER_CAULDRON || block == Blocks.TRIPWIRE_HOOK) {
            CityPortalSavedData.LandmarkRecord bath = data.landmarks.get(LandmarkKind.EP1_BATHROOM.id);
            if (bath != null && (bath.inCity ? inCity : inOw) && pos.distSqr(bath.pos) <= 13.0 * 13.0) {
                sp.getPersistentData().putLong("gman_gizmo_cd_ms", now + 1000L);
                Vec3 c = Vec3.atCenterOf(pos);
                GManSounds.playFlush(sl, c.x, c.y, c.z, 0.75f);
                sl.sendParticles(ParticleTypes.SPLASH, c.x, c.y + 0.9, c.z, 18, 0.4, 0.4, 0.4, 0.15);
                sl.sendParticles(ParticleTypes.BUBBLE_POP, c.x, c.y + 0.9, c.z, 10, 0.35, 0.35, 0.35, 0.08);
                sp.displayClientMessage(Component.translatable("msg.gman_morph.bathroom_sink"), true);
                return;
            }
            if (block == Blocks.WATER_CAULDRON && data.alphaBase != null
                    && (data.alphaInCity ? inCity : inOw) && pos.distSqr(data.alphaBase) <= 24.0 * 24.0) {
                sp.getPersistentData().putLong("gman_gizmo_cd_ms", now + 1500L);
                Vec3 c = Vec3.atCenterOf(pos);
                GManSounds.playScientist(sl, c.x, c.y, c.z, 0.95f);
                sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, c.x, c.y + 1.0, c.z, 20, 0.5, 0.6, 0.5, 0.1);
                sl.sendParticles(ParticleTypes.BUBBLE_POP, c.x, c.y + 0.9, c.z, 14, 0.4, 0.4, 0.4, 0.1);
                sp.addEffect(new MobEffectInstance(MobEffects.JUMP, 240, 2));
                sp.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0));
                sp.displayClientMessage(Component.translatable("msg.gman_morph.alpha_acid_brew"), true);
            }
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer sp) {
            GManAbilities.tickPlayer(sp);
            if (sp.tickCount % 10 == 0) {
                tickBaseGizmos(sp);
            }
        }
    }

    private static void tickBaseGizmos(ServerPlayer sp) {
        if (!(sp.level() instanceof ServerLevel sl) || sp.server == null) return;
        boolean inCity = sl.dimension().equals(CityPortalManager.LOST_CITY_DIM);
        boolean inOw = sl.dimension().equals(Level.OVERWORLD);
        if (!inCity && !inOw) return;

        CityPortalSavedData data = CityPortalSavedData.get(sp.server.overworld());
        long now = System.currentTimeMillis();

        // 1. TV Base Purple Warp Pad (sneak on center pad to hop between Alpha Hills / Camera Base / Speaker Base!)
        CityPortalSavedData.LandmarkRecord tv = data.landmarks.get(LandmarkKind.TV_BASE.id);
        if (tv != null && (tv.inCity ? inCity : inOw) && sp.isShiftKeyDown()) {
            double dx = sp.getX() - (tv.pos.getX() + 0.5);
            double dz = sp.getZ() - (tv.pos.getZ() + 5.5);
            double dy = Math.abs(sp.getY() - (tv.pos.getY() + 1.0));
            if (dx * dx + dz * dz <= 3.6 * 3.6 && dy < 2.2) {
                Block below = sl.getBlockState(sp.blockPosition().below()).getBlock();
                if ((below == Blocks.SEA_LANTERN || below == Blocks.AMETHYST_BLOCK)
                        && now >= sp.getPersistentData().getLong("gman_warp_pad_cd_ms")) {
                    sp.getPersistentData().putLong("gman_warp_pad_cd_ms", now + 3500L);
                    int next = (sp.getPersistentData().getInt("gman_tv_pad_idx") + 1) % 3;
                    sp.getPersistentData().putInt("gman_tv_pad_idx", next);
                    GManSounds.playTvWarp(sl, sp.getX(), sp.getY() + 1.0, sp.getZ(), 1.2f);
                    S2CSpawnEffectPacket.send(sl, EffectKind.WARP_RING, sp.position().add(0, 1.2, 0), sp.getYRot(), 4.2f, 0xBB55FF, 20);
                    if (next == 0) {
                        CityPortalManager.teleportToAlphaHills(sp);
                        sp.displayClientMessage(Component.translatable("msg.gman_morph.tv_pad_warp",
                                Component.translatable("nav.gman_morph.alpha")), true);
                    } else if (next == 1) {
                        CityPortalManager.teleportToLandmark(sp, LandmarkKind.CAMERA_BASE);
                        sp.displayClientMessage(Component.translatable("msg.gman_morph.tv_pad_warp",
                                Component.translatable("landmark.gman_morph.camera.nav")), true);
                    } else {
                        CityPortalManager.teleportToLandmark(sp, LandmarkKind.SPEAKER_BASE);
                        sp.displayClientMessage(Component.translatable("msg.gman_morph.tv_pad_warp",
                                Component.translatable("landmark.gman_morph.speaker.nav")), true);
                    }
                    return;
                }
            }
        }

        // 2. Camera Base Titan Gantry Repair Bay (standing under the crane heals with electric sparks!)
        if (sp.tickCount % 30 == 0) {
            CityPortalSavedData.LandmarkRecord cam = data.landmarks.get(LandmarkKind.CAMERA_BASE.id);
            if (cam != null && (cam.inCity ? inCity : inOw)) {
                double dx = sp.getX() - (cam.pos.getX() + 0.5);
                double dz = sp.getZ() - (cam.pos.getZ() - 3.5);
                double dy = Math.abs(sp.getY() - (cam.pos.getY() + 1.0));
                if (dx * dx + dz * dz <= 6.2 * 6.2 && dy < 4.5) {
                    sp.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 70, 0, true, false));
                    sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, sp.getX(), sp.getY() + 1.2, sp.getZ(), 8, 0.7, 0.8, 0.7, 0.08);
                }
            }
        }

        // 3. Astro Citadel Orbital Core Anti-Gravity Lift!
        CityPortalSavedData.LandmarkRecord astro = data.landmarks.get(LandmarkKind.ASTRO_CITADEL.id);
        if (astro != null && (astro.inCity ? inCity : inOw)) {
            double dx = sp.getX() - (astro.pos.getX() + 0.5);
            double dz = sp.getZ() - (astro.pos.getZ() + 0.5);
            double dy = sp.getY() - astro.pos.getY();
            if (dx * dx + dz * dz <= 2.2 * 2.2 && dy >= 0.5 && dy <= 11.5) {
                Block below = sl.getBlockState(sp.blockPosition().below()).getBlock();
                if (below == Blocks.ORANGE_STAINED_GLASS || dy > 1.8) {
                    Vec3 dm = sp.getDeltaMovement();
                    sp.setDeltaMovement(dm.x * 0.85, 0.72, dm.z * 0.85);
                    sp.fallDistance = 0.0f;
                    sp.hurtMarked = true;
                    sl.sendParticles(ParticleTypes.FLAME, sp.getX(), sp.getY() + 0.2, sp.getZ(), 10, 0.5, 0.2, 0.5, 0.05);
                    if (now >= sp.getPersistentData().getLong("gman_astro_lift_cd_ms")) {
                        sp.getPersistentData().putLong("gman_astro_lift_cd_ms", now + 1400L);
                        GManSounds.playAstroHum(sl, sp.getX(), sp.getY(), sp.getZ(), 2, 0.8f);
                        S2CSpawnEffectPacket.send(sl, EffectKind.WARP_RING,
                                sp.position().add(0, 0.4, 0), sp.getYRot(), 3.2f, 0xFF8822, 16);
                    }
                }
            }
        }

        // 4. Alpha Hills Secret Lab boiling green acid cauldron bubbles
        if (sp.tickCount % 20 == 0 && data.alphaBase != null && (data.alphaInCity ? inCity : inOw)) {
            BlockPos labPos = data.alphaBase.offset(0, 9, -19);
            if (sp.blockPosition().distSqr(labPos) <= 14.0 * 14.0) {
                sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, labPos.getX() + 0.5, labPos.getY() + 0.9, labPos.getZ() + 0.5, 3, 0.25, 0.2, 0.25, 0.05);
                sl.sendParticles(ParticleTypes.BUBBLE_POP, labPos.getX() + 0.5, labPos.getY() + 0.8, labPos.getZ() + 0.5, 4, 0.22, 0.15, 0.22, 0.04);
            }
        }
    }

    @SubscribeEvent
    public void onEntitySize(EntityEvent.Size event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (player.level() == null) return;
        MorphState state = MorphManager.get(player);
        if (!state.isMorphed()) return;

        CharacterDef def = state.def();
        float w = def.hitboxWidth(state.sizeTier);
        float h = def.hitboxHeight(state.sizeTier);
        float eye = Math.min(h - 0.1f, h * def.eyeRatio);
        event.setNewSize(EntityDimensions.scalable(w, h));
        event.setNewEyeHeight(Math.max(0.5f, eye));
    }

    @SubscribeEvent
    public void onLivingAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (event.getSource().getEntity() instanceof Mob attacker
                && attacker.getTags().contains(WorldSiegeManager.SIEGE_TAG)) {
            if (WorldSiegeManager.shouldIgnorePlayer(attacker, player)) {
                event.setCanceled(true);
                return;
            }
            if (player.isCreative() && player.level() instanceof ServerLevel sl && !(attacker instanceof AstroEntity)) {
                sl.sendParticles(ParticleTypes.CRIT, player.getX(), player.getY() + player.getBbHeight() * 0.5,
                        player.getZ(), 10, 0.45, 0.45, 0.45, 0.15);
                sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.HOSTILE, 0.85f, 0.9f);
                Vec3 dir = player.position().subtract(attacker.position());
                double len = Math.hypot(dir.x, dir.z);
                if (len > 0.01) {
                    player.push((dir.x / len) * 0.75, 0.28, (dir.z / len) * 0.75);
                    player.hurtMarked = true;
                }
            }
        }
        MorphState state = MorphManager.get(player);
        CharacterDef def = state.def();
        if (!def.isMorphed() && state.shieldTicks <= 0) return;

        if (def.isMorphed() && event.getSource().is(DamageTypes.IN_WALL)) {
            event.setCanceled(true);
            return;
        }
        if (event.getSource().is(DamageTypes.FALL) && ((def.isMorphed() && def.canFly) || state.dashTicks > 0)) {
            event.setCanceled(true);
            return;
        }
        if (state.shieldTicks > 0 && event.getSource().getDirectEntity() instanceof Projectile proj) {
            if (proj.getOwner() != player) {
                Vec3 rev = proj.getDeltaMovement().scale(-1.25);
                proj.setDeltaMovement(rev);
                proj.setOwner(player);
                proj.hurtMarked = true;
                if (!player.level().isClientSide && state.shieldSoundTick <= 0) {
                    GManSounds.playShieldBlock(player);
                    state.shieldSoundTick = 4;
                }
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public void onLivingHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        // Live DPS Training Dummy meter & auto-respawn HP
        if (!victim.level().isClientSide && victim.getTags().contains(TitanBattleManager.DUMMY_TAG)) {
            float dmg = event.getAmount();
            long now = System.currentTimeMillis();
            DummyStats stats = DUMMY_DPS.computeIfAbsent(victim.getUUID(), k -> new DummyStats());
            stats.hits.addLast(new long[]{now, Float.floatToRawIntBits(dmg)});
            stats.lastHitMs = now;
            while (!stats.hits.isEmpty() && now - stats.hits.peekFirst()[0] > 3000L) {
                stats.hits.pollFirst();
            }
            double total3s = 0.0;
            for (long[] h : stats.hits) total3s += Float.intBitsToFloat((int) h[1]);
            double dps = total3s / 3.0;
            float newHp = victim.getHealth() - dmg;
            if (newHp <= 1.0f) {
                event.setAmount(0.0f);
                victim.setHealth(victim.getMaxHealth());
                stats.hits.clear();
                if (victim.level() instanceof ServerLevel sl) {
                    S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, victim.position().add(0, 0.4, 0), 0, 8.0f, 0xFFD93D, 18);
                }
                victim.level().playSound(null, victim.getX(), victim.getY(), victim.getZ(),
                        SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.9f, 1.3f);
                victim.setCustomName(Component.translatable("entity.gman_morph.dps_dummy_live",
                        (int) victim.getMaxHealth(), (int) victim.getMaxHealth(), Math.round(dps)));
                if (event.getSource().getEntity() instanceof ServerPlayer sp) {
                    sp.displayClientMessage(Component.translatable("msg.gman_morph.dummy_reset"), true);
                }
            } else {
                victim.setCustomName(Component.translatable("entity.gman_morph.dps_dummy_live",
                        (int) newHp, (int) victim.getMaxHealth(), Math.round(dps)));
                if (event.getSource().getEntity() instanceof ServerPlayer sp) {
                    sp.displayClientMessage(Component.translatable("msg.gman_morph.dummy_dps",
                            String.format(Locale.ROOT, "%.1f", dmg),
                            String.format(Locale.ROOT, "%.0f", dps)), true);
                }
            }
            return;
        }
        boolean infected = victim instanceof AstroEntity a && a.getKind() == com.skibidicraft.gmanmorph.entity.AstroKind.WATCHMAN
                || victim instanceof Player p && MorphManager.get(p).def().isWatchman();
        if (infected && !event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_RESISTANCE)) {
            event.setAmount(event.getAmount() * 0.55f);
        }
        if (!(victim instanceof Player player)) return;
        MorphState state = MorphManager.get(player);
        if (state.shieldTicks > 0) {
            CharacterDef def = state.def();
            float reduction = def.isMorphed() ? Math.max(0.55f, def.shieldReduction) : 0.75f;
            event.setAmount(event.getAmount() * (1.0f - reduction));
            if (!player.level().isClientSide && state.shieldSoundTick <= 0) {
                GManSounds.playShieldBlock(player);
                state.shieldSoundTick = 6;
            }
        }
    }

    @SubscribeEvent
    public void onBoardProjectileImpact(ProjectileImpactEvent event) {
        Projectile shot = event.getProjectile();
        if (shot.level().isClientSide) return;
        Entity owner = shot.getOwner();
        boolean fromBoard = owner != null && BattleSetup.isPiece(owner);
        if (BattleSetup.isBattleProjectile(shot) && (!fromBoard || !owner.isAlive() || BattleSetup.isWaiting(owner))) {
            shot.discard();
            event.setImpactResult(ProjectileImpactEvent.ImpactResult.STOP_AT_CURRENT_NO_DAMAGE);
            return;
        }
        if (!(event.getRayTraceResult() instanceof EntityHitResult hit)) return;
        Entity target = hit.getEntity();
        if (fromBoard ? !BattleSetup.areOpponents(owner, target) : BattleSetup.isPiece(target)) {
            event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
        }
    }

    @SubscribeEvent
    public void onExplosionDetonate(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel sl)) return;
        // Cancelling damage alone still lets a blast throw allies and spectators.
        LivingEntity source = event.getExplosion().getIndirectSourceEntity();
        if (source != null && BattleSetup.isPiece(source)) {
            event.getAffectedEntities().removeIf(target -> !BattleSetup.areOpponents(source, target));
            event.getAffectedBlocks().clear();
            return;
        }
        event.getAffectedEntities().removeIf(BattleSetup::isPiece);
        if (!WorldSiegeManager.hasActiveSiege(sl)) return;
        if (!WorldSiegeManager.isBreakWorldEnabled()) {
            event.getAffectedBlocks().clear();
            return;
        }
        Iterator<BlockPos> it = event.getAffectedBlocks().iterator();
        while (it.hasNext()) {
            BlockPos bp = it.next();
            if (WorldSiegeManager.isProtectedBaseBlock(sl, bp)) {
                it.remove();
            } else {
                WorldSiegeManager.recordSnapshotBlock(sl, bp);
            }
        }
    }

    @SubscribeEvent
    public void onChangeTarget(LivingChangeTargetEvent event) {
        if (event.getNewTarget() instanceof BaseNpcEntity) {
            event.setNewTarget(null);
            return;
        }
        if (event.getEntity() instanceof Mob attacker
                && WorldSiegeManager.shouldBlockTarget(attacker, event.getNewTarget())) {
            event.setNewTarget(null);
            return;
        }
        if (!(event.getNewTarget() instanceof Player player)) return;
        if (!(event.getEntity() instanceof Mob mob)) return;

        if (mob.getTags().contains(GManAbilities.ALLY_TAG)) {
            if (mob.getPersistentData().hasUUID("gman_owner")
                    && mob.getPersistentData().getUUID("gman_owner").equals(player.getUUID())) {
                event.setNewTarget(null);
                return;
            }
        }

        MorphState state = MorphManager.get(player);
        if (!state.isMorphed()) return;

        ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(mob.getType());
        if (key != null && SKIBIDI_NAMESPACES.contains(key.getNamespace())) {
            String path = key.getPath().toLowerCase();
            boolean isAlliance = (path.contains("camera") || path.contains("speaker") || path.contains("spiker")
                    || path.contains("tv") || path.contains("vantyz") || path.contains("plunger")
                    || path.contains("kolonka")) && !path.contains("infected");
            boolean isAstro = !isAlliance && path.contains("astro");
            boolean isSkibidi = !isAstro && !isAlliance;

            Faction.AllianceSide side = state.def().allianceSide;
            if ((side == Faction.AllianceSide.ASTRO && isAstro)
                    || (side == Faction.AllianceSide.ALLIANCE && isAlliance)
                    || (side == Faction.AllianceSide.SKIBIDI && isSkibidi)) {
                event.setNewTarget(null);
            }
        }
    }

    @SubscribeEvent
    public void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel().isClientSide()) return;
        if (!(event.getLevel() instanceof ServerLevel sl)) return;
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        if (event instanceof BlockEvent.EntityMultiPlaceEvent multi) {
            for (BlockSnapshot snap : multi.getReplacedBlockSnapshots()) {
                BlockPos bp = snap.getPos();
                PlayerBaseManager.onPlayerPlaceBlock(sl, sp, bp, sl.getBlockState(bp));
            }
        } else {
            PlayerBaseManager.onPlayerPlaceBlock(sl, sp, event.getPos(), event.getPlacedBlock());
        }
    }

    @SubscribeEvent
    public void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel().isClientSide()) return;
        if (!(event.getLevel() instanceof ServerLevel sl)) return;
        if (!(event.getPlayer() instanceof ServerPlayer sp)) return;
        PlayerBaseManager.onPlayerBreakBlock(sl, sp, event.getPos());
    }

    @SubscribeEvent
    public void onContainerClose(PlayerContainerEvent.Close event) {
        if (event.getEntity() instanceof ServerPlayer sp && sp.level() instanceof ServerLevel sl) {
            PlayerBaseManager.refreshNearbyBlockEntities(sl, sp.blockPosition(), 8);
        }
    }
}
