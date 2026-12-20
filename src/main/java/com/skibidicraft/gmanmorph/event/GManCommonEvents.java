package com.skibidicraft.gmanmorph.event;

import com.skibidicraft.gmanmorph.battle.TitanBattleManager;
import com.skibidicraft.gmanmorph.command.GManCommand;
import com.skibidicraft.gmanmorph.entity.BaseNpcEntity;
import com.skibidicraft.gmanmorph.invasion.InvasionManager;
import com.skibidicraft.gmanmorph.morph.*;
import com.skibidicraft.gmanmorph.portal.CityPortalManager;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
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
        CityPortalManager.ensureOverworldPortal(event.getServer().overworld(), null);
        CityPortalManager.ensureAlphaHillsBase(event.getServer().overworld(), null);
    }

    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            MorphManager.loadFromPersistent(sp);
            CityPortalManager.ensureOverworldPortal(sp.server.overworld(), sp);
            CityPortalManager.ensureAlphaHillsBase(sp.server.overworld(), sp);
            CityPortalManager.syncLocations(sp);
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
        DUMMY_DPS.clear();
        MorphManager.clearServer();
    }

    @SubscribeEvent
    public void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.level instanceof ServerLevel sl) {
            InvasionManager.tickServerLevel(sl);
            TitanBattleManager.tickServerLevel(sl);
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

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer sp) {
            GManAbilities.tickPlayer(sp);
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
    public void onChangeTarget(LivingChangeTargetEvent event) {
        if (event.getNewTarget() instanceof BaseNpcEntity) {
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
}
