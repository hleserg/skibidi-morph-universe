package com.skibidicraft.gmanmorph.morph;

import com.skibidicraft.gmanmorph.entity.GManEnergyOrbEntity;
import com.skibidicraft.gmanmorph.invasion.WorldSiegeManager;
import com.skibidicraft.gmanmorph.item.GManLaserCannonItem;
import com.skibidicraft.gmanmorph.item.SkillSlotItem;
import com.skibidicraft.gmanmorph.network.S2CScreenShakePacket;
import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket;
import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket.EffectKind;
import com.skibidicraft.gmanmorph.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

public final class GManAbilities {
    public static final String ALLY_TAG = "gman_ally";
    public static final double LASER_RANGE = 76.0;

    private static final ResourceLocation[] SKIBIDI_POOL = new ResourceLocation[]{
            new ResourceLocation("dnz_skibiditoiletmod", "skibidi_toilet"),
            new ResourceLocation("dnz_skibiditoiletmod", "medium_skibidi_toilet"),
            new ResourceLocation("dnz_skibiditoiletmod", "rocket_toilet"),
            new ResourceLocation("dnz_skibiditoiletmod", "big_skibidi_toilet"),
            new ResourceLocation("skibidi_toilet_vit", "flytoilet"),
            new ResourceLocation("skibidi_toilet_vit", "poliketoilet"),
            new ResourceLocation("skibidi_toilet_vit", "bigtoilet"),
            new ResourceLocation("skibidi_craft", "skibidi_toilet")
    };

    private static final ResourceLocation[] ASTRO_POOL = new ResourceLocation[]{
            new ResourceLocation("gman_morph", "astro_interceptor"),
            new ResourceLocation("gman_morph", "astro_obliterator"),
            new ResourceLocation("skibidi_craft", "astro_assailent_toilet"),
            new ResourceLocation("skibidi_toilet_vit", "astrotoilet"),
            new ResourceLocation("skibidi_toilet_vit", "astro_toilet_scorpio")
    };

    private static final ResourceLocation[] ALLIANCE_POOL = new ResourceLocation[]{
            new ResourceLocation("skibidi_toilet_vit", "cammeraman"),
            new ResourceLocation("skibidi_toilet_vit", "bigcameraman"),
            new ResourceLocation("skibidi_toilet_vit", "spikerman"),
            new ResourceLocation("skibidi_toilet_vit", "tvman"),
            new ResourceLocation("skibidi_toilet_vit", "stridercamera"),
            new ResourceLocation("dnz_skibiditoiletmod", "large_cameraman")
    };

    private GManAbilities() {}

    public static DustParticleOptions dust(int rgb, float scale) {
        float r = ((rgb >> 16) & 0xFF) / 255f;
        float g = ((rgb >> 8) & 0xFF) / 255f;
        float b = (rgb & 0xFF) / 255f;
        return new DustParticleOptions(new Vector3f(r, g, b), Math.max(0.8f, Math.min(4.0f, scale)));
    }

