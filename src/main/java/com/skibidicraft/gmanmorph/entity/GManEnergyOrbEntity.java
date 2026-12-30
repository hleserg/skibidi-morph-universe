package com.skibidicraft.gmanmorph.entity;

import com.skibidicraft.gmanmorph.battle.BattleSetup;
import com.skibidicraft.gmanmorph.invasion.WorldSiegeManager;
import com.skibidicraft.gmanmorph.morph.GManAbilities;
import com.skibidicraft.gmanmorph.morph.GManSounds;
import com.skibidicraft.gmanmorph.morph.OrbType;
import com.skibidicraft.gmanmorph.network.S2CScreenShakePacket;
import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket;
import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket.EffectKind;
import com.skibidicraft.gmanmorph.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import java.util.List;

public class GManEnergyOrbEntity extends ThrowableProjectile {
    private static final EntityDataAccessor<Integer> ORB_TYPE =
            SynchedEntityData.defineId(GManEnergyOrbEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> ORB_SCALE =
            SynchedEntityData.defineId(GManEnergyOrbEntity.class, EntityDataSerializers.FLOAT);

    private static final EntityDataAccessor<Boolean> BASTION_ROUND =
            SynchedEntityData.defineId(GManEnergyOrbEntity.class, EntityDataSerializers.BOOLEAN);

    private Vec3 burstAt;
    private boolean breakBlocks = false;
    private int lifeTicks = 0;

    public GManEnergyOrbEntity(EntityType<? extends ThrowableProjectile> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    public GManEnergyOrbEntity(Level level, LivingEntity owner, OrbType orbType, float scale, boolean breakBlocks) {
        super(ModEntities.ENERGY_ORB.get(), owner, level);
        this.setNoGravity(true);
        this.setOrbType(orbType);
        this.setOrbScale(scale);
        this.breakBlocks = breakBlocks;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(ORB_TYPE, OrbType.YELLOW.index);
        this.entityData.define(ORB_SCALE, 1.0f);
        this.entityData.define(BASTION_ROUND, false);
    }

    public void armBastionRound(Vec3 aim) {
        burstAt = aim;
        entityData.set(BASTION_ROUND, true);
    }

    public boolean isBastionRound() {
        return entityData.get(BASTION_ROUND);
    }

    public OrbType getOrbType() {
        return OrbType.byIndex(this.entityData.get(ORB_TYPE));
    }

    public void setOrbType(OrbType type) {
        this.entityData.set(ORB_TYPE, type.index);
    }

    public float getOrbScale() {
        return this.entityData.get(ORB_SCALE);
    }

    public void setOrbScale(float scale) {
        this.entityData.set(ORB_SCALE, scale);
    }

    @Override
    protected float getGravity() {
        return 0.0f;
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        if (!super.canHitEntity(target)) return false;
        Entity owner = this.getOwner();
        if (target == owner) return false;
        if (isBastionRound() && protectedTarget(owner, target)) return false;
        if (target.getTags().contains(GManAbilities.ALLY_TAG)) return false;
        if (owner instanceof AstroEntity ae && (ae.isFriendlyTo(target)
                || (target instanceof LivingEntity le && WorldSiegeManager.shouldBlockTarget(ae, le)))) return false;
        return true;
    }

    private static boolean protectedTarget(Entity owner, Entity target) {
        if (owner == null || target instanceof BaseNpcEntity) return true;
        if (BattleSetup.isPiece(target) || BattleSetup.isPiece(owner)) return !BattleSetup.areOpponents(owner, target);
        return target.isAlliedTo(owner) || owner.isAlliedTo(target);
    }

    private boolean exposed(Vec3 hit, LivingEntity target) {
        return level().clip(new ClipContext(hit, target.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    @Override
    public void tick() {
        // Keep vanilla swept collision checks, even for the last fraction of a tick.
        // If the target moved, burst at the original aim point instead of crossing over.
        boolean arriving = burstAt != null && position().distanceToSqr(burstAt) <= getDeltaMovement().lengthSqr();
        if (arriving) setDeltaMovement(burstAt.subtract(position()));
        super.tick();
        if (isRemoved()) return;
        if (arriving) {
            detonate(burstAt);
            return;
        }
        lifeTicks++;
        if (lifeTicks > 120) {
            this.discard();
            return;
        }
        if (this.level().isClientSide) {
            OrbType t = getOrbType();
            float s = getOrbScale();
            DustParticleOptions dust = GManAbilities.dust(t.rgb, 2.0f * s);
            ParticleOptions p = switch (t) {
                case YELLOW, ORANGE -> ParticleTypes.FLAME;
                case GREEN, ACID -> ParticleTypes.SNEEZE;
                case PURPLE -> ParticleTypes.WITCH;
                case CRIMSON -> ParticleTypes.LAVA;
                case BLUE -> ParticleTypes.ELECTRIC_SPARK;
            };
            if (isBastionRound()) {
                Vec3 exhaust = position().subtract(getDeltaMovement().normalize().scale(.8));
                level().addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, exhaust.x, exhaust.y, exhaust.z, 0, .01, 0);
            }
            double spread = 0.28 * s;
            for (int i = 0; i < 3; i++) {
                double ox = (this.random.nextDouble() - 0.5) * spread;
                double oy = (this.random.nextDouble() - 0.5) * spread;
                double oz = (this.random.nextDouble() - 0.5) * spread;
                this.level().addParticle(dust, this.getX() + ox, this.getY() + this.getBbHeight() * 0.5 + oy, this.getZ() + oz, 0, 0, 0);
            }
            this.level().addParticle(p, this.getX(), this.getY() + this.getBbHeight() * 0.5, this.getZ(), 0, 0, 0);
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (this.level().isClientSide) return;

        Vec3 contact = isBastionRound()
                ? result.getLocation().subtract(getDeltaMovement().normalize().scale(.02)) : position();
        detonate(contact);
    }

    private void detonate(Vec3 pos) {
        OrbType type = getOrbType();
        float scale = getOrbScale();
        Entity owner = this.getOwner();
        LivingEntity livingOwner = (owner instanceof LivingEntity le) ? le : null;
        ServerPlayer spOwner = (owner instanceof ServerPlayer sp) ? sp : null;
        ServerLevel sl = (ServerLevel) this.level();

        S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, pos, 0f, 6.5f + scale * 1.6f, type.rgb, 18);
        S2CScreenShakePacket.send(sl, pos, 42.0f, Math.min(2.6f, 0.9f + scale * 0.6f), 9);
        sl.sendParticles(ParticleTypes.FLASH, pos.x, pos.y, pos.z, 1, 0, 0, 0, 0);
        sl.sendParticles(GManAbilities.dust(type.rgb, 3.0f), pos.x, pos.y, pos.z, 36, 1.8, 1.8, 1.8, 0.15);

        double radius = 5.0 + scale * 0.9;
        List<LivingEntity> list = sl.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(pos, radius * 2, radius * 2, radius * 2),
                e -> e != owner && !e.getTags().contains(GManAbilities.ALLY_TAG)
                        && (!isBastionRound() || (!protectedTarget(owner, e) && exposed(pos, e)))
                        && (owner instanceof AstroEntity ae
                            ? !ae.isFriendlyTo(e) && !WorldSiegeManager.shouldBlockTarget(ae, e)
                            : !BattleSetup.isPiece(e)));

        switch (type) {
            case YELLOW, ORANGE -> {
                for (LivingEntity e : list) {
                    e.hurt(livingOwner != null ? sl.damageSources().explosion(this, livingOwner) : sl.damageSources().generic(), 26.0f * scale);
                    Vec3 push = e.position().subtract(pos).normalize().scale(1.3);
                    e.push(push.x, 0.65, push.z);
                    e.hurtMarked = true;
                    e.setSecondsOnFire(5);
                }
                GManSounds.playExplode(sl, pos.x, pos.y, pos.z);
                if (isBastionRound()) {
                    // Vanilla explosions deal a second, unfiltered hit even with Interaction.NONE.
                    if (breakBlocks && spOwner != null) GManAbilities.breakSphere(sl, spOwner, BlockPos.containing(pos), 2, 5);
                } else {
                    sl.explode(owner, pos.x, pos.y, pos.z, 3.2f + scale * 0.8f, breakBlocks,
                            breakBlocks ? Level.ExplosionInteraction.TNT : Level.ExplosionInteraction.NONE);
                }
                sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, pos.x, pos.y, pos.z, 1, 0, 0, 0, 0);
            }
            case CRIMSON -> {
                for (LivingEntity e : list) {
                    e.hurt(livingOwner != null ? sl.damageSources().explosion(this, livingOwner) : sl.damageSources().magic(), 36.0f * scale);
                    Vec3 push = e.position().subtract(pos).normalize().scale(1.8);
                    e.push(push.x, 0.85, push.z);
                    e.hurtMarked = true;
                    e.setSecondsOnFire(6);
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 3));
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 1));
                }
                GManSounds.playExplode(sl, pos.x, pos.y, pos.z);
                GManSounds.playEmp(sl, pos.x, pos.y, pos.z);
                sl.explode(owner, pos.x, pos.y, pos.z, 4.0f + scale * 0.9f, breakBlocks,
                        breakBlocks ? Level.ExplosionInteraction.TNT : Level.ExplosionInteraction.NONE);
                sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, pos.x, pos.y, pos.z, 2, 1.0, 0.5, 1.0, 0);
            }
            case GREEN, ACID -> {
                for (LivingEntity e : list) {
                    e.hurt(livingOwner != null ? sl.damageSources().indirectMagic(this, livingOwner) : sl.damageSources().magic(), 20.0f * scale);
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 3));
                    e.addEffect(new MobEffectInstance(MobEffects.POISON, 140, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1));
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0));
                }
                GManSounds.playStun(sl, pos.x, pos.y, pos.z);
                sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, pos.x, pos.y, pos.z, 35, 1.8, 1.8, 1.8, 0.25);
            }
            case PURPLE -> {
                for (LivingEntity e : list) {
                    e.hurt(livingOwner != null ? sl.damageSources().indirectMagic(this, livingOwner) : sl.damageSources().magic(), 30.0f * scale);
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
                    e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 20, 0));
                    Vec3 pull = pos.subtract(e.position()).normalize().scale(0.6);
                    e.push(pull.x, 0.3, pull.z);
                    e.hurtMarked = true;
                }
                if (breakBlocks) {
                    GManAbilities.breakSphere(sl, spOwner, BlockPos.containing(pos), 2, 5);
                }
                GManSounds.playEmp(sl, pos.x, pos.y, pos.z);
                sl.sendParticles(ParticleTypes.WITCH, pos.x, pos.y, pos.z, 48, 2.0, 2.0, 2.0, 0.25);
            }
            case BLUE -> {
                for (LivingEntity e : list) {
                    e.hurt(livingOwner != null ? sl.damageSources().indirectMagic(this, livingOwner) : sl.damageSources().magic(), 24.0f * scale);
                    Vec3 push = e.position().subtract(pos).normalize().scale(1.4);
                    e.push(push.x, 0.6, push.z);
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
                }
                if (breakBlocks) {
                    GManAbilities.breakSphere(sl, spOwner, BlockPos.containing(pos), 1, 2);
                }
                GManSounds.playStun(sl, pos.x, pos.y, pos.z);
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y, pos.z, 40, 1.8, 1.8, 1.8, 0.2);
            }
        }
        this.discard();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("OrbType", getOrbType().index);
        tag.putFloat("OrbScale", getOrbScale());
        tag.putBoolean("BreakBlocks", breakBlocks);
        if (burstAt != null) {
            tag.putDouble("BurstX", burstAt.x);
            tag.putDouble("BurstY", burstAt.y);
            tag.putDouble("BurstZ", burstAt.z);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setOrbType(OrbType.byIndex(tag.getInt("OrbType")));
        setOrbScale(tag.contains("OrbScale") ? tag.getFloat("OrbScale") : 1.0f);
        breakBlocks = tag.getBoolean("BreakBlocks");
        if (tag.contains("BurstX")) {
            armBastionRound(new Vec3(tag.getDouble("BurstX"), tag.getDouble("BurstY"), tag.getDouble("BurstZ")));
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
