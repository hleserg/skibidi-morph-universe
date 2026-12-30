package com.skibidicraft.gmanmorph.entity;

import com.skibidicraft.gmanmorph.battle.BattleSetup;
import com.skibidicraft.gmanmorph.invasion.WorldSiegeManager;
import com.skibidicraft.gmanmorph.morph.*;
import com.skibidicraft.gmanmorph.network.S2CScreenShakePacket;
import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket;
import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket.EffectKind;
import com.skibidicraft.gmanmorph.portal.CityPortalManager;
import com.skibidicraft.gmanmorph.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public class AstroEntity extends Monster implements GeoEntity {
    private static final EntityDataAccessor<Integer> ATTACK_TICKS =
            SynchedEntityData.defineId(AstroEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> PHASE_2 =
            SynchedEntityData.defineId(AstroEntity.class, EntityDataSerializers.BOOLEAN);

    private static final Set<String> WAR_NAMESPACES = Set.of(
            "skibidi_toilet_vit", "dnz_skibiditoiletmod", "skibidi_craft", "fun_mod"
    );

    private final AstroKind kind;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    @Nullable private final ServerBossEvent bossEvent;

    public AstroEntity(EntityType<? extends AstroEntity> type, Level level, AstroKind kind) {
        super(type, level);
        this.kind = kind;
        this.xpReward = kind.xpReward;
        this.setNoGravity(true);
        this.moveControl = new FlyingMoveControl(this, 20, true);
        if (kind.bossBarColor != null) {
            this.bossEvent = new ServerBossEvent(this.getDisplayName(), kind.bossBarColor, BossEvent.BossBarOverlay.PROGRESS);
        } else {
            this.bossEvent = null;
        }
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (hasRestriction()) {
            tag.putLong("ExpeditionHome", getRestrictCenter().asLong());
            tag.putInt("ExpeditionRadius", (int) getRestrictRadius());
        }
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("ExpeditionHome")) {
            restrictTo(BlockPos.of(tag.getLong("ExpeditionHome")), tag.getInt("ExpeditionRadius"));
        }
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return kind != AstroKind.SENTRY && super.shouldDespawnInPeaceful();
    }

    public AstroKind getKind() {
        return kind;
    }

    public static AttributeSupplier.Builder createAttributes(AstroKind kind) {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, kind.maxHealth)
                .add(Attributes.ARMOR, kind.armor)
                .add(Attributes.ATTACK_DAMAGE, kind.attackDamage)
                .add(Attributes.FLYING_SPEED, kind.flySpeed)
                .add(Attributes.MOVEMENT_SPEED, kind.flySpeed * 0.72)
                .add(Attributes.FOLLOW_RANGE, kind.followRange)
                .add(Attributes.KNOCKBACK_RESISTANCE, kind.bossBarColor != null ? 0.95 : 0.65);
    }

    public static boolean checkAstroSpawnRules(EntityType<AstroEntity> type, ServerLevelAccessor level,
                                                 MobSpawnType reason, BlockPos pos, RandomSource random,
                                                 AstroKind kind) {
        if (reason == MobSpawnType.SPAWN_EGG || reason == MobSpawnType.COMMAND
                || reason == MobSpawnType.MOB_SUMMONED || reason == MobSpawnType.SPAWNER) {
            return true;
        }
        if (level.getDifficulty() == Difficulty.PEACEFUL) return false;
        ServerLevel sl = level.getLevel();
        boolean validDim = sl.dimension().equals(Level.OVERWORLD)
                || sl.dimension().equals(CityPortalManager.LOST_CITY_DIM);
        if (!validDim) return false;
        if (!level.canSeeSky(pos)) return false;
        if (kind.spawnRarityDivisor > 1 && random.nextInt(kind.spawnRarityDivisor) != 0) return false;

        AABB box = AABB.ofSize(Vec3.atCenterOf(pos), kind.densityRadius * 2, 160.0, kind.densityRadius * 2);
        List<AstroEntity> nearby = sl.getEntitiesOfClass(AstroEntity.class, box, e -> e.kind == kind && e.isAlive());
        return nearby.size() < kind.maxNearby;
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        nav.setCanPassDoors(true);
        return nav;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(ATTACK_TICKS, 0);
        this.entityData.define(PHASE_2, false);
    }

    public boolean isPhase2() {
        return this.entityData.get(PHASE_2);
    }

    public void setPhase2(boolean value) {
        this.entityData.set(PHASE_2, value);
    }

    public void triggerAttackAnim(int ticks) {
        this.entityData.set(ATTACK_TICKS, Math.max(ticks, this.entityData.get(ATTACK_TICKS)));
    }

    public int getAttackTicks() {
        return this.entityData.get(ATTACK_TICKS);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return GManSounds.resolve(
                new ResourceLocation("dnz_skibiditoiletmod", "g-toiletspawn"),
                SoundEvents.IRON_GOLEM_STEP);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WARDEN_DEATH;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (this.level() instanceof ServerLevel sl) {
            boolean isBoss = kind.bossBarColor != null;
            float rad = isBoss ? 22.0f : (kind == AstroKind.CARRIER ? 14.0f : 9.0f);
            S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING,
                    this.position().add(0, this.getBbHeight() * 0.4, 0),
                    this.getYRot(), rad, kind.accentColor, isBoss ? 28 : 18);
            S2CScreenShakePacket.send(sl, this.position(), isBoss ? 96.0f : 48.0f, isBoss ? 3.5f : 1.8f, isBoss ? 22 : 12);
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER,
                    this.getX(), this.getY() + this.getBbHeight() * 0.5, this.getZ(),
                    isBoss ? 4 : 2, isBoss ? 2.5 : 1.0, 1.0, isBoss ? 2.5 : 1.0, 0.0);
            GManSounds.playExplode(sl, this.getX(), this.getY(), this.getZ());
        }
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean fireImmune() {
        return kind.fireImmune || super.fireImmune();
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean removeWhenFarAway(double distSq) {
        return kind.bossBarColor == null && super.removeWhenFarAway(distSq);
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        if (this.bossEvent != null) {
            if (isPhase2()) {
                this.bossEvent.setName(Component.translatable("bossbar.gman_morph.phase2", this.getDisplayName()));
            } else {
                this.bossEvent.setName(this.getDisplayName());
            }
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (this.bossEvent != null) {
            this.bossEvent.addPlayer(player);
        }
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        if (this.bossEvent != null) {
            this.bossEvent.removePlayer(player);
        }
    }

    @Override
    protected float tickHeadTurn(float yaw, float distance) {
        if (kind != AstroKind.BASTION || isNoAi()) return super.tickHeadTurn(yaw, distance);
        // Keep both guns trained on the enemy while the flight controller strafes.
        // Minecraft already synchronizes head rotation independently of travel direction.
        LivingEntity target = getTarget();
        if (!level().isClientSide && target != null) {
            Vec3 delta = target.position().subtract(position());
            if (delta.horizontalDistanceSqr() > .01) {
                setYHeadRot((float) Math.toDegrees(Math.atan2(-delta.x, delta.z)));
            }
        }
        yBodyRot = getYHeadRot();
        return distance;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (hasRestriction() && tickCount % 10 == 0) {
            BlockPos home = getRestrictCenter();
            if (!isWithinRestriction()) {
                setTarget(null);
                getNavigation().stop();
                getMoveControl().setWantedPosition(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 1.2);
            }
        }
        if (this.bossEvent != null) {
            this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
            if (!isPhase2() && this.isAlive() && this.getHealth() <= this.getMaxHealth() * 0.5f) {
                setPhase2(true);
                this.bossEvent.setOverlay(BossEvent.BossBarOverlay.NOTCHED_10);
                this.bossEvent.setName(Component.translatable("bossbar.gman_morph.phase2", this.getDisplayName()));
                this.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 0));
                this.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 1));
                if (this.level() instanceof ServerLevel sl) {
                    Vec3 p = this.position().add(0, this.getBbHeight() * 0.35, 0);
                    S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, p, this.getYRot(), 24.0f, kind.accentColor, 28);
                    S2CSpawnEffectPacket.send(sl, EffectKind.SUMMON_PILLAR, this.position(), this.getYRot(), 4.0f, kind.accentColor, 34);
                    S2CScreenShakePacket.send(sl, this.position(), 110.0f, 3.8f, 24);
                    GManSounds.playRoar(this);
                    sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.8f, 0.75f);
                    TitleUtil.broadcastTitle(sl, this.position(), 110.0,
                            Component.translatable("title.gman_morph.boss_phase2"),
                            this.getDisplayName(), 8, 42, 12);
                }
            }
            if (isPhase2() && this.tickCount % 4 == 0 && this.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + this.getBbHeight() * 0.5, this.getZ(),
                        3, this.getBbWidth() * 0.45, this.getBbHeight() * 0.35, this.getBbWidth() * 0.45, 0.04);
                sl.sendParticles(GManAbilities.dust(kind.accentColor, 2.0f),
                        this.getX(), this.getY() + this.getBbHeight() * 0.45, this.getZ(),
                        3, this.getBbWidth() * 0.5, this.getBbHeight() * 0.3, this.getBbWidth() * 0.5, 0.05);
            }
        }
        int at = this.entityData.get(ATTACK_TICKS);
        if (at > 0) {
            this.entityData.set(ATTACK_TICKS, at - 1);
        }
        // Keep Astro units from drifting way below terrain
        if (this.getDeltaMovement().y < -0.55) {
            this.setDeltaMovement(this.getDeltaMovement().x, -0.25, this.getDeltaMovement().z);
        }
    }

    public static boolean isAllianceMob(@Nullable ResourceLocation key) {
        if (key == null) return false;
        String path = key.getPath().toLowerCase();
        return (path.contains("camera") || path.contains("speaker") || path.contains("spiker")
                || path.contains("tv") || path.contains("vantyz") || path.contains("plunger")
                || path.contains("kolonka") || path.equals("iron_golem"))
                && !path.contains("infected");
    }

    public boolean isFriendlyTo(Entity target) {
        // Board sides take precedence over faction, including blasts and retaliation.
        if (BattleSetup.isPiece(this) || BattleSetup.isPiece(target)) {
            return !BattleSetup.areOpponents(this, target);
        }
        // Explicit battle team override (e.g. Titan Battle Director or Invasion Mode!)
        if (this.getPersistentData().contains("gman_battle_team")
                && target.getPersistentData().contains("gman_battle_team")) {
            return this.getPersistentData().getInt("gman_battle_team")
                    == target.getPersistentData().getInt("gman_battle_team");
        }
        if (kind == AstroKind.SENTRY) {
            return target instanceof Player || target instanceof BaseNpcEntity
                    || target.getTags().contains(GManAbilities.ALLY_TAG)
                    || target instanceof AstroEntity a && a.kind == AstroKind.SENTRY;
        }
        if (kind == AstroKind.PRISM) {
            return target.getTags().contains("gman_void_guard") || target instanceof BaseNpcEntity || target instanceof AstroEntity a && a.kind == AstroKind.PRISM;
        }
        if (target instanceof AstroEntity a && (a.kind == AstroKind.PRISM || a.kind == AstroKind.SENTRY)) return false;
        // Player-summoned Astro allies fight wild hostile Astro mobs in standalone mode!
        if (this.getTags().contains(GManAbilities.ALLY_TAG) && target instanceof Mob
                && !target.getTags().contains(GManAbilities.ALLY_TAG)) {
            return false;
        }
        return isAstroFriendly(target);
    }

    public static boolean isAstroFriendly(Entity target) {
        if (target instanceof AstroEntity) return true;
        if (target instanceof BaseNpcEntity) return true;
        if (target instanceof Player p) {
            MorphState st = MorphManager.get(p);
            return st.isMorphed() && st.def().allianceSide == Faction.AllianceSide.ASTRO;
        }
        if (target.getTags().contains(GManAbilities.ALLY_TAG) && target.getPersistentData().hasUUID("gman_owner")) {
            Player owner = target.level().getPlayerByUUID(target.getPersistentData().getUUID("gman_owner"));
            if (owner != null) {
                MorphState st = MorphManager.get(owner);
                if (st.isMorphed() && st.def().allianceSide == Faction.AllianceSide.ASTRO) {
                    return true;
                }
            }
        }
        ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(target.getType());
        // Always check Alliance FIRST so titan_cameraman_astro_hand stays Alliance enemy!
        if (isAllianceMob(key)) return false;
        return key != null && key.getPath().toLowerCase().contains("astro");
    }

    private boolean isValidPlayerTarget(LivingEntity ent) {
        if (!(ent instanceof Player p)) return false;
        if (p.isSpectator() || !p.isAlive()) return false;
        if (this.getTags().contains(WorldSiegeManager.SIEGE_TAG)) {
            if (WorldSiegeManager.shouldIgnorePlayer(this, p)) return false;
            return !isFriendlyTo(p);
        }
        if (p.isCreative()) return false;
        return !isFriendlyTo(p);
    }

    private boolean isValidMobTarget(LivingEntity ent) {
        if (!(ent instanceof Mob mob) || !mob.isAlive() || mob == this) return false;
        if (BattleSetup.isPiece(this)) return BattleSetup.areOpponents(this, mob);
        if (ent instanceof BaseNpcEntity || ent.getTags().contains("gman_dps_dummy")) return false;
        if (this.getTags().contains(WorldSiegeManager.SIEGE_TAG)) {
            return !WorldSiegeManager.shouldBlockTarget(this, mob);
        }
        if (isFriendlyTo(mob)) return false;
        if (kind == AstroKind.SENTRY) return mob instanceof net.minecraft.world.entity.monster.Enemy;
        if (mob instanceof AstroEntity) return true;
        ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(mob.getType());
        if (key == null) return false;
        String ns = key.getNamespace();
        String path = key.getPath().toLowerCase();
        if (path.equals("iron_golem")) return true;
        if (WAR_NAMESPACES.contains(ns)) {
            return true;
        }
        return false;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new AstroCombatGoal(this));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomFlyingGoal(this, 0.85));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 48.0f));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this) {
            @Override
            public boolean canUse() {
                LivingEntity attacker = AstroEntity.this.getLastHurtByMob();
                if (attacker != null && isFriendlyTo(attacker)) return false;
                return super.canUse();
            }
        });
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, this::isValidPlayerTarget));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Mob.class, 10, true, false, this::isValidMobTarget));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 4, this::predicate));
    }

    private PlayState predicate(AnimationState<AstroEntity> event) {
        String clip;
        if (getAttackTicks() > 0) {
            clip = "attack";
        } else if (event.isMoving() || this.getDeltaMovement().horizontalDistanceSqr() > 0.004) {
            clip = "walk";
        } else {
            clip = "idle";
        }
        event.getController().setAnimation(RawAnimation.begin().thenLoop(clip));
        return PlayState.CONTINUE;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    private void shootOrbAt(LivingEntity target, OrbType orbType, float scale, float yawOffsetRad) {
        if (!(this.level() instanceof ServerLevel sl)) return;
        Vec3 start = this.getEyePosition(1.0f);
        Vec3 dir = target.getEyePosition(1.0f).subtract(start).normalize().yRot(yawOffsetRad);
        Vec3 spawnPos = start.add(dir.scale(Math.max(1.5, this.getBbWidth() * 0.55)));
        launchOrb(sl, orbType, scale, spawnPos, dir);
    }

    private void fireWingCannons(ServerLevel level, LivingEntity target) {
        double yaw = Math.toRadians(-yBodyRot);
        Vec3 forward = new Vec3(Math.sin(yaw), 0, Math.cos(yaw));
        Vec3 right = new Vec3(-forward.z, 0, forward.x);
        double height = kind.renderScale * Obliterator.RAW_HEIGHT;
        for (float[] tip : Obliterator.MUZZLES) {
            Vec3 start = position().add(right.scale(tip[0] * height)).add(0, tip[1] * height, 0)
                    .add(forward.scale(tip[2] * height + 0.3));
            Vec3 aim = target.getEyePosition(1f).subtract(start).normalize();
            // Spread the old three-shot salvo's total power over the four barrels.
            launchOrb(level, OrbType.ORANGE, 1.05f * 3 / 4, start, aim);
        }
    }

    private void launchOrb(ServerLevel sl, OrbType orbType, float scale, Vec3 spawnPos, Vec3 dir) {
        GManEnergyOrbEntity orb = new GManEnergyOrbEntity(sl, this, orbType, scale, false);
        orb.setPos(spawnPos);
        orb.setDeltaMovement(dir.scale(1.18));
        sl.addFreshEntity(orb);
        sl.sendParticles(ParticleTypes.FLASH, spawnPos.x, spawnPos.y, spawnPos.z, 1, 0, 0, 0, 0);
    }

    private void deployInterceptors(ServerLevel sl, int count) {
        if (BattleSetup.isPiece(this)) return; // Only the figures placed by the director fight.
        List<AstroEntity> near = sl.getEntitiesOfClass(AstroEntity.class, this.getBoundingBox().inflate(48.0),
                e -> e.kind == AstroKind.INTERCEPTOR && e.isAlive() && !BattleSetup.isPiece(e) && this.isFriendlyTo(e));
        int canSpawn = Math.min(count, 4 - near.size());
        if (canSpawn <= 0) return;

        boolean hasTeam = this.getPersistentData().contains("gman_battle_team");
        int teamNum = hasTeam ? this.getPersistentData().getInt("gman_battle_team") : -1;
        boolean inBattle = this.getTags().contains("gman_battle_unit");
        boolean inInvasion = this.getTags().contains("gman_invasion_unit");
        boolean inSiege = this.getTags().contains(WorldSiegeManager.SIEGE_TAG);

        for (int i = 0; i < canSpawn; i++) {
            AstroEntity minion = ModEntities.ASTRO_INTERCEPTOR.get().create(sl);
            if (minion != null) {
                double ang = (Math.PI * 2.0 * i) / canSpawn + sl.random.nextDouble() * 0.5;
                double sx = this.getX() + Math.cos(ang) * (this.getBbWidth() + 3.0);
                double sy = this.getY() + 1.5;
                double sz = this.getZ() + Math.sin(ang) * (this.getBbWidth() + 3.0);
                minion.moveTo(sx, sy, sz, this.getYRot(), 0.0f);
                if (hasTeam) minion.getPersistentData().putInt("gman_battle_team", teamNum);
                if (inBattle) minion.addTag("gman_battle_unit");
                if (inInvasion) minion.addTag("gman_invasion_unit");
                if (inSiege) {
                    minion.addTag(WorldSiegeManager.SIEGE_TAG);
                    minion.addTag(WorldSiegeManager.SiegeFaction.ASTRO.entityTag);
                }
                minion.setTarget(this.getTarget());
                sl.addFreshEntity(minion);
                S2CSpawnEffectPacket.send(sl, EffectKind.SUMMON_PILLAR,
                        new Vec3(sx, sy - 1.0, sz), this.getYRot(), 1.8f, kind.accentColor, 26);
            }
        }
        GManSounds.playDash(this, true);
    }

    private static final class AstroCombatGoal extends Goal {
        private final AstroEntity mob;
        private int primaryCd = 20;
        private int specialCd = 110;
        private int strafeDir = 1;
        private int strafeSwapTick = 0;

        AstroCombatGoal(AstroEntity mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = mob.getTarget();
            return target != null && target.isAlive() && !mob.isFriendlyTo(target);
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void start() {
            primaryCd = 20;
            specialCd = 100;
            strafeDir = mob.getRandom().nextBoolean() ? 1 : -1;
        }

        @Override
        public void tick() {
            LivingEntity target = mob.getTarget();
            if (target == null || !(mob.level() instanceof ServerLevel sl)) return;
            if (mob.hasRestriction() && !mob.isWithinRestriction()) return;

            mob.getLookControl().setLookAt(target, 30.0f, 30.0f);
            strafeSwapTick++;
            if (strafeSwapTick > 70) {
                strafeSwapTick = 0;
                strafeDir = -strafeDir;
            }

            Vec3 toTarget = target.position().subtract(mob.position());
            double horizDist = Math.hypot(toTarget.x, toTarget.z);
            double desiredY = target.getY() + mob.kind.hoverHeight;

            Vec3 fwd = horizDist > 0.1
                    ? new Vec3(toTarget.x / horizDist, 0, toTarget.z / horizDist)
                    : new Vec3(1, 0, 0);
            Vec3 right = new Vec3(-fwd.z, 0, fwd.x).scale(strafeDir);

            double approachFactor = 0.0;
            if (horizDist > mob.kind.preferredDist + 5.0) approachFactor = 1.0;
            else if (horizDist < Math.max(6.0, mob.kind.preferredDist - 5.0)) approachFactor = -0.65;

            Vec3 goalPos = mob.position()
                    .add(fwd.scale(approachFactor * 10.0))
                    .add(right.scale(8.0));
            mob.getMoveControl().setWantedPosition(goalPos.x, desiredY, goalPos.z, 1.0);

            if (primaryCd > 0) primaryCd--;
            if (specialCd > 0) specialCd--;

            if (mob.hasLineOfSight(target)) {
                if (primaryCd <= 0 && horizDist < mob.kind.followRange) {
                    executePrimary(sl, target);
                }
                if (specialCd <= 0 && horizDist < mob.kind.followRange * 0.9) {
                    executeSpecial(sl, target);
                }
            }
        }

        private int scaleCd(int base) {
            return mob.isPhase2() ? Math.max(12, Math.round(base * 0.72f)) : base;
        }

        private void executePrimary(ServerLevel sl, LivingEntity target) {
            mob.triggerAttackAnim(18);
            switch (mob.kind) {
                case INTERCEPTOR -> {
                    mob.shootOrbAt(target, OrbType.ORANGE, 0.85f, -0.05f);
                    mob.shootOrbAt(target, OrbType.ORANGE, 0.85f, 0.05f);
                    GManSounds.playStun(sl, mob.getX(), mob.getEyeY(), mob.getZ());
                    primaryCd = scaleCd(34);
                }
                case BASTION -> {
                    Bastion.fire(sl, mob, mob.yBodyRot, mob.kind.renderScale * Bastion.RAW_HEIGHT,
                            target.getBoundingBox().getCenter(), 1.4f, false);
                    primaryCd = scaleCd(32);
                }
                case OBLITERATOR -> {
                    mob.fireWingCannons(sl, target);
                    GManSounds.playExplode(sl, mob.getX(), mob.getEyeY(), mob.getZ());
                    primaryCd = scaleCd(46);
                }
                case CARRIER -> {
                    mob.shootOrbAt(target, OrbType.CRIMSON, 1.2f, -0.08f);
                    mob.shootOrbAt(target, OrbType.ORANGE, 1.2f, 0.08f);
                    GManSounds.playExplode(sl, mob.getX(), mob.getEyeY(), mob.getZ());
                    primaryCd = scaleCd(44);
                }
                case PRISM, WALKER, SENTRY -> {
                    int count = mob.kind == AstroKind.PRISM ? 5 : 2;
                    for (int i = 0; i < count; i++) {
                        mob.shootOrbAt(target, mob.kind.primaryOrb, 1.0f, (i - (count - 1) * 0.5f) * 0.13f);
                    }
                    primaryCd = scaleCd(mob.kind == AstroKind.WALKER ? 40 : 32);
                }
                case DUCHESS, TITAN_DUCHESS, WATCHMAN, REAPER -> {
                    Vec3 start = mob.getEyePosition(1.0f);
                    Vec3 end = target.getEyePosition(1.0f);
                    boolean isTitan = mob.kind == AstroKind.TITAN_DUCHESS || mob.kind == AstroKind.WATCHMAN;
                    S2CSpawnEffectPacket.sendLine(sl, EffectKind.BEAM_WHIP, start, end, mob.getYRot(),
                            isTitan ? 1.8f : 1.15f, mob.kind.accentColor, 14);
                    S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, end, mob.getYRot(),
                            isTitan ? 7.5f : 5.0f, mob.kind.accentColor, 12);
                    float dmg = (float) mob.kind.attackDamage * (mob.isPhase2() ? 0.88f : 0.72f);
                    List<LivingEntity> hits = sl.getEntitiesOfClass(LivingEntity.class,
                            AABB.ofSize(end, isTitan ? 7.5 : 5.0, isTitan ? 7.5 : 5.0, isTitan ? 7.5 : 5.0),
                            e -> e != mob && !mob.isFriendlyTo(e) && !WorldSiegeManager.shouldBlockTarget(mob, e));
                    for (LivingEntity e : hits) {
                        e.hurt(sl.damageSources().indirectMagic(mob, mob), dmg);
                        e.setSecondsOnFire(4);
                        Vec3 yank = start.subtract(e.position()).normalize().scale(0.85);
                        e.push(yank.x, 0.55, yank.z);
                        e.hurtMarked = true;
                    }
                    GManSounds.playEmp(sl, end.x, end.y, end.z);
                    primaryCd = scaleCd(isTitan ? 38 : 44);
                }
                case MOTHERSHIP -> {
                    for (int i = -1; i <= 1; i++) {
                        mob.shootOrbAt(target, OrbType.ORANGE, 1.45f, i * 0.14f);
                    }
                    GManSounds.playExplode(sl, mob.getX(), mob.getEyeY(), mob.getZ());
                    primaryCd = scaleCd(52);
                }
            }
        }

        private void executeSpecial(ServerLevel sl, LivingEntity target) {
            mob.triggerAttackAnim(24);
            switch (mob.kind) {
                case WATCHMAN -> {
                    S2CSpawnEffectPacket.send(sl, EffectKind.TV_CONE, mob.getEyePosition(), mob.getYRot(), 20, mob.kind.accentColor, 14);
                    target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50));
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 3));
                    mob.shootOrbAt(target, OrbType.CRIMSON, 1.9f, 0);
                    GManSounds.playRoar(mob);
                    specialCd = scaleCd(95);
                }
                case BASTION -> {
                    if (mob.distanceToSqr(target) <= 100) {
                        Vec3 push = target.position().subtract(mob.position()).normalize();
                        S2CSpawnEffectPacket.send(sl, EffectKind.SLASH_ARC, target.getBoundingBox().getCenter(),
                                mob.getYRot(), 6, 0xFF721E, 10);
                        target.hurt(sl.damageSources().mobAttack(mob), (float) mob.kind.attackDamage);
                        target.push(push.x, 0.6, push.z);
                        target.hurtMarked = true;
                        GManSounds.playSlash(mob);
                    } else {
                        // A second volley at range, with time left for the next recoil animation.
                        executePrimary(sl, target);
                    }
                    specialCd = scaleCd(110);
                }
                case REAPER -> {
                    Vec3 dash = target.position().subtract(mob.position()).normalize().scale(1.7);
                    mob.setDeltaMovement(dash);
                    S2CSpawnEffectPacket.send(sl, EffectKind.SLASH_ARC, target.position(), mob.getYRot(), 6, mob.kind.accentColor, 12);
                    target.hurt(sl.damageSources().mobAttack(mob), (float) mob.kind.attackDamage);
                    target.push(dash.x, 0.65, dash.z);
                    target.hurtMarked = true;
                    specialCd = scaleCd(90);
                }
                case PRISM -> {
                    warpFlank(sl, target, 6);
                    target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 32, 0));
                    specialCd = scaleCd(105);
                }
                case WALKER, SENTRY -> {
                    S2CSpawnEffectPacket.sendLine(sl, EffectKind.BEAM_WHIP, mob.getEyePosition(),
                            target.getEyePosition(), mob.getYRot(), 1.2f, mob.kind.accentColor, 14);
                    target.hurt(sl.damageSources().indirectMagic(mob, mob), (float) mob.kind.attackDamage);
                    specialCd = scaleCd(85);
                }
                case DUCHESS -> {
                    warpFlank(sl, target, 11.0);
                    specialCd = scaleCd(135);
                }
                case TITAN_DUCHESS -> {
                    warpFlank(sl, target, 14.0);
                    S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING,
                            mob.position().add(0, 0.8, 0), mob.getYRot(), mob.isPhase2() ? 20.0f : 16.0f, 0xFF1133, 22);
                    int orbCount = mob.isPhase2() ? 6 : 4;
                    float half = (orbCount - 1) * 0.5f;
                    for (int i = 0; i < orbCount; i++) {
                        mob.shootOrbAt(target, i % 2 == 0 ? OrbType.CRIMSON : OrbType.PURPLE, 1.25f, (i - half) * 0.15f);
                    }
                    GManSounds.playRoar(mob);
                    specialCd = scaleCd(150);
                }
                case MOTHERSHIP -> {
                    fireOrbitalStrike(sl, target.position());
                    if (mob.isPhase2()) {
                        double ang = mob.getRandom().nextDouble() * Math.PI * 2.0;
                        Vec3 offsetHit = target.position().add(Math.cos(ang) * 8.0, 0, Math.sin(ang) * 8.0);
                        fireOrbitalStrike(sl, offsetHit);
                    }
                    mob.deployInterceptors(sl, 2);
                    specialCd = scaleCd(180);
                }
                case CARRIER -> {
                    mob.deployInterceptors(sl, 2);
                    specialCd = scaleCd(170);
                }
                case OBLITERATOR -> {
                    Vec3 p = mob.position();
                    S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, p.add(0, 0.5, 0), mob.getYRot(), 12.0f, 0xFF6611, 18);
                    List<LivingEntity> victims = sl.getEntitiesOfClass(LivingEntity.class,
                            mob.getBoundingBox().inflate(12.0),
                            e -> e != mob && !mob.isFriendlyTo(e) && !WorldSiegeManager.shouldBlockTarget(mob, e));
                    for (LivingEntity e : victims) {
                        e.hurt(sl.damageSources().explosion(mob, mob), 18.0f);
                        Vec3 push = e.position().subtract(p).normalize().scale(1.5);
                        e.push(push.x, 0.7, push.z);
                        e.hurtMarked = true;
                    }
                    GManSounds.playExplode(sl, p.x, p.y, p.z);
                    specialCd = scaleCd(135);
                }
                case INTERCEPTOR -> {
                    // Quick strafing burst
                    Vec3 dash = target.position().subtract(mob.position()).normalize().yRot(0.75f * strafeDir).scale(1.1);
                    mob.setDeltaMovement(dash.x, 0.25, dash.z);
                    S2CSpawnEffectPacket.send(sl, EffectKind.WARP_RING, mob.position(), mob.getYRot(), 2.5f, 0xFF8822, 10);
                    GManSounds.playDash(mob, true);
                    specialCd = scaleCd(110);
                }
            }
        }

        private void fireOrbitalStrike(ServerLevel sl, Vec3 hit) {
            Vec3 sky = hit.add(0, 50.0, 0);
            S2CSpawnEffectPacket.sendLine(sl, EffectKind.ORBITAL_BEAM, sky, hit, mob.getYRot(), 4.5f, 0xFFAA22, 34);
            S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, hit.add(0, 0.3, 0), mob.getYRot(), 20.0f, 0xFF8822, 24);
            List<LivingEntity> victims = sl.getEntitiesOfClass(LivingEntity.class,
                    AABB.ofSize(hit, 22.0, 18.0, 22.0),
                    e -> e != mob && !mob.isFriendlyTo(e) && !WorldSiegeManager.shouldBlockTarget(mob, e));
            for (LivingEntity e : victims) {
                e.hurt(sl.damageSources().indirectMagic(mob, mob), (float) mob.kind.attackDamage);
                e.setSecondsOnFire(6);
                Vec3 push = e.position().subtract(hit).normalize().scale(1.6);
                e.push(push.x, 0.9, push.z);
                e.hurtMarked = true;
            }
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, hit.x, hit.y + 1.0, hit.z, 2, 1.8, 0.8, 1.8, 0);
            GManSounds.playExplode(sl, hit.x, hit.y, hit.z);
        }

        private void warpFlank(ServerLevel sl, LivingEntity target, double dist) {
            Vec3 oldPos = mob.position();
            S2CSpawnEffectPacket.send(sl, EffectKind.WARP_RING, oldPos.add(0, 1.5, 0), mob.getYRot(), 3.8f, mob.kind.accentColor, 14);
            double ang = mob.getRandom().nextDouble() * Math.PI * 2.0;
            double nx = target.getX() + Math.cos(ang) * dist;
            double ny = target.getY() + mob.kind.hoverHeight;
            double nz = target.getZ() + Math.sin(ang) * dist;
            mob.teleportTo(nx, ny, nz);
            S2CSpawnEffectPacket.send(sl, EffectKind.WARP_RING, new Vec3(nx, ny + 1.5, nz), mob.getYRot(), 4.2f, mob.kind.accentColor, 14);
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0));
            GManSounds.playDash(mob, true);
        }
    }
}
