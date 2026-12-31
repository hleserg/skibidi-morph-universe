package com.skibidicraft.gmanmorph.entity;

import com.skibidicraft.gmanmorph.block.AlphaTvBlock;
import com.skibidicraft.gmanmorph.morph.CharacterDef;
import com.skibidicraft.gmanmorph.morph.CharacterRegistry;
import com.skibidicraft.gmanmorph.morph.GManAbilities;
import com.skibidicraft.gmanmorph.morph.GManSounds;
import com.skibidicraft.gmanmorph.morph.MorphManager;
import com.skibidicraft.gmanmorph.network.GManNetwork;
import com.skibidicraft.gmanmorph.network.S2COpenMenuPacket;
import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket;
import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket.EffectKind;
import com.skibidicraft.gmanmorph.portal.CityPortalSavedData;
import com.skibidicraft.gmanmorph.portal.PalaceBattle;
import com.skibidicraft.gmanmorph.portal.PalaceLab;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class BaseNpcEntity extends Mob {
    private static final EntityDataAccessor<String> DATA_FORM_ID =
            SynchedEntityData.defineId(BaseNpcEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> DATA_VISUAL_HEIGHT =
            SynchedEntityData.defineId(BaseNpcEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<String> DATA_ROLE =
            SynchedEntityData.defineId(BaseNpcEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> DATA_STATION_YAW =
            SynchedEntityData.defineId(BaseNpcEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_DANCE_TICKS =
            SynchedEntityData.defineId(BaseNpcEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_POSE_TICKS =
            SynchedEntityData.defineId(BaseNpcEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> DATA_LANDMARK_KEY =
            SynchedEntityData.defineId(BaseNpcEntity.class, EntityDataSerializers.STRING);

    private static final String[] GMAN_CYCLE = {
            "gman_4_0", "gman_1_rage", "gman_1_0", "gman_2_0",
            "gman_3_0", "gman_3_5_dnz", "gman_4_5", "gman_5_0", "titan_astro_duchess"
    };
    private static final String[] SCIENTIST_MORPHS = {
            "scientist_dnz", "scientist_mech_2", "scientist_toilet_3", "scientist_toilet_1", "astro_duchess"
    };
    private static final String[] TITAN_CAMERA_CYCLE = {
            "titan_cameraman_2", "titan_cameraman_astro", "titan_cameraman_1", "titan_cameraman_dnz", "titan_astro_duchess"
    };
    private static final String[] TITAN_TV_CYCLE = {
            "titan_tvman_3", "titan_tvman_2", "titan_tvman_1", "infected_titan_tv", "titan_astro_duchess"
    };
    private static final String[] TITAN_SPEAKER_CYCLE = {
            "titan_speakerman_2", "titan_speakerman_1", "titan_speakerman_craft", "titan_astro_duchess"
    };
    private static final String[] ASTRO_BOSS_CYCLE = {
            "titan_astro_duchess", "astro_juggernaut", "astro_detainer", "astro_mothership",
            "astro_carrier", "astro_duchess", "astro_obliterator"
    };

    private int buildGen = 0;
    @Nullable private BlockPos baseOrigin = null;
    private int ambientCooldown = 60;

    public BaseNpcEntity(EntityType<? extends Mob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.setNoAi(false);
        this.setSilent(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 1000.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_FORM_ID, "gman_4_0");
        this.entityData.define(DATA_VISUAL_HEIGHT, 7.2f);
        this.entityData.define(DATA_ROLE, "gman");
        this.entityData.define(DATA_STATION_YAW, 0.0f);
        this.entityData.define(DATA_DANCE_TICKS, 0);
        this.entityData.define(DATA_POSE_TICKS, 0);
        this.entityData.define(DATA_LANDMARK_KEY, "alpha");
    }

    @Override
    protected void registerGoals() {
        // Stationary animated base character
    }

    public void configure(String formId, float visualHeight, String role, float yaw) {
        this.entityData.set(DATA_FORM_ID, formId == null ? "titan_astro_duchess" : formId);
        this.entityData.set(DATA_VISUAL_HEIGHT, Math.max(1.0f, visualHeight));
        this.entityData.set(DATA_ROLE, role == null ? "assistant" : role);
        this.entityData.set(DATA_STATION_YAW, yaw);
        this.setYRot(yaw);
        this.yRotO = yaw;
        this.yBodyRot = yaw;
        this.yBodyRotO = yaw;
        this.yHeadRot = yaw;
        this.yHeadRotO = yaw;
        this.refreshDimensions();
    }

    public String getFormId() { return this.entityData.get(DATA_FORM_ID); }
    public float getVisualHeight() { return this.entityData.get(DATA_VISUAL_HEIGHT); }
    public String getRole() { return this.entityData.get(DATA_ROLE); }
    public float getStationYaw() { return this.entityData.get(DATA_STATION_YAW); }
    public void face(float yaw) { this.entityData.set(DATA_STATION_YAW, yaw); }
    @Nullable public BlockPos station() { return baseOrigin; }
    public int generation() { return buildGen; }
    public void endBow() { this.entityData.set(DATA_DANCE_TICKS, 0); }
    public boolean stationedAt(BlockPos origin, int generation) {
        return origin != null && origin.equals(baseOrigin) && buildGen == generation;
    }
    public int getDanceTicks() { return this.entityData.get(DATA_DANCE_TICKS); }
    public int getPoseTicks() { return this.entityData.get(DATA_POSE_TICKS); }
    public String getLandmarkKey() { return this.entityData.get(DATA_LANDMARK_KEY); }

    public void triggerDance(int ticks) {
        if (!this.level().isClientSide) {
            this.entityData.set(DATA_DANCE_TICKS, Math.max(getDanceTicks(), ticks));
        }
    }

    public void triggerPose(int ticks) {
        if (!this.level().isClientSide) {
            this.entityData.set(DATA_POSE_TICKS, Math.max(getPoseTicks(), ticks));
        }
    }

    public static void triggerNearbyDance(ServerLevel sl, Vec3 center, double radius, int ticks) {
        AABB box = AABB.ofSize(center, radius * 2.0, radius * 1.5, radius * 2.0);
        for (BaseNpcEntity npc : sl.getEntitiesOfClass(BaseNpcEntity.class, box)) {
            npc.triggerDance(ticks);
        }
    }

    public void setBuildMeta(@Nullable BlockPos origin, int gen) {
        setBuildMeta(origin, gen, "alpha");
    }

    public void setBuildMeta(@Nullable BlockPos origin, int gen, String landmarkKey) {
        this.baseOrigin = origin == null ? null : origin.immutable();
        this.buildGen = gen;
        this.entityData.set(DATA_LANDMARK_KEY, (landmarkKey == null || landmarkKey.isEmpty()) ? "alpha" : landmarkKey);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_VISUAL_HEIGHT.equals(key)) {
            this.refreshDimensions();
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        float vh = getVisualHeight();
        float w = Math.max(0.9f, Math.min(3.2f, vh * 0.42f));
        float h = Math.max(1.2f, vh);
        return EntityDimensions.scalable(w, h);
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        if (PalaceBattle.opponents(this, source.getEntity())) return false;
        return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    public boolean isPushable() { return false; }

    @Override
    protected void doPush(Entity entity) {}

    @Override
    public void push(Entity entity) {}

    @Override
    public void push(double x, double y, double z) {}

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) { return false; }

    @Override
    public boolean isSilent() { return true; }

    @Override
    public boolean canBeLeashed(Player player) { return false; }

    @Override
    public boolean canBreatheUnderwater() { return true; }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && this.level() instanceof ServerLevel sl) {
            if (this.tickCount % 40 == 10 && this.buildGen > 0 && this.baseOrigin != null) {
                CityPortalSavedData data = CityPortalSavedData.get(sl.getServer().overworld());
                String lk = getLandmarkKey();
                if ("alpha".equals(lk)) {
                    if (this.baseOrigin.equals(data.alphaBase) && this.buildGen < data.alphaResetGen) {
                        this.discard();
                        return;
                    }
                } else {
                    CityPortalSavedData.LandmarkRecord rec = data.landmarks.get(lk);
                    if (rec != null && this.baseOrigin.equals(rec.pos) && this.buildGen < rec.resetGen) {
                        this.discard();
                        return;
                    }
                }
            }

            int dt = getDanceTicks();
            if (dt > 0) this.entityData.set(DATA_DANCE_TICKS, dt - 1);
            int pt = getPoseTicks();
            if (pt > 0) this.entityData.set(DATA_POSE_TICKS, pt - 1);

            if (PalaceBattle.isPalaceNpc(this)) {
                if (baseOrigin != null && PalaceBattle.MARSHAL.equals(getRole())) {
                    PalaceBattle.tick(sl, baseOrigin, this);
                } else if (PalaceLab.PROFESSOR.equals(getRole())) {
                    PalaceLab.tick(sl, this);
                }
            } else tickLivingBaseVibes(sl);
        }

        Vec3 dm = this.getDeltaMovement();
        if (dm.x != 0 || dm.z != 0) {
            this.setDeltaMovement(0.0, Math.min(0.0, dm.y), 0.0);
        }
        float yaw = getStationYaw();
        this.yBodyRot = yaw;
        this.yBodyRotO = yaw;
        this.setYRot(yaw);

        Player nearest = PalaceBattle.isPalaceNpc(this) ? null : this.level().getNearestPlayer(this, 18.0);
        float desiredHeadYaw = yaw;
        float desiredPitch = 0.0f;
        if (nearest != null) {
            double dx = nearest.getX() - this.getX();
            double dz = nearest.getZ() - this.getZ();
            double dy = nearest.getEyeY() - (this.getY() + getVisualHeight() * 0.72);
            double horiz = Math.hypot(dx, dz);
            float rawYaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0f;
            float diff = Mth.clamp(Mth.wrapDegrees(rawYaw - yaw), -55.0f, 55.0f);
            desiredHeadYaw = yaw + diff;
            desiredPitch = Mth.clamp((float) -(Mth.atan2(dy, Math.max(0.1, horiz)) * (180.0 / Math.PI)), -28.0f, 28.0f);
        }
        this.yHeadRot = this.yHeadRot + Mth.wrapDegrees(desiredHeadYaw - this.yHeadRot) * 0.14f;
        this.setXRot(this.getXRot() + (desiredPitch - this.getXRot()) * 0.14f);
    }

    private void tickLivingBaseVibes(ServerLevel sl) {
        Player near = sl.getNearestPlayer(this, 22.0);
        if (near == null) return;

        String role = getRole();
        String lk = getLandmarkKey();
        double vh = getVisualHeight();
        int phase = (this.tickCount + this.getId() * 13);

        // Ambient visual particles (gentle, low-count, high personality)
        if (getDanceTicks() > 0 && phase % 7 == 0) {
            sl.sendParticles(ParticleTypes.NOTE, this.getX(), this.getY() + vh + 0.35, this.getZ(),
                    1, 0.5, 0.25, 0.5, 1.0);
        } else if ("holy_meme".equals(role) && phase % 12 == 0) {
            sl.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + vh * 0.65, this.getZ(),
                    2, 0.9, 0.8, 0.9, 0.02);
        } else if ("ep1_skibidi".equals(role) && phase % 16 == 0) {
            sl.sendParticles(ParticleTypes.NOTE, this.getX(), this.getY() + vh + 0.25, this.getZ(),
                    1, 0.3, 0.15, 0.3, 0.5);
        } else if ("pov_camera".equals(role) && phase % 35 == 0) {
            sl.sendParticles(ParticleTypes.CRIT, this.getX(), this.getY() + vh + 0.2, this.getZ(),
                    2, 0.25, 0.1, 0.25, 0.05);
        } else if ("secret_agent".equals(role) && phase % 14 == 0) {
            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY() + 1.0, this.getZ(),
                    2, 0.55, 0.7, 0.55, 0.04);
        } else if ("titan_speaker".equals(role) && phase % 14 == 0) {
            sl.sendParticles(ParticleTypes.NOTE, this.getX(), this.getY() + vh * 0.7, this.getZ(),
                    2, 1.5, 0.8, 1.5, 0.8);
        } else if ("titan_camera".equals(role) && phase % 18 == 0) {
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + vh * 0.75, this.getZ(),
                    3, 1.3, 0.7, 1.3, 0.06);
        } else if ("titan_tv".equals(role) && phase % 14 == 0) {
            sl.sendParticles(ParticleTypes.REVERSE_PORTAL, this.getX(), this.getY() + vh * 0.5, this.getZ(),
                    4, 1.4, 1.0, 1.4, 0.05);
        } else if ("astro_boss".equals(role) && phase % 16 == 0) {
            sl.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + vh * 0.45, this.getZ(),
                    2, 1.2, 0.6, 1.2, 0.02);
        } else if ("gman".equals(role) && phase % 22 == 0) {
            sl.sendParticles(ParticleTypes.WAX_ON, this.getX(), this.getY() + vh * 0.65, this.getZ(),
                    2, 1.1, 0.7, 1.1, 0.03);
        } else if ("cathedral".equals(lk) && "assistant".equals(role) && phase % 28 == 0) {
            sl.sendParticles(ParticleTypes.NOTE, this.getX(), this.getY() + vh + 0.2, this.getZ(),
                    1, 0.25, 0.1, 0.25, 0.2);
        }

        // Periodic authentic Skibidi sounds & animated poses (anti-spam per-entity cooldown)
        ambientCooldown--;
        if (ambientCooldown > 0) return;

        int rnd = this.random.nextInt(90);
        if ("holy_meme".equals(role)) {
            GManSounds.playHolyChoir(sl, this.getX(), this.getY() + 2.0, this.getZ(), 0.8f);
            sl.playSound(null, this.getX(), this.getY() + 2.0, this.getZ(),
                    SoundEvents.BELL_BLOCK, SoundSource.AMBIENT, 0.65f, 0.85f);
            triggerNearbyDance(sl, this.position(), 15.0, 55);
            ambientCooldown = 145 + rnd;
        } else if ("ep1_skibidi".equals(role)) {
            GManSounds.playSkibidiSong(sl, this.getX(), this.getY() + 1.0, this.getZ(), 0.75f, 1.05f);
            triggerDance(50);
            sl.sendParticles(ParticleTypes.SPLASH, this.getX(), this.getY() + 0.9, this.getZ(),
                    8, 0.4, 0.3, 0.4, 0.1);
            ambientCooldown = 105 + rnd;
        } else if ("secret_agent".equals(role)) {
            GManSounds.playGlitch(sl, this.getX(), this.getY() + 1.0, this.getZ(), this.random.nextInt(3), 0.6f);
            ambientCooldown = 140 + rnd;
        } else if ("titan_speaker".equals(role)) {
            GManSounds.playSpeakerBass(sl, this.getX(), this.getY() + 2.0, this.getZ(), this.random.nextInt(4), 0.8f);
            triggerPose(30);
            triggerNearbyDance(sl, this.position(), 18.0, 70);
            S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING,
                    this.position().add(0, 0.4, 0), 0.0f, 11.0f, 0xFF3344, 18);
            ambientCooldown = 120 + rnd;
        } else if ("titan_camera".equals(role)) {
            GManSounds.playCameraHorn(sl, this.getX(), this.getY() + 2.0, this.getZ(), 0.65f);
            triggerPose(35);
            ambientCooldown = 175 + rnd;
        } else if ("titan_tv".equals(role)) {
            GManSounds.playTvHum(sl, this.getX(), this.getY() + 2.0, this.getZ(), 0.7f);
            triggerPose(35);
            ambientCooldown = 145 + rnd;
        } else if ("gman".equals(role)) {
            GManSounds.playSkibidiSong(sl, this.getX(), this.getY() + 2.0, this.getZ(), 0.7f, 0.78f);
            triggerPose(35);
            ambientCooldown = 165 + rnd;
        } else if ("scientist".equals(role)) {
            GManSounds.playScientist(sl, this.getX(), this.getY() + 1.5, this.getZ(), 0.65f);
            triggerPose(30);
            ambientCooldown = 185 + rnd;
        } else if ("astro_boss".equals(role)) {
            GManSounds.playAstroHum(sl, this.getX(), this.getY() + 2.0, this.getZ(), this.random.nextInt(3), 0.65f);
            triggerPose(30);
            ambientCooldown = 155 + rnd;
        } else if ("soviet_officer".equals(role)) {
            GManSounds.playScientist(sl, this.getX(), this.getY() + 1.5, this.getZ(), 0.55f);
            triggerPose(28);
            ambientCooldown = 210 + rnd;
        } else if ("soviet_guard".equals(role)) {
            ambientCooldown = 230 + rnd;
        } else {
            ambientCooldown = 240 + rnd;
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        Vec3 dm = this.getDeltaMovement();
        this.setDeltaMovement(0.0, Math.min(0.0, dm.y), 0.0);
    }

    private static CharacterDef firstAvailable(String... ids) {
        for (String id : ids) {
            CharacterDef d = CharacterRegistry.byIdOrNull(id);
            if (d != null && d.isAvailable()) return d;
        }
        return CharacterRegistry.byId("titan_astro_duchess");
    }

    private static List<CharacterDef> availableCycle(String[] ids) {
        List<CharacterDef> list = new ArrayList<>();
        for (String id : ids) {
            CharacterDef d = CharacterRegistry.byIdOrNull(id);
            if (d != null && d.isAvailable()) list.add(d);
        }
        if (list.isEmpty()) {
            list.add(CharacterRegistry.byId("titan_astro_duchess"));
        }
        return list;
    }

    private void handleCycleOrMorph(ServerPlayer sp, String[] pool, int ringColor, String prefix) {
        triggerPose(40);
        if (this.level() instanceof ServerLevel sl) {
            triggerNearbyDance(sl, this.position(), 14.0, 80);
        }
        if (sp.isShiftKeyDown()) {
            List<CharacterDef> cycle = availableCycle(pool);
            int idx = 0;
            for (int i = 0; i < cycle.size(); i++) {
                if (cycle.get(i).id.equals(getFormId())) {
                    idx = (i + 1) % cycle.size();
                    break;
                }
            }
            CharacterDef next = cycle.get(idx);
            this.entityData.set(DATA_FORM_ID, next.id);
            this.setCustomName(Component.literal(prefix).append(next.displayName()));
            this.setCustomNameVisible(true);
            if (this.level() instanceof ServerLevel sl) {
                S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING,
                        this.position().add(0, 0.35, 0), getStationYaw(), 8.0f, ringColor, 20);
            }
            GManSounds.playMorph(sp, next);
            sp.displayClientMessage(Component.translatable("msg.gman_morph.alpha_gman_cycle", next.displayName()), true);
        } else {
            CharacterDef def = CharacterRegistry.byIdOrNull(getFormId());
            if (def == null || !def.isAvailable()) {
                def = firstAvailable(pool);
            }
            MorphManager.setForm(sp, def, true);
            if (this.level() instanceof ServerLevel sl) {
                S2CSpawnEffectPacket.send(sl, EffectKind.WARP_RING,
                        sp.position().add(0, 1.5, 0), sp.getYRot(), 3.8f, ringColor, 16);
            }
            sp.displayClientMessage(Component.translatable("msg.gman_morph.alpha_gman_morph", def.displayName()), true);
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (PalaceBattle.isPalaceNpc(this)) {
            if (!PalaceLab.PROFESSOR.equals(getRole())) return InteractionResult.PASS;
            if (player instanceof ServerPlayer sp && hand == InteractionHand.MAIN_HAND) PalaceLab.start(sp, this);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!this.level().isClientSide && player instanceof ServerPlayer sp && this.level() instanceof ServerLevel sl) {
            String role = getRole();
            if ("gman".equals(role)) {
                handleCycleOrMorph(sp, GMAN_CYCLE, 0xFFD93D, "★ ");
            } else if ("titan_camera".equals(role)) {
                GManSounds.playCameraHorn(sl, this.getX(), this.getY() + 2.0, this.getZ(), 0.95f);
                handleCycleOrMorph(sp, TITAN_CAMERA_CYCLE, 0x33BBFF, "§b★ ");
            } else if ("titan_tv".equals(role)) {
                GManSounds.playTvWarp(sl, this.getX(), this.getY() + 2.0, this.getZ(), 0.95f);
                handleCycleOrMorph(sp, TITAN_TV_CYCLE, 0xBB55FF, "§d★ ");
            } else if ("titan_speaker".equals(role)) {
                GManSounds.playSpeakerBass(sl, this.getX(), this.getY() + 2.0, this.getZ(), this.random.nextInt(4), 1.0f);
                handleCycleOrMorph(sp, TITAN_SPEAKER_CYCLE, 0xFF3344, "§c★ ");
            } else if ("astro_boss".equals(role)) {
                GManSounds.playAstroHum(sl, this.getX(), this.getY() + 2.0, this.getZ(), this.random.nextInt(3), 0.95f);
                handleCycleOrMorph(sp, ASTRO_BOSS_CYCLE, 0xFF6622, "§6★ ");
            } else if ("holy_meme".equals(role)) {
                CharacterDef def = firstAvailable(getFormId(), "holy_toilet", "angel_toilet", "gman_1_0", "titan_astro_duchess");
                MorphManager.setForm(sp, def, true);
                GManSounds.playHolyChoir(sl, this.getX(), this.getY() + 1.5, this.getZ(), 1.1f);
                sl.playSound(null, this.getX(), this.getY() + 1.5, this.getZ(),
                        SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.5f, 0.9f);
                triggerNearbyDance(sl, this.position(), 18.0, 120);
                S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING,
                        this.position().add(0, 0.35, 0), 0.0f, 10.0f, 0xFFDD44, 24);
                sp.displayClientMessage(Component.translatable("msg.gman_morph.meme_holy"), true);
            } else if ("ep1_skibidi".equals(role)) {
                CharacterDef def = firstAvailable(getFormId(), "skibidi_toilet", "big_toilet", "astro_interceptor");
                MorphManager.setForm(sp, def, true);
                GManSounds.playSkibidiSong(sl, this.getX(), this.getY() + 1.0, this.getZ(), 1.05f, 1.08f);
                triggerDance(120);
                sl.sendParticles(ParticleTypes.SPLASH, this.getX(), this.getY() + 0.8, this.getZ(), 14, 0.5, 0.4, 0.5, 0.15);
                sp.displayClientMessage(Component.translatable("msg.gman_morph.meme_ep1"), true);
            } else if ("pov_camera".equals(role)) {
                CharacterDef def = firstAvailable(getFormId(), "cameraman", "plungerman", "astro_interceptor");
                MorphManager.setForm(sp, def, true);
                GManSounds.playPlunger(sl, this.getX(), this.getY() + 1.0, this.getZ(), 0.95f);
                sp.displayClientMessage(Component.translatable("msg.gman_morph.meme_pov"), true);
            } else if ("secret_agent".equals(role)) {
                GManSounds.playGlitch(sl, this.getX(), this.getY() + 1.0, this.getZ(), this.random.nextInt(3), 1.0f);
                if (sp.isShiftKeyDown()) {
                    CharacterDef def = firstAvailable("glitch_toilet", "tv_woman", "astro_duchess");
                    MorphManager.setForm(sp, def, true);
                    GManAbilities.giveFunKit(sp);
                    sp.displayClientMessage(Component.translatable("msg.gman_morph.secret_agent_gift", def.displayName()), true);
                } else {
                    triggerDance(60);
                    S2CSpawnEffectPacket.send(sl, EffectKind.WARP_RING,
                            this.position().add(0, 1.2, 0), sp.getYRot(), 3.6f, 0x33FF66, 20);
                    sp.displayClientMessage(Component.translatable("msg.gman_morph.meme_secret_agent"), true);
                }
            } else if ("soviet_officer".equals(role)) {
                GManSounds.playSovietSiren(sl, this.position(), 0);
                triggerPose(40);
                if (sp.isShiftKeyDown()) {
                    com.skibidicraft.gmanmorph.nuke.NukeMissileManager.giveObserverKit(sp);
                } else {
                    sp.displayClientMessage(Component.translatable("msg.gman_morph.soviet_officer_line"), true);
                }
            } else if ("soviet_guard".equals(role)) {
                triggerPose(30);
                sp.displayClientMessage(Component.translatable("msg.gman_morph.soviet_guard_line"), true);
            } else if ("scientist".equals(role)) {
                GManSounds.playScientist(sl, this.getX(), this.getY() + 1.5, this.getZ(), 0.9f);
                triggerPose(35);
                if (sp.isShiftKeyDown()) {
                    CharacterDef def = firstAvailable(SCIENTIST_MORPHS);
                    MorphManager.setForm(sp, def, true);
                    sp.displayClientMessage(Component.translatable("msg.gman_morph.alpha_gman_morph", def.displayName()), true);
                } else {
                    BlockPos base = this.blockPosition();
                    BlockPos foundTv = null;
                    double bestDist = Double.MAX_VALUE;
                    for (BlockPos p : BlockPos.betweenClosed(base.offset(-6, -8, -4), base.offset(6, 2, 4))) {
                        if (sl.getBlockState(p).getBlock() instanceof AlphaTvBlock) {
                            double ds = p.distSqr(base);
                            if (ds < bestDist) {
                                bestDist = ds;
                                foundTv = p.immutable();
                            }
                        }
                    }
                    if (foundTv != null) {
                        AlphaTvBlock.TvChannel next = AlphaTvBlock.cycleConnectedTv(sl, foundTv, null);
                        if (next != null) {
                            Component chName = Component.translatable("msg.gman_morph.tv_channel_" + next.getSerializedName());
                            sp.displayClientMessage(Component.translatable("msg.gman_morph.scientist_tv_line", chName), true);
                        }
                    } else {
                        sl.playSound(null, this.getX(), this.getY() + 1.0, this.getZ(),
                                SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.NEUTRAL, 0.9f, 1.1f);
                        sp.displayClientMessage(Component.translatable("msg.gman_morph.scientist_no_tv"), true);
                    }
                }
            } else {
                CharacterDef def = CharacterRegistry.byIdOrNull(getFormId());
                if (def != null && def.isAvailable()) {
                    MorphManager.setForm(sp, def, true);
                    triggerDance(80);
                    sp.displayClientMessage(Component.translatable("msg.gman_morph.alpha_gman_morph", def.displayName()), true);
                } else {
                    GManNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new S2COpenMenuPacket());
                }
            }
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("FormId", getFormId());
        tag.putFloat("VisualHeight", getVisualHeight());
        tag.putString("Role", getRole());
        tag.putFloat("StationYaw", getStationYaw());
        tag.putInt("BuildGen", this.buildGen);
        tag.putString("LandmarkKey", getLandmarkKey());
        if (this.baseOrigin != null) {
            tag.putLong("BaseOrigin", this.baseOrigin.asLong());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("FormId")) this.entityData.set(DATA_FORM_ID, tag.getString("FormId"));
        if (tag.contains("VisualHeight")) this.entityData.set(DATA_VISUAL_HEIGHT, Math.max(1.0f, tag.getFloat("VisualHeight")));
        if (tag.contains("Role")) this.entityData.set(DATA_ROLE, tag.getString("Role"));
        if (tag.contains("StationYaw")) this.entityData.set(DATA_STATION_YAW, tag.getFloat("StationYaw"));
        if (tag.contains("BuildGen")) this.buildGen = tag.getInt("BuildGen");
        if (tag.contains("LandmarkKey")) this.entityData.set(DATA_LANDMARK_KEY, tag.getString("LandmarkKey"));
        if (tag.contains("BaseOrigin")) this.baseOrigin = BlockPos.of(tag.getLong("BaseOrigin"));
        this.refreshDimensions();
    }
}