    public static Vec3 raycastTarget(LivingEntity entity, double range) {
        Vec3 eye = entity.getEyePosition(1.0f);
        Vec3 look = entity.getLookAngle();
        Vec3 end = eye.add(look.scale(range));

        BlockHitResult blockHit = entity.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity));
        Vec3 best = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : end;
        double bestDistSq = eye.distanceToSqr(best);

        AABB search = entity.getBoundingBox().expandTowards(look.scale(range)).inflate(1.6);
        EntityHitResult entHit = ProjectileUtil.getEntityHitResult(entity, eye, best, search,
                e -> !e.isSpectator() && e.isPickable() && e != entity && !e.getTags().contains(ALLY_TAG), bestDistSq);
        if (entHit != null) {
            return entHit.getLocation();
        }
        return best;
    }

    public static void breakSphere(ServerLevel sl, @Nullable ServerPlayer player, BlockPos center, int r, int maxDistSq) {
        boolean recordSiege = WorldSiegeManager.hasActiveSiege(sl);
        int launched = 0;
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (dx * dx + dy * dy + dz * dz > maxDistSq) continue;
                    BlockPos p = center.offset(dx, dy, dz);
                    BlockState bs = sl.getBlockState(p);
                    if (!bs.isAir() && bs.getFluidState().isEmpty() && bs.getDestroySpeed(sl, p) >= 0 && bs.getDestroySpeed(sl, p) < 50f) {
                        if (recordSiege) {
                            WorldSiegeManager.recordSnapshotBlock(sl, p);
                        }
                        if (launched < 4 && sl.random.nextInt(3) == 0) {
                            // Launch real flying burning debris block!
                            try {
                                FallingBlockEntity fb = FallingBlockEntity.fall(sl, p, bs);
                                fb.dropItem = false;
                                fb.setRemainingFireTicks(60);
                                double vx = (dx + (sl.random.nextDouble() - 0.5)) * 0.24;
                                double vy = 0.42 + sl.random.nextDouble() * 0.32;
                                double vz = (dz + (sl.random.nextDouble() - 0.5)) * 0.24;
                                fb.setDeltaMovement(vx, vy, vz);
                                fb.hurtMarked = true;
                                launched++;
                                continue;
                            } catch (Throwable ignored) {}
                        }
                        sl.destroyBlock(p, false, player);
                    }
                }
            }
        }
    }

    private static void notifyCooldown(ServerPlayer player, int ticks) {
        String sec = String.format("%.1f", ticks / 20.0);
        player.displayClientMessage(Component.translatable("msg.gman_morph.cooldown", sec), true);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.45f, 0.8f);
    }

    public static void tickPlayer(ServerPlayer player) {
        MorphState state = MorphManager.get(player);
        CharacterDef def = state.def();
        boolean wasActive = state.hasActiveTimer();
        boolean dirty = false;

        // Manage survival flight cleanly without interfering with Creative/Spectator
        if (!player.isCreative() && !player.isSpectator()) {
            boolean shouldFly = def.isMorphed() && def.canFly;
            if (shouldFly && !player.getAbilities().mayfly) {
                player.getAbilities().mayfly = true;
                player.onUpdateAbilities();
                state.wasGrantedFlight = true;
            } else if (!shouldFly && state.wasGrantedFlight) {
                player.getAbilities().mayfly = false;
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
                state.wasGrantedFlight = false;
            }
        }

        // Stop item-triggered hold if player stopped using the item
        if (state.holdSlot >= 0 && state.holdFromItem) {
            Item held = player.getUseItem().getItem();
            if (!player.isUsingItem() || !(held instanceof SkillSlotItem || held instanceof GManLaserCannonItem)) {
                state.holdSlot = -1;
                state.holdFromItem = false;
                dirty = true;
            }
        }
        // Auto-stop timed burst pulse triggered by tap/wheel on a hold skill
        if (state.holdPulseTicks > 0) {
            state.holdPulseTicks--;
            if (state.holdPulseTicks == 0 && !state.holdFromItem && state.holdSlot >= 0) {
                state.holdSlot = -1;
                dirty = true;
            }
        }

        // Decrement timers & cooldowns
        for (int i = 0; i < 4; i++) {
            if (state.slotCooldown[i] > 0) {
                state.slotCooldown[i]--;
                if (state.slotCooldown[i] == 0) dirty = true;
            }
        }
        if (state.meleeCooldown > 0) state.meleeCooldown--;
        if (state.shieldTicks > 0) { state.shieldTicks--; if (state.shieldTicks == 0) dirty = true; }
        if (state.rageTicks > 0) { state.rageTicks--; if (state.rageTicks == 0) dirty = true; }
        if (state.attackAnimTicks > 0) { state.attackAnimTicks--; if (state.attackAnimTicks == 0) dirty = true; }
        if (state.shieldSoundTick > 0) state.shieldSoundTick--;
        if (state.killStreak > 0 && System.currentTimeMillis() - state.lastKillMs > 7000L) {
            state.killStreak = 0;
            dirty = true;
        }

        ServerLevel sl = (ServerLevel) player.level();

        // Active continuous hold skill or ultimate core beam
        if (state.ultBeamTicks > 0 || state.holdSlot >= 0) {
            boolean isUlt = state.ultBeamTicks > 0;
            if (isUlt) {
                state.ultBeamTicks--;
                if (state.ultBeamTicks == 0) dirty = true;
            }
            SkillSpec sk = (!isUlt && def.isMorphed() && state.holdSlot >= 0) ? def.skill(state.holdSlot) : null;
            AbilityType activeType = isUlt ? AbilityType.CORE_GIGA_BEAM
                    : (sk != null ? sk.type : AbilityType.LASER_BEAM);

            if (player.tickCount % 2 == 0) {
                switch (activeType) {
                    case TV_SCREEN -> processTvScreenTick(player, sl, state, def, sk);
                    case VACUUM_PULL -> processVacuumTick(player, sl, state, def, sk);
                    case ACID_STREAM -> processLaserTick(player, sl, state, def, sk, false, true);
                    default -> processLaserTick(player, sl, state, def, sk, isUlt, false);
                }
            }
            if (state.holdSoundTick <= 0) {
                switch (activeType) {
                    case TV_SCREEN -> { GManSounds.playTvScreen(player); state.holdSoundTick = 18; }
                    case VACUUM_PULL -> { GManSounds.playVacuum(player); state.holdSoundTick = 14; }
                    default -> { GManSounds.playLaser(player, def, isUlt); state.holdSoundTick = 12; }
                }
            } else {
                state.holdSoundTick--;
            }
        } else {
            state.holdSoundTick = 0;
        }

        // Active dash / Astro warp
        if (state.dashTicks > 0) {
            state.dashTicks--;
            boolean isAstro = def.faction == Faction.ASTRO || def.id.equals("gman_5_0");
            float power = isAstro ? 3.2f : (def.id.contains("glitch") ? 3.5f : 2.4f);
            Vec3 look = player.getLookAngle().normalize();
            player.setDeltaMovement(look.scale(power * 0.65));
            player.hurtMarked = true;
            player.fallDistance = 0;

            float visH = def.isMorphed() ? def.visualHeight(state.sizeTier) : 1.8f;
            sl.sendParticles(dust(state.dashColor, 2.2f), player.getX(), player.getY() + visH * 0.4, player.getZ(), 12, 0.8, 0.8, 0.8, 0.05);
            sl.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + visH * 0.4, player.getZ(), 10, 0.7, 0.7, 0.7, 0.08);
            if (state.dashTicks % 3 == 0) {
                S2CSpawnEffectPacket.send(sl, EffectKind.WARP_RING,
                        new Vec3(player.getX(), player.getY() + visH * 0.42, player.getZ()),
                        player.getYRot(), Math.max(1.8f, visH * 0.45f), state.dashColor, 14);
            }

            double rad = Math.max(2.6, player.getBbWidth() * 1.25);
            List<LivingEntity> hits = sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(rad),
                    e -> e != player && !e.getTags().contains(ALLY_TAG));
            float dmg = Math.max(16.0f, def.meleeDamage) * def.damageMult(state.sizeTier);
            for (LivingEntity e : hits) {
                e.hurt(sl.damageSources().playerAttack(player), dmg);
                e.push(look.x * 1.8, 0.7, look.z * 1.8);
            }
            if (state.dashTicks == 0 || player.horizontalCollision) {
                S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING,
                        player.position().add(0, 0.15, 0), player.getYRot(), 9.0f, state.dashColor, 16);
                if (state.breakBlocks) {
                    sl.explode(player, player.getX(), player.getY() + 1.0, player.getZ(), 2.5f, false, Level.ExplosionInteraction.TNT);
                }
                if (isAstro || def.scaleClass == ScaleClass.TITAN) {
                    GManSounds.playExplode(sl, player.getX(), player.getY(), player.getZ());
                    sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, player.getX(), player.getY() + 1, player.getZ(), 1, 0, 0, 0, 0);
                }
                state.dashTicks = 0;
                dirty = true;
            }
        }

        // Passive traits + Titan footsteps & heavy landings!
        if (def.isMorphed()) {
            if (def.immuneBlindness) {
                player.removeEffect(MobEffects.BLINDNESS);
                player.removeEffect(MobEffects.DARKNESS);
                player.removeEffect(MobEffects.CONFUSION);
            }
            if (def.immuneFire && player.isOnFire()) {
                player.clearFire();
            }
            if (def.canFly && !player.onGround() && player.tickCount % 3 == 0) {
                sl.sendParticles(dust(def.accentColor, 1.5f), player.getX(), player.getY() + 0.3, player.getZ(), 2, 0.4, 0.1, 0.4, 0.02);
            }

            boolean isGiant = def.scaleClass == ScaleClass.TITAN || def.scaleClass == ScaleClass.COLOSSAL
                    || state.sizeTier == SizeTier.TITAN;
            if (isGiant) {
                boolean onGround = player.onGround();
                if (!onGround) {
                    state.peakFallDist = Math.max(state.peakFallDist, player.fallDistance);
                } else if (!state.wasOnGround && state.peakFallDist > 3.5f) {
                    // Heavy Titan Landing Impact!
                    float visH = def.visualHeight(state.sizeTier);
                    float rad = Math.min(18.0f, 6.0f + state.peakFallDist * 0.6f);
                    S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING,
                            player.position().add(0, 0.15, 0), player.getYRot(), rad, def.accentColor, 18);
                    S2CScreenShakePacket.send(sl, player.position(), 56.0f, Math.min(3.4f, 1.6f + state.peakFallDist * 0.12f), 12);
                    sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.IRON_GOLEM_STEP, SoundSource.PLAYERS, 1.6f, 0.4f);
                    sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, player.getX(), player.getY() + 0.2, player.getZ(), 24, visH * 0.25, 0.3, visH * 0.25, 0.06);
                    for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(rad * 0.65),
                            ent -> ent != player && !ent.getTags().contains(ALLY_TAG))) {
                        Vec3 push = e.position().subtract(player.position()).normalize().scale(1.1);
                        e.push(push.x, 0.55, push.z);
                    }
                    state.peakFallDist = 0.0f;
                } else {
                    state.peakFallDist = 0.0f;
                }
                state.wasOnGround = onGround;

                if (onGround) {
                    if (!Double.isNaN(state.lastStepX)) {
                        double d = Math.hypot(player.getX() - state.lastStepX, player.getZ() - state.lastStepZ);
                        if (d < 6.0) state.stepDistAccum += d;
                        if (state.stepDistAccum >= 2.8) {
                            state.stepDistAccum = 0.0;
                            sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                                    SoundEvents.IRON_GOLEM_STEP, SoundSource.PLAYERS, 0.95f, 0.46f);
                            sl.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.1, player.getZ(), 6, 0.9, 0.1, 0.9, 0.02);
                            S2CScreenShakePacket.send(sl, player.position(), 22.0f, 0.85f, 5);
                        }
                    }
                    state.lastStepX = player.getX();
                    state.lastStepZ = player.getZ();
                }
            }
        }

        // Signature Mechanic A: Astro Duchess Energy-Whip Lasso tick
        if (state.lassoTicks > 0) {
            state.lassoTicks--;
            Entity ent = sl.getEntity(state.lassoTargetId);
            if (!(ent instanceof LivingEntity target) || !target.isAlive() || !def.isMorphed()
                    || target.distanceToSqr(player) > 45.0 * 45.0) {
                state.lassoTargetId = -1;
                state.lassoTicks = 0;
                dirty = true;
            } else {
                float visH = def.visualHeight(state.sizeTier);
                Vec3 holdPos = player.getEyePosition(1.0f).add(player.getLookAngle().normalize().scale(Math.max(6.5, visH * 0.95)));
                Vec3 pull = holdPos.subtract(target.position()).scale(0.45);
                target.setDeltaMovement(pull);
                target.hurtMarked = true;
                target.fallDistance = 0;
                if (state.lassoTicks % 4 == 0) {
                    S2CSpawnEffectPacket.sendLine(sl, EffectKind.BEAM_WHIP,
                            player.getEyePosition(1.0f), target.getEyePosition(1.0f),
                            player.getYRot(), 0.9f, def.accentColor, 6);
                }
                if (state.lassoTicks == 0) {
                    Vec3 launch = player.getLookAngle().normalize().scale(2.8).add(0, 0.65, 0);
                    target.setDeltaMovement(launch);
                    target.hurtMarked = true;
                    target.hurt(sl.damageSources().indirectMagic(player, player), 30.0f * def.damageMult(state.sizeTier));
                    S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, target.position(), player.getYRot(), 7.0f, def.accentColor, 14);
                    S2CScreenShakePacket.send(sl, target.position(), 40.0f, 1.8f, 10);
                    state.lassoTargetId = -1;
                    dirty = true;
                }
            }
        }

        // Signature Mechanic B: Detainer / Astro-Hand Projectile Catch & Reflect field!
        if (state.deflectTicks > 0) {
            state.deflectTicks--;
            if (state.deflectTicks == 0) dirty = true;
            List<Projectile> incoming = sl.getEntitiesOfClass(Projectile.class, player.getBoundingBox().inflate(7.5),
                    p -> p.getOwner() != player && p.isAlive());
            for (Projectile proj : incoming) {
                Vec3 aim = player.getLookAngle().normalize().scale(1.85);
                proj.setDeltaMovement(aim);
                proj.setOwner(player);
                proj.hurtMarked = true;
                if (proj instanceof GManEnergyOrbEntity orb) {
                    orb.setOrbScale(Math.min(2.6f, orb.getOrbScale() * 1.35f));
                }
                S2CSpawnEffectPacket.send(sl, EffectKind.WARP_RING, proj.position(), player.getYRot(), 2.2f, 0xFFAA22, 10);
                GManSounds.playEmp(sl, proj.getX(), proj.getY(), proj.getZ());
                player.displayClientMessage(Component.translatable("msg.gman_morph.deflect"), true);
            }
        }

        // Signature Mechanic C: Titan TV Man Floating 3D Mini-TV Drone
        if (state.tvDroneTicks > 0 && state.tvDronePos != null) {
            state.tvDroneTicks--;
            if (state.tvDroneTicks % 10 == 0) {
                float droneYaw = (player.tickCount * 15.0f) % 360.0f;
                S2CSpawnEffectPacket.send(sl, EffectKind.TV_DRONE, state.tvDronePos,
                        droneYaw, 1.35f, state.tvDroneColor, 12);
                S2CSpawnEffectPacket.send(sl, EffectKind.TV_CONE, state.tvDronePos,
                        droneYaw, 12.0f, state.tvDroneColor, 10);
                List<LivingEntity> mobs = sl.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(state.tvDronePos, 20, 14, 20),
                        e -> e != player && !e.getTags().contains(ALLY_TAG));
                for (LivingEntity e : mobs) {
                    e.hurt(sl.damageSources().indirectMagic(player, player), 10.0f * def.damageMult(state.sizeTier));
                    e.setSecondsOnFire(4);
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 1));
                }
            }
            if (state.tvDroneTicks == 0) {
                state.tvDronePos = null;
                dirty = true;
            }
        }

        // Signature Mechanic D: G-Man Hologram Decoy taunt & expiry burst
        if (state.decoyTicks > 0 && state.decoyUuid != null) {
            state.decoyTicks--;
            Entity dec = sl.getEntity(state.decoyUuid);
            if (dec == null || !dec.isAlive()) {
                state.decoyTicks = 0;
                state.decoyUuid = null;
            } else {
                if (state.decoyTicks % 12 == 0) {
                    S2CSpawnEffectPacket.send(sl, EffectKind.HOLO_BEACON, dec.position().add(0, 0.2, 0),
                            (player.tickCount * 12.0f) % 360.0f, 1.35f, 0xFFD93D, 14);
                }
                if (state.decoyTicks % 10 == 0) {
                    sl.sendParticles(dust(0xFFE055, 2.2f), dec.getX(), dec.getY() + 1.4, dec.getZ(), 10, 0.5, 1.0, 0.5, 0.05);
                    if (dec instanceof LivingEntity decLiving) {
                        for (Mob m : sl.getEntitiesOfClass(Mob.class, dec.getBoundingBox().inflate(24.0),
                                mob -> !mob.getTags().contains(ALLY_TAG)
                                        && !(mob instanceof com.skibidicraft.gmanmorph.entity.BaseNpcEntity)
                                        && !mob.getTags().contains("gman_dps_dummy")
                                        && !mob.getTags().contains("gman_holo_decoy"))) {
                            m.setTarget(decLiving);
                        }
                    }
                }
                if (state.decoyTicks == 0) {
                    S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, dec.position().add(0, 0.5, 0), 0, 9.0f, 0xFFD93D, 16);
                    GManSounds.playEmp(sl, dec.getX(), dec.getY(), dec.getZ());
                    dec.discard();
                    state.decoyUuid = null;
                }
            }
        }

        // Periodic sync while any timer is active
        if (dirty) {
            state.syncTick = 0;
            MorphManager.sync(player);
        } else if (wasActive) {
            state.syncTick++;
            if (state.syncTick >= 4) {
                state.syncTick = 0;
                MorphManager.sync(player);
            }
        }
    }

    private static void processLaserTick(ServerPlayer player, ServerLevel sl, MorphState state,
                                         CharacterDef def, @Nullable SkillSpec sk, boolean isUlt, boolean isAcid) {
        Vec3 eye = player.getEyePosition(1.0f);
        double range = isUlt ? 95.0 : LASER_RANGE;
        Vec3 hit = raycastTarget(player, range);
        float pwr = sk != null ? sk.powerMult : 1.0f;
        // Core beams have no hold skill. Read the infected core's multiplier from slot four.
        float corePower = isUlt && def.isWatchman() ? def.skill(3).powerMult : 1.0f;
        float dmg = (isUlt ? 18.0f * corePower : 8.5f * pwr) * def.damageMult(state.sizeTier);
        if (state.rageTicks > 0) dmg *= 1.45f;
        double hitRadius = isUlt ? (def.isWatchman() ? 5.5 : 3.4) : 1.9;
        int col = state.activeBeamColor();

        List<LivingEntity> targets = sl.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(hit, hitRadius * 2, hitRadius * 2, hitRadius * 2),
                e -> e != player && !e.getTags().contains(ALLY_TAG));
        for (LivingEntity e : targets) {
            e.invulnerableTime = Math.min(e.invulnerableTime, 2);
            e.hurt(sl.damageSources().indirectMagic(player, player), dmg);
            if (isAcid) {
                e.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 1));
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
            } else {
                e.setSecondsOnFire(isUlt ? 5 : 2);
            }
            Vec3 push = hit.subtract(eye).normalize().scale(isUlt ? 0.55 : 0.22);
            e.push(push.x, 0.15, push.z);
        }

        sl.sendParticles(dust(col, isUlt ? 2.8f : 2.0f), hit.x, hit.y, hit.z, isUlt ? 14 : 6, 0.4, 0.4, 0.4, 0.05);
        sl.sendParticles(isAcid ? ParticleTypes.SNEEZE : ParticleTypes.FLAME, hit.x, hit.y, hit.z, isUlt ? 12 : 4, 0.35, 0.35, 0.35, 0.06);
        if (isUlt && player.tickCount % 6 == 0) {
            sl.sendParticles(ParticleTypes.EXPLOSION, hit.x, hit.y, hit.z, 1, 0.4, 0.4, 0.4, 0);
        }

        if (state.breakBlocks) {
            Vec3 dir = hit.subtract(eye);
            if (dir.lengthSqr() > 0.001) {
                dir = dir.normalize();
                BlockPos center = BlockPos.containing(hit.add(dir.scale(0.18)));
                if (isUlt) {
                    int r = (state.sizeTier == SizeTier.TITAN || def.scaleClass == ScaleClass.COLOSSAL) ? 3 : 2;
                    breakSphere(sl, player, center, r, r == 3 ? 10 : 5);
                    if (player.tickCount % 6 == 0) {
                        sl.explode(player, hit.x, hit.y, hit.z, 3.2f, true, Level.ExplosionInteraction.TNT);
                    }
                } else {
                    int r = (state.sizeTier == SizeTier.TITAN) ? 2 : 1;
                    breakSphere(sl, player, center, r, r == 2 ? 5 : 2);
                    sl.sendParticles(ParticleTypes.LAVA, hit.x, hit.y, hit.z, 5, 0.3, 0.3, 0.3, 0.08);
                    if (player.tickCount % 4 == 0) {
                        sl.sendParticles(ParticleTypes.EXPLOSION, hit.x, hit.y, hit.z, 1, 0.25, 0.25, 0.25, 0);
                    }
                }
            }
        }
    }

    private static void processTvScreenTick(ServerPlayer player, ServerLevel sl, MorphState state,
                                            CharacterDef def, @Nullable SkillSpec sk) {
        int col = def.isTvScreenMode() ? state.activeTvScreenColor() : (sk != null ? sk.colorRgb : 0xFF2233);
        float pwr = sk != null ? sk.powerMult : 1.3f;
        Vec3 eye = player.getEyePosition(1.0f);
        Vec3 look = player.getLookAngle().normalize();
        double range = (def.isWatchman() ? 32.0 : 18.0) + def.visualHeight(state.sizeTier) * 1.4;

        if (player.tickCount % 6 == 0) {
            S2CSpawnEffectPacket.send(sl, EffectKind.TV_CONE, eye.add(look.scale(1.2)),
                    player.getYRot(), (float) Math.min(20.0, range * 0.65), col, 8);
        }

        List<LivingEntity> list = sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(range),
                e -> e != player && !e.getTags().contains(ALLY_TAG));
        int mode = def.isTvScreenMode() ? (state.modeIndex % 3) : 0;
        for (LivingEntity e : list) {
            Vec3 to = e.getEyePosition().subtract(eye);
            double dist = to.length();
            if (dist > range || dist < 0.2) continue;
            if (to.normalize().dot(look) < 0.55) continue; // ~56 deg front cone
            e.hurt(sl.damageSources().indirectMagic(player, player), 7.0f * pwr * def.damageMult(state.sizeTier));
            if (mode == 0) { // RED: burn & wither
                if (def.isWatchman()) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 35, 4));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 2));
                }
                e.setSecondsOnFire(4);
                e.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 1));
                e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
            } else if (mode == 1) { // PURPLE: hypnosis slow + pull
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 4));
                e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 1));
                Vec3 pull = eye.subtract(e.position()).normalize().scale(0.35);
                e.push(pull.x, 0.1, pull.z);
            } else { // ORANGE: intense inferno
                e.setSecondsOnFire(8);
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 1));
            }
            sl.sendParticles(dust(col, 2.0f), e.getX(), e.getEyeY(), e.getZ(), 4, 0.4, 0.4, 0.4, 0.05);
        }
    }

    private static void processVacuumTick(ServerPlayer player, ServerLevel sl, MorphState state,
                                          CharacterDef def, @Nullable SkillSpec sk) {
        Vec3 mouth = player.getEyePosition(1.0f).add(player.getLookAngle().scale(1.5));
        double range = 18.0;
        List<LivingEntity> list = sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(range),
                e -> e != player && !e.getTags().contains(ALLY_TAG));
        for (LivingEntity e : list) {
            Vec3 toMouth = mouth.subtract(e.position());
            double dist = toMouth.length();
            if (dist < 0.1) continue;
            Vec3 pull = toMouth.normalize().scale(0.65);
            e.push(pull.x, pull.y + 0.12, pull.z);
            e.hurtMarked = true;
            if (dist < 4.5) {
                e.hurt(sl.damageSources().playerAttack(player), 9.0f * def.damageMult(state.sizeTier));
            }
        }
        sl.sendParticles(ParticleTypes.CLOUD, mouth.x, mouth.y, mouth.z, 6, 1.4, 1.0, 1.4, 0.04);
    }

    public static void setHoldSlot(ServerPlayer player, int slot, boolean active, boolean fromItem) {
        MorphState state = MorphManager.get(player);
        if (slot < 0 || slot > 3) slot = 0;
        if (active) {
            if (!state.isMorphed() && !fromItem) return;
            state.holdSlot = slot;
            state.holdFromItem = fromItem;
            state.holdPulseTicks = 0;
            MorphManager.sync(player);
        } else {
            if (state.holdSlot >= 0 && state.holdPulseTicks <= 0) {
                state.holdSlot = -1;
                state.holdFromItem = false;
                MorphManager.sync(player);
            }
        }
    }

    public static void triggerMelee(ServerPlayer player) {
        MorphState state = MorphManager.get(player);
        if (!state.isMorphed() || state.meleeCooldown > 0) return;
        CharacterDef def = state.def();
        ServerLevel sl = (ServerLevel) player.level();

        state.meleeCooldown = 12;
        state.attackAnimTicks = 12;
        float visH = def.visualHeight(state.sizeTier);
        double reach = Math.max(4.5, visH * 0.95);
        Vec3 look = player.getLookAngle().normalize();
        Vec3 center = player.getEyePosition(1.0f).add(look.scale(reach * 0.55));
        float dmg = def.meleeDamage * def.damageMult(state.sizeTier);
        if (state.rageTicks > 0) dmg *= 1.4f;

        List<LivingEntity> hits = sl.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(center, reach, reach, reach),
                e -> e != player && !e.getTags().contains(ALLY_TAG));
        for (LivingEntity e : hits) {
            e.hurt(sl.damageSources().playerAttack(player), dmg);
            e.push(look.x * 1.4, 0.55, look.z * 1.4);
        }

        S2CSpawnEffectPacket.send(sl, EffectKind.SLASH_ARC, center, player.getYRot(),
                Math.max(2.2f, visH * 0.55f), def.accentColor, 8);
        GManSounds.playSlash(player);
        MorphManager.sync(player);
    }

    public static void triggerSlot(ServerPlayer player, int slot) {
        MorphState state = MorphManager.get(player);
        if (slot < 0 || slot > 3) return;
        CharacterDef def = state.def();
        if (!def.isMorphed()) {
            // Allow legacy weapon calls as human
            return;
        }
        SkillSpec sk = def.skill(slot);
        if (sk == null) return;
        if (sk.hold) {
            // Crisp 1-second timed burst pulse when tapped or selected from wheel (never sticks!)
            state.holdSlot = slot;
            state.holdFromItem = false;
            state.holdPulseTicks = 20;
            player.displayClientMessage(Component.translatable("msg.gman_morph.skill_used", sk.displayName()), true);
            MorphManager.sync(player);
            return;
        }
        if (state.slotCooldown[slot] > 0) {
            notifyCooldown(player, state.slotCooldown[slot]);
            return;
        }

        ServerLevel sl = (ServerLevel) player.level();
        float dmgMult = def.damageMult(state.sizeTier) * sk.powerMult;
        float visH = def.visualHeight(state.sizeTier);
        state.attackAnimTicks = 16;

        switch (sk.type) {
            case ENERGY_ORB -> {
                OrbType orb = resolveOrb(state, sk);
                spawnOrb(player, orb, dmgMult, 0.0f);
                GManSounds.playStun(sl, player.getX(), player.getEyeY(), player.getZ());
            }
            case TRIPLE_ORB -> {
                OrbType orb = resolveOrb(state, sk);
                spawnOrb(player, orb, dmgMult, 0.0f);
                spawnOrb(player, sk.orbOverride != null ? sk.orbOverride : OrbType.YELLOW, dmgMult * 0.85f, -0.15f);
                spawnOrb(player, sk.orbOverride != null ? sk.orbOverride : OrbType.PURPLE, dmgMult * 0.85f, 0.15f);
                GManSounds.playStun(sl, player.getX(), player.getEyeY(), player.getZ());
            }
            case EMP_CANNON -> {
                OrbType orb = sk.orbOverride != null ? sk.orbOverride : OrbType.CRIMSON;
                spawnOrb(player, orb, dmgMult * 1.45f, 0.0f);
                S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING,
                        player.getEyePosition().add(player.getLookAngle().scale(2.0)), player.getYRot(), 6.0f, sk.colorRgb, 12);
                GManSounds.playExplode(sl, player.getX(), player.getEyeY(), player.getZ());
            }
            case BAZOOKA_VOLLEY -> Bastion.fire(sl, player, player.getYRot(), visH,
                    raycastTarget(player, 90), dmgMult, state.breakBlocks);
            case ROCKET_VOLLEY -> {
                OrbType orb = sk.orbOverride != null ? sk.orbOverride : OrbType.YELLOW;
                for (int i = -1; i <= 1; i++) {
                    spawnOrb(player, orb, dmgMult * 0.95f, i * 0.12f);
                }
                GManSounds.playExplode(sl, player.getX(), player.getEyeY(), player.getZ());
            }
            case ENERGY_WHIP -> {
                // Enable Astro Claw projectile catch field for Detainer / Astro-Hand / Scorpio
                if (def.id.contains("detainer") || def.id.contains("astro_hand")
                        || def.id.contains("titan_cameraman_astro") || def.id.contains("scorpio")) {
                    state.deflectTicks = 55;
                }
                // Astro Duchess / Titan Duchess: real interactive Energy-Whip Lasso & Throw!
                if (def.id.contains("duchess")) {
                    if (state.lassoTicks > 0 && state.lassoTargetId >= 0) {
                        Entity prev = sl.getEntity(state.lassoTargetId);
                        if (prev instanceof LivingEntity lt && lt.isAlive()) {
                            Vec3 launch = player.getLookAngle().normalize().scale(3.0).add(0, 0.72, 0);
                            lt.setDeltaMovement(launch);
                            lt.hurtMarked = true;
                            lt.hurt(sl.damageSources().indirectMagic(player, player), 34.0f * dmgMult);
                            S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, lt.position(), player.getYRot(), 8.0f, sk.colorRgb, 16);
                            S2CScreenShakePacket.send(sl, lt.position(), 45.0f, 2.2f, 10);
                            GManSounds.playExplode(sl, lt.getX(), lt.getY(), lt.getZ());
                            player.displayClientMessage(Component.translatable("msg.gman_morph.lasso_throw"), true);
                        }
                        state.lassoTargetId = -1;
                        state.lassoTicks = 0;
                        break;
                    }
                    Vec3 hit = raycastTarget(player, 34.0);
                    List<LivingEntity> found = sl.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(hit, 7.5, 7.5, 7.5),
                            e -> e != player && !e.getTags().contains(ALLY_TAG));
                    if (!found.isEmpty()) {
                        LivingEntity grab = found.get(0);
                        state.lassoTargetId = grab.getId();
                        state.lassoTicks = 55;
                        S2CSpawnEffectPacket.sendLine(sl, EffectKind.BEAM_WHIP, player.getEyePosition(1.0f), grab.getEyePosition(1.0f),
                                player.getYRot(), 1.3f, sk.colorRgb, 14);
                        GManSounds.playEmp(sl, grab.getX(), grab.getY(), grab.getZ());
                        player.displayClientMessage(Component.translatable("msg.gman_morph.lasso_grab"), true);
                        break;
                    }
                }
                Vec3 start = player.getEyePosition(1.0f).add(player.getLookAngle().scale(1.2));
                Vec3 hit = raycastTarget(player, 34.0);
                S2CSpawnEffectPacket.sendLine(sl, EffectKind.BEAM_WHIP, start, hit, player.getYRot(), 1.2f, sk.colorRgb, 14);
                S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, hit, player.getYRot(), 6.0f, sk.colorRgb, 14);
                List<LivingEntity> hits = sl.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(hit, 7.0, 7.0, 7.0),
                        e -> e != player && !e.getTags().contains(ALLY_TAG));
                for (LivingEntity e : hits) {
                    e.hurt(sl.damageSources().indirectMagic(player, player), 26.0f * dmgMult);
                    e.setSecondsOnFire(5);
                    Vec3 yank = player.getEyePosition().subtract(e.position()).normalize().scale(1.2);
                    e.push(yank.x, 0.85, yank.z);
                }
                if (state.breakBlocks) {
                    breakSphere(sl, player, BlockPos.containing(hit), 1, 2);
                }
                GManSounds.playEmp(sl, hit.x, hit.y, hit.z);
            }
            case SONIC_WAVE -> {
                double rad = 11.0 + visH * 0.8;
                List<LivingEntity> list = sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(rad),
                        e -> e != player && !e.getTags().contains(ALLY_TAG));
                for (LivingEntity e : list) {
                    e.hurt(sl.damageSources().sonicBoom(player), 22.0f * dmgMult);
                    Vec3 push = e.position().subtract(player.position()).normalize().scale(2.0);
                    e.push(push.x, 0.8, push.z);
                }
                S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING,
                        player.position().add(0, 0.3, 0), player.getYRot(), (float) rad, sk.colorRgb, 18);
                sl.sendParticles(ParticleTypes.SONIC_BOOM, player.getX(), player.getEyeY(), player.getZ(), 3, 1.5, 1.0, 1.5, 0);
                GManSounds.playSonic(player);
            }
            case MELEE_SLAM -> {
                double rad = Math.max(7.0, visH * 1.15);
                Vec3 center = player.position().add(player.getLookAngle().scale(Math.max(2.5, visH * 0.5)));
                List<LivingEntity> list = sl.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(center, rad * 2, rad * 1.5, rad * 2),
                        e -> e != player && !e.getTags().contains(ALLY_TAG));
                for (LivingEntity e : list) {
                    e.hurt(sl.damageSources().explosion(player, player), 32.0f * dmgMult);
                    Vec3 push = e.position().subtract(center).normalize().scale(2.0);
                    e.push(push.x, 0.95, push.z);
                }
                S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, center.add(0, 0.2, 0), player.getYRot(), (float) rad, sk.colorRgb, 18);
                S2CSpawnEffectPacket.send(sl, EffectKind.SLASH_ARC, center.add(0, visH * 0.4, 0), player.getYRot(), (float) (rad * 0.65), sk.colorRgb, 10);
                S2CScreenShakePacket.send(sl, center, 48.0f, 2.1f, 10);
                if (state.breakBlocks) {
                    sl.explode(player, center.x, center.y + 0.5, center.z, 3.0f, false, Level.ExplosionInteraction.TNT);
                }
                GManSounds.playExplode(sl, center.x, center.y, center.z);
            }
            case BLADE_SLASH -> {
                double rad = Math.max(6.0, visH * 1.1);
                Vec3 look = player.getLookAngle().normalize();
                Vec3 center = player.getEyePosition().add(look.scale(rad * 0.55));
                List<LivingEntity> list = sl.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(center, rad * 1.6, rad * 1.3, rad * 1.6),
                        e -> e != player && !e.getTags().contains(ALLY_TAG));
                for (LivingEntity e : list) {
                    e.hurt(sl.damageSources().playerAttack(player), 28.0f * dmgMult);
                    e.setSecondsOnFire(3);
                    e.push(look.x * 1.6, 0.55, look.z * 1.6);
                }
                S2CSpawnEffectPacket.send(sl, EffectKind.SLASH_ARC, center, player.getYRot(), (float) (rad * 0.75), sk.colorRgb, 10);
                if (def.id.contains("titan_tv")) {
                    state.tvDronePos = center.add(0, 3.5, 0);
                    state.tvDroneTicks = 80;
                    state.tvDroneColor = state.activeTvScreenColor();
                    player.displayClientMessage(Component.translatable("msg.gman_morph.drone"), true);
                }
                if (state.breakBlocks) {
                    breakSphere(sl, player, BlockPos.containing(center), 1, 2);
                }
                GManSounds.playSlash(player);
            }
            case TELEPORT -> {
                // Titan TV Man signature: black-smoke backstab teleport right behind aimed enemy!
                if (def.id.contains("tv")) {
                    Vec3 aimHit = raycastTarget(player, 42.0);
                    List<LivingEntity> nearAim = sl.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(aimHit, 6.0, 6.0, 6.0),
                            e -> e != player && !e.getTags().contains(ALLY_TAG));
                    if (!nearAim.isEmpty()) {
                        LivingEntity foe = nearAim.get(0);
                        Vec3 foeFwd = foe.getLookAngle();
                        Vec3 behind = foe.position().subtract(new Vec3(foeFwd.x, 0, foeFwd.z).normalize().scale(3.5));
                        double safeY = findSafeGroundY(sl, behind.x, foe.getY(), behind.z);
                        sl.sendParticles(ParticleTypes.LARGE_SMOKE, player.getX(), player.getY() + visH * 0.4, player.getZ(), 45, 1.4, 1.8, 1.4, 0.08);
                        player.teleportTo(sl, behind.x, safeY, behind.z, foe.getYRot(), 0.0f);
                        player.fallDistance = 0;
                        foe.hurt(sl.damageSources().playerAttack(player), 32.0f * dmgMult);
                        foe.setSecondsOnFire(4);
                        S2CSpawnEffectPacket.send(sl, EffectKind.SLASH_ARC, foe.getEyePosition(), player.getYRot(), 5.5f, sk.colorRgb, 12);
                        S2CScreenShakePacket.send(sl, foe.position(), 36.0f, 1.9f, 9);
                        sl.sendParticles(ParticleTypes.LARGE_SMOKE, behind.x, safeY + visH * 0.4, behind.z, 45, 1.4, 1.8, 1.4, 0.08);
                        GManSounds.playTeleport(player);
                        GManSounds.playSlash(player);
                        player.displayClientMessage(Component.translatable("msg.gman_morph.backstab"), true);
                        break;
                    }
                }
                Vec3 hit = raycastTarget(player, 36.0);
                Vec3 back = player.getLookAngle().scale(-1.2);
                Vec3 dst = hit.add(back);
                double safeY = findSafeGroundY(sl, dst.x, dst.y, dst.z);
                sl.sendParticles(ParticleTypes.LARGE_SMOKE, player.getX(), player.getY() + visH * 0.4, player.getZ(), 40, 1.2, 1.6, 1.2, 0.08);
                S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, player.position().add(0, 0.3, 0), player.getYRot(), 5.0f, sk.colorRgb, 14);
                player.teleportTo(sl, dst.x, safeY, dst.z, player.getYRot(), player.getXRot());
                player.fallDistance = 0;
                sl.sendParticles(ParticleTypes.LARGE_SMOKE, dst.x, safeY + visH * 0.4, dst.z, 45, 1.2, 1.6, 1.2, 0.08);
                S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, new Vec3(dst.x, safeY + 0.3, dst.z), player.getYRot(), 6.0f, sk.colorRgb, 14);
                GManSounds.playTeleport(player);
            }
            case HOLO_SHIELD -> {
                player.removeEffect(MobEffects.BLINDNESS);
                player.removeEffect(MobEffects.POISON);
                player.removeEffect(MobEffects.WITHER);
                player.removeEffect(MobEffects.WEAKNESS);
                player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                state.shieldMaxTicks = 110;
                state.shieldTicks = 110;
                state.shieldColor = sk.colorRgb;
                if (def.id.contains("detainer") || def.id.contains("astro_hand") || def.id.contains("titan_cameraman_astro")) {
                    state.deflectTicks = 60;
                }
                if (def.id.startsWith("gman_4") || def.id.startsWith("gman_5")) {
                    spawnGManDecoy(player, sl, state);
                }
                S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING,
                        player.position().add(0, 0.25, 0), player.getYRot(), Math.max(3.5f, visH * 0.9f), sk.colorRgb, 14);
                GManSounds.playShield(player);
            }
            case ASTRO_WARP -> {
                state.dashTicks = 18;
                state.dashColor = sk.colorRgb;
                state.shieldMaxTicks = 60;
                state.shieldTicks = Math.max(state.shieldTicks, 60);
                state.shieldColor = sk.colorRgb;
                if (def.id.contains("detainer") || def.id.contains("astro_hand")
                        || def.id.contains("titan_cameraman_astro") || def.id.contains("scorpio")) {
                    state.deflectTicks = 50;
                }
                GManSounds.playDash(player, true);
            }
            case RAM_DASH -> {
                state.dashTicks = 16;
                state.dashColor = sk.colorRgb;
                GManSounds.playDash(player, false);
            }
            case RAGE_BUFF -> {
                state.rageTicks = 180;
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 180, 1));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 180, 2));
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 180, 1));
                double rad = 12.0;
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(rad),
                        ent -> ent != player && !ent.getTags().contains(ALLY_TAG))) {
                    e.hurt(sl.damageSources().sonicBoom(player), 26.0f * dmgMult);
                    Vec3 push = e.position().subtract(player.position()).normalize().scale(2.0);
                    e.push(push.x, 0.85, push.z);
                }
                S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, player.position().add(0, 0.25, 0), player.getYRot(), 13.0f, sk.colorRgb, 20);
                GManSounds.playRoar(player);
            }
            case HEAL_PULSE -> {
                player.heal(player.getMaxHealth() * 0.4f);
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 2));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 120, 1));
                S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, player.position().add(0, 0.25, 0), player.getYRot(), 8.0f, sk.colorRgb, 16);
                sl.sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + visH * 0.6, player.getZ(), 18, 1.5, 1.0, 1.5, 0.1);
                GManSounds.playHeal(player);
            }
            case SUMMON_SQUAD -> {
                Vec3 lookH = new Vec3(player.getLookAngle().x, 0, player.getLookAngle().z);
                if (lookH.lengthSqr() < 0.01) lookH = new Vec3(0, 0, 1);
                Vec3 target = player.position().add(lookH.normalize().scale(7.0));
                summonSquad(player, target, 4, def.allianceSide, sk.colorRgb);
            }
            case CORE_GIGA_BEAM -> {
                state.ultBeamTicks = def.isWatchman() ? 90 : 70;
                state.ultBeamColor = sk.colorRgb;
                S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, player.position().add(0, 0.3, 0), player.getYRot(), 14.0f, sk.colorRgb, 20);
                S2CScreenShakePacket.send(sl, player.position(), 70.0f, 2.5f, 22);
                GManSounds.playLaser(player, def, true);
                GManSounds.playRoar(player);
            }
            case ORBITAL_BEAM -> {
                Vec3 hit = raycastTarget(player, 90.0);
                Vec3 sky = hit.add(0, 60, 0);
                S2CSpawnEffectPacket.sendLine(sl, EffectKind.ORBITAL_BEAM, sky, hit, player.getYRot(), 4.5f, sk.colorRgb, 36);
                S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, hit.add(0, 0.3, 0), player.getYRot(), 24.0f, sk.colorRgb, 28);
                S2CScreenShakePacket.send(sl, hit, 96.0f, 3.8f, 24);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(hit, 34, 24, 34),
                        ent -> ent != player && !ent.getTags().contains(ALLY_TAG))) {
                    e.hurt(sl.damageSources().explosion(player, player), 75.0f * dmgMult);
                    e.setSecondsOnFire(8);
                    Vec3 push = e.position().subtract(hit).normalize().scale(2.8);
                    e.push(push.x, 1.3, push.z);
                }
                if (state.breakBlocks) {
                    sl.explode(player, hit.x, hit.y + 1, hit.z, 6.0f, true, Level.ExplosionInteraction.TNT);
                    breakSphere(sl, player, BlockPos.containing(hit), 3, 10);
                }
                sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, hit.x, hit.y + 1, hit.z, 3, 2.5, 1.0, 2.5, 0);
                GManSounds.playExplode(sl, hit.x, hit.y, hit.z);
                GManSounds.playLaser(player, def, true);
            }
            case ORB_BARRAGE -> {
                state.rageTicks = 100;
                for (int i = 0; i < 6; i++) {
                    OrbType orb = sk.orbOverride != null ? sk.orbOverride : OrbType.byIndex(i % 3);
                    spawnOrb(player, orb, dmgMult * 1.15f, (i - 2.5f) * 0.14f);
                }
                S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, player.position().add(0, 0.3, 0), player.getYRot(), 12.0f, sk.colorRgb, 20);
                GManSounds.playRoar(player);
            }
            case TITAN_SLAM -> {
                double rad = 20.0;
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(rad),
                        ent -> ent != player && !ent.getTags().contains(ALLY_TAG))) {
                    e.hurt(sl.damageSources().explosion(player, player), 65.0f * dmgMult);
                    Vec3 push = e.position().subtract(player.position()).normalize().scale(2.5);
                    e.push(push.x, 1.15, push.z);
                }
                S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, player.position().add(0, 0.25, 0), player.getYRot(), 20.0f, sk.colorRgb, 26);
                S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, player.position().add(0, 1.6, 0), player.getYRot(), 15.0f, 0xFFAA22, 22);
                if (state.breakBlocks) {
                    sl.explode(player, player.getX(), player.getY() + 1.0, player.getZ(), 4.5f, true, Level.ExplosionInteraction.TNT);
                }
                for (int i = 0; i < 5; i++) {
                    OrbType orb = sk.orbOverride != null ? sk.orbOverride : OrbType.byIndex(i % 3);
                    spawnOrb(player, orb, dmgMult * 1.25f, (i - 2.0f) * 0.16f);
                }
                state.ultBeamTicks = 60;
                state.ultBeamColor = sk.colorRgb;
                S2CScreenShakePacket.send(sl, player.position(), 80.0f, 3.4f, 18);
                GManSounds.playExplode(sl, player.getX(), player.getY(), player.getZ());
                GManSounds.playRoar(player);
            }
            case DUCHESS_WRATH -> {
                double rad = 20.0;
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(rad),
                        ent -> ent != player && !ent.getTags().contains(ALLY_TAG))) {
                    e.hurt(sl.damageSources().indirectMagic(player, player), 60.0f * dmgMult);
                    e.setSecondsOnFire(7);
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
                    Vec3 push = e.position().subtract(player.position()).normalize().scale(2.2);
                    e.push(push.x, 1.0, push.z);
                }
                S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, player.position().add(0, 0.3, 0), player.getYRot(), 20.0f, 0xFF1133, 26);
                S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, player.position().add(0, 1.8, 0), player.getYRot(), 14.0f, 0xFFAA22, 20);
                S2CScreenShakePacket.send(sl, player.position(), 80.0f, 3.0f, 18);
                for (int i = 0; i < 5; i++) {
                    spawnOrb(player, i % 2 == 0 ? OrbType.CRIMSON : OrbType.PURPLE, dmgMult * 1.3f, (i - 2.0f) * 0.16f);
                }
                state.ultBeamTicks = 65;
                state.ultBeamColor = 0xFF1A3C;
                GManSounds.playLaser(player, def, true);
                GManSounds.playRoar(player);
            }
            default -> {}
        }

        player.displayClientMessage(Component.translatable("msg.gman_morph.skill_used", sk.displayName()), true);
        int cd = Math.max(8, sk.cooldownTicks);
        state.slotCooldownMax[slot] = cd;
        state.slotCooldown[slot] = cd;
        player.getCooldowns().addCooldown(skillItemForSlot(slot), cd);
        MorphManager.sync(player);
    }

    private static Item skillItemForSlot(int slot) {
        return switch (slot) {
            case 1 -> ModItems.SKILL_SLOT_2.get();
            case 2 -> ModItems.SKILL_SLOT_3.get();
            case 3 -> ModItems.SKILL_SLOT_4.get();
            default -> ModItems.SKILL_SLOT_1.get();
        };
    }

    private static void spawnGManDecoy(ServerPlayer player, ServerLevel sl, MorphState state) {
        if (state.decoyUuid != null) {
            Entity old = sl.getEntity(state.decoyUuid);
            if (old != null) old.discard();
        }
        Vec3 lookH = new Vec3(player.getLookAngle().x, 0, player.getLookAngle().z);
        if (lookH.lengthSqr() < 0.01) lookH = new Vec3(0, 0, 1);
        Vec3 pos = player.position().add(lookH.normalize().scale(6.0));
        double sy = findSafeGroundY(sl, pos.x, player.getY(), pos.z);
        ArmorStand decoy = new ArmorStand(sl, pos.x, sy, pos.z);
        decoy.setCustomName(Component.translatable("entity.gman_morph.gman_decoy"));
        decoy.setCustomNameVisible(true);
        decoy.setShowArms(true);
        decoy.setGlowingTag(true);
        decoy.setInvulnerable(true);
        decoy.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
        decoy.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.GOLDEN_CHESTPLATE));
        decoy.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.GOLDEN_LEGGINGS));
        decoy.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.GOLDEN_BOOTS));
        decoy.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.GMAN_CORE.get()));
        decoy.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(ModItems.GMAN_SHIELD.get()));
        decoy.addTag(ALLY_TAG);
        decoy.addTag("gman_holo_decoy");
        decoy.getPersistentData().putUUID("gman_owner", player.getUUID());
        sl.addFreshEntity(decoy);
        state.decoyUuid = decoy.getUUID();
        state.decoyTicks = 140;
        S2CSpawnEffectPacket.send(sl, EffectKind.SUMMON_PILLAR, new Vec3(pos.x, sy, pos.z), player.getYRot(), 1.8f, 0xFFD93D, 24);
        S2CSpawnEffectPacket.send(sl, EffectKind.HOLO_BEACON, new Vec3(pos.x, sy + 0.2, pos.z), player.getYRot(), 1.45f, 0xFFD93D, 16);
        player.displayClientMessage(Component.translatable("msg.gman_morph.decoy"), true);
    }

    private static OrbType resolveOrb(MorphState state, SkillSpec sk) {
        if (sk.orbOverride != null) return sk.orbOverride;
        return state.activeOrbType();
    }

    public static void spawnOrb(ServerPlayer player, OrbType orb, float scale, float yawOffsetRad) {
        MorphState state = MorphManager.get(player);
        ServerLevel sl = (ServerLevel) player.level();
        Vec3 look = player.getLookAngle().yRot(yawOffsetRad).normalize();
        Vec3 spawnPos = player.getEyePosition(1.0f).add(look.scale(Math.max(1.4, player.getBbWidth() * 0.65)));
        GManEnergyOrbEntity entity = new GManEnergyOrbEntity(sl, player, orb, Math.min(2.2f, Math.max(0.8f, scale)), state.breakBlocks);
        entity.setPos(spawnPos);
        entity.setDeltaMovement(look.scale(1.30));
        sl.addFreshEntity(entity);
        sl.sendParticles(ParticleTypes.FLASH, spawnPos.x, spawnPos.y, spawnPos.z, 1, 0, 0, 0, 0);
    }

    public static void summonSquad(ServerPlayer player, Vec3 target, int count, Faction.AllianceSide side, int color) {
        ServerLevel sl = (ServerLevel) player.level();
        ResourceLocation[] pool = switch (side) {
            case ASTRO -> ASTRO_POOL;
            case ALLIANCE -> ALLIANCE_POOL;
            default -> SKIBIDI_POOL;
        };
        List<EntityType<?>> valid = new ArrayList<>();
        for (ResourceLocation rl : pool) {
            EntityType<?> t = ForgeRegistries.ENTITY_TYPES.getValue(rl);
            if (t != null) valid.add(t);
        }
        if (valid.isEmpty()) {
            for (ResourceLocation rl : SKIBIDI_POOL) {
                EntityType<?> t = ForgeRegistries.ENTITY_TYPES.getValue(rl);
                if (t != null) valid.add(t);
            }
        }
        // Final standalone fallback: always summon custom Astro units if no addon mods are installed!
        if (valid.isEmpty()) {
            for (ResourceLocation rl : ASTRO_POOL) {
                EntityType<?> t = ForgeRegistries.ENTITY_TYPES.getValue(rl);
                if (t != null) valid.add(t);
            }
        }
        if (valid.isEmpty()) {
            player.displayClientMessage(Component.translatable("msg.gman_morph.summon_none"), true);
            return;
        }
        int spawned = 0;
        for (int i = 0; i < count; i++) {
            EntityType<?> type = valid.get(sl.random.nextInt(valid.size()));
            Entity e = type.create(sl);
            if (e != null) {
                double angle = (Math.PI * 2.0 * i) / count;
                double sx = target.x + Math.cos(angle) * 2.8;
                double sz = target.z + Math.sin(angle) * 2.8;
                double sy = findSafeGroundY(sl, sx, target.y, sz);
                e.moveTo(sx, sy, sz, player.getYRot(), 0);
                e.addTag(ALLY_TAG);
                e.getPersistentData().putUUID("gman_owner", player.getUUID());
                if (e instanceof Mob mob) {
                    mob.setTarget(null);
                }
                sl.addFreshEntity(e);
                S2CSpawnEffectPacket.send(sl, EffectKind.SUMMON_PILLAR,
                        new Vec3(sx, sy, sz), player.getYRot(), 1.6f, color, 30);
                sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, sx, sy + 1, sz, 20, 0.6, 0.9, 0.6, 0.25);
                spawned++;
            }
        }
        GManSounds.playMorph(player, MorphManager.get(player).def());
        player.displayClientMessage(Component.translatable("msg.gman_morph.summoned", spawned), true);
    }

    private static double findSafeGroundY(ServerLevel sl, double x, double refY, double z) {
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        int startY = (int) Math.floor(refY) + 4;
        for (int y = startY; y >= startY - 12; y--) {
            BlockPos pos = new BlockPos(bx, y, bz);
            BlockPos below = pos.below();
            if (sl.getBlockState(pos).isAir() && sl.getBlockState(pos.above()).isAir() && !sl.getBlockState(below).isAir()) {
                return y;
            }
        }
        return refY + 0.5;
    }

    /** Places the 4 dynamic universal skill slots (1-4) + Remote (5) right into hotbar slots 0..4! */
    public static void giveSkillHotbar(ServerPlayer player) {
        Item[] kit = new Item[]{
                ModItems.SKILL_SLOT_1.get(),
                ModItems.SKILL_SLOT_2.get(),
                ModItems.SKILL_SLOT_3.get(),
                ModItems.SKILL_SLOT_4.get(),
                ModItems.GMAN_CORE.get()
        };
        Inventory inv = player.getInventory();
        for (int targetSlot = 0; targetSlot < kit.length; targetSlot++) {
            Item item = kit[targetSlot];
            if (inv.getItem(targetSlot).is(item)) continue;
            // Remove duplicate elsewhere first
            for (int i = 0; i < inv.getContainerSize(); i++) {
                if (i != targetSlot && inv.getItem(i).is(item)) {
                    inv.setItem(i, ItemStack.EMPTY);
                }
            }
            // Safely move whatever was in targetSlot to backpack
            ItemStack existing = inv.getItem(targetSlot);
            if (!existing.isEmpty()) {
                boolean moved = false;
                for (int b = 9; b < 36; b++) {
                    if (inv.getItem(b).isEmpty()) {
                        inv.setItem(b, existing);
                        moved = true;
                        break;
                    }
                }
                if (!moved) {
                    player.drop(existing, false);
                }
            }
            inv.setItem(targetSlot, new ItemStack(item));
        }
        player.inventoryMenu.broadcastChanges();
        player.containerMenu.broadcastChanges();
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.4f);
        Component msg = Component.translatable("msg.gman_morph.kit_given");
        player.sendSystemMessage(msg);
        player.displayClientMessage(msg, true);
    }

    public static void giveWeaponKit(ServerPlayer player) {
        Item[] kit = new Item[]{
                ModItems.GMAN_CORE.get(),
                ModItems.GMAN_LASER_CANNON.get(),
                ModItems.GMAN_ORB_LAUNCHER.get(),
                ModItems.GMAN_SHIELD.get(),
                ModItems.GMAN_ASTRO_GAUNTLET.get(),
                ModItems.GMAN_MEGA_CORE.get(),
                ModItems.GMAN_SUMMONER.get()
        };
        Inventory inv = player.getInventory();
        for (Item item : kit) {
            boolean inHotbar = false;
            int inBagSlot = -1;
            for (int i = 0; i < 9; i++) {
                if (inv.getItem(i).is(item)) { inHotbar = true; break; }
            }
            if (inHotbar) continue;
            for (int i = 9; i < inv.getContainerSize(); i++) {
                if (inv.getItem(i).is(item)) { inBagSlot = i; break; }
            }
            int emptyHotbar = -1;
            for (int i = 0; i < 9; i++) {
                if (inv.getItem(i).isEmpty()) { emptyHotbar = i; break; }
            }
            if (inBagSlot != -1) {
                if (emptyHotbar != -1) inv.setItem(emptyHotbar, inv.removeItemNoUpdate(inBagSlot));
            } else {
                ItemStack stack = new ItemStack(item);
                if (emptyHotbar != -1) inv.setItem(emptyHotbar, stack);
                else if (!inv.add(stack)) player.drop(stack, false);
            }
        }
        player.inventoryMenu.broadcastChanges();
        player.containerMenu.broadcastChanges();
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.4f);
        Component msg = Component.translatable("msg.gman_morph.weapons_given");
        player.sendSystemMessage(msg);
        player.displayClientMessage(msg, true);
    }

    /** Gives the Golden Plunger and Skibidi Boombox meme toys without duplicating them. */
    public static void giveFunKit(ServerPlayer player) {
        Item[] kit = new Item[]{
                ModItems.GOLDEN_PLUNGER.get(),
                ModItems.SKIBIDI_BOOMBOX.get()
        };
        Inventory inv = player.getInventory();
        for (Item item : kit) {
            boolean alreadyHas = false;
            for (int i = 0; i < inv.getContainerSize(); i++) {
                if (inv.getItem(i).is(item)) {
                    alreadyHas = true;
                    break;
                }
            }
            if (alreadyHas) continue;
            ItemStack stack = new ItemStack(item);
            int emptyHotbar = -1;
            for (int i = 0; i < 9; i++) {
                if (inv.getItem(i).isEmpty()) { emptyHotbar = i; break; }
            }
            if (emptyHotbar != -1) inv.setItem(emptyHotbar, stack);
            else if (!inv.add(stack)) player.drop(stack, false);
        }
        player.inventoryMenu.broadcastChanges();
        player.containerMenu.broadcastChanges();
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.9f, 1.35f);
        Component msg = Component.translatable("msg.gman_morph.fun_kit_given");
        player.sendSystemMessage(msg);
        player.displayClientMessage(msg, true);
    }
}
