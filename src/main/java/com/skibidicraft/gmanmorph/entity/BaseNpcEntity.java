package com.skibidicraft.gmanmorph.entity;

import com.skibidicraft.gmanmorph.block.AlphaTvBlock;
import com.skibidicraft.gmanmorph.morph.CharacterDef;
import com.skibidicraft.gmanmorph.morph.CharacterRegistry;
import com.skibidicraft.gmanmorph.morph.GManSounds;
import com.skibidicraft.gmanmorph.morph.MorphManager;
import com.skibidicraft.gmanmorph.network.GManNetwork;
import com.skibidicraft.gmanmorph.network.S2COpenMenuPacket;
import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket;
import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket.EffectKind;
import com.skibidicraft.gmanmorph.portal.CityPortalSavedData;
import net.minecraft.core.BlockPos;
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

    private float stationYaw = 0.0f;
    private int buildGen = 0;
    @Nullable private BlockPos baseOrigin = null;
    private String landmarkKey = "alpha";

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
    }

    @Override
    protected void registerGoals() {
        // Stationary animated base character
    }

    public void configure(String formId, float visualHeight, String role, float yaw) {
        this.entityData.set(DATA_FORM_ID, formId == null ? "titan_astro_duchess" : formId);
        this.entityData.set(DATA_VISUAL_HEIGHT, Math.max(1.0f, visualHeight));
        this.entityData.set(DATA_ROLE, role == null ? "assistant" : role);
        this.stationYaw = yaw;
        this.setYRot(yaw);
        this.yRotO = yaw;
        this.yBodyRot = yaw;
        this.yBodyRotO = yaw;
        this.yHeadRot = yaw;
        this.yHeadRotO = yaw;
        this.refreshDimensions();
    }

    public String getFormId() {
        return this.entityData.get(DATA_FORM_ID);
    }

    public float getVisualHeight() {
        return this.entityData.get(DATA_VISUAL_HEIGHT);
    }

    public String getRole() {
        return this.entityData.get(DATA_ROLE);
    }

    public float getStationYaw() {
        return this.stationYaw;
    }

    public void setBuildMeta(@Nullable BlockPos origin, int gen) {
        setBuildMeta(origin, gen, "alpha");
    }

    public void setBuildMeta(@Nullable BlockPos origin, int gen, String landmarkKey) {
        this.baseOrigin = origin == null ? null : origin.immutable();
        this.buildGen = gen;
        this.landmarkKey = (landmarkKey == null || landmarkKey.isEmpty()) ? "alpha" : landmarkKey;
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
        return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
        // Stationary
    }

    @Override
    public void push(Entity entity) {
        // Stationary
    }

    @Override
    public void push(double x, double y, double z) {
        // Stationary
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public boolean isSilent() {
        return true;
    }

    @Override
    public boolean canBeLeashed(Player player) {
        return false;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && this.tickCount % 40 == 10
                && this.buildGen > 0 && this.baseOrigin != null
                && this.level() instanceof ServerLevel sl) {
            CityPortalSavedData data = CityPortalSavedData.get(sl.getServer().overworld());
            if ("alpha".equals(this.landmarkKey)) {
                if (this.baseOrigin.equals(data.alphaBase) && this.buildGen < data.alphaResetGen) {
                    this.discard();
                    return;
                }
            } else {
                CityPortalSavedData.LandmarkRecord rec = data.landmarks.get(this.landmarkKey);
                if (rec != null && this.baseOrigin.equals(rec.pos) && this.buildGen < rec.resetGen) {
                    this.discard();
                    return;
                }
            }
        }
        Vec3 dm = this.getDeltaMovement();
        if (dm.x != 0 || dm.z != 0) {
            this.setDeltaMovement(0.0, Math.min(0.0, dm.y), 0.0);
        }
        this.yBodyRot = this.stationYaw;
        this.yBodyRotO = this.stationYaw;
        this.setYRot(this.stationYaw);

        Player nearest = this.level().getNearestPlayer(this, 16.0);
        float desiredHeadYaw = this.stationYaw;
        float desiredPitch = 0.0f;
        if (nearest != null) {
            double dx = nearest.getX() - this.getX();
            double dz = nearest.getZ() - this.getZ();
            double dy = nearest.getEyeY() - (this.getY() + getVisualHeight() * 0.72);
            double horiz = Math.hypot(dx, dz);
            float rawYaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0f;
            float diff = Mth.clamp(Mth.wrapDegrees(rawYaw - this.stationYaw), -55.0f, 55.0f);
            desiredHeadYaw = this.stationYaw + diff;
            desiredPitch = Mth.clamp((float) -(Mth.atan2(dy, Math.max(0.1, horiz)) * (180.0 / Math.PI)), -28.0f, 28.0f);
        }
        this.yHeadRot = this.yHeadRot + Mth.wrapDegrees(desiredHeadYaw - this.yHeadRot) * 0.14f;
        this.setXRot(this.getXRot() + (desiredPitch - this.getXRot()) * 0.14f);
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
                        this.position().add(0, 0.35, 0), this.stationYaw, 8.0f, ringColor, 20);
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
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!this.level().isClientSide && player instanceof ServerPlayer sp) {
            String role = getRole();
            if ("gman".equals(role)) {
                handleCycleOrMorph(sp, GMAN_CYCLE, 0xFFD93D, "★ ");
            } else if ("titan_camera".equals(role)) {
                handleCycleOrMorph(sp, TITAN_CAMERA_CYCLE, 0x33BBFF, "§b★ ");
            } else if ("titan_tv".equals(role)) {
                handleCycleOrMorph(sp, TITAN_TV_CYCLE, 0xBB55FF, "§d★ ");
            } else if ("titan_speaker".equals(role)) {
                handleCycleOrMorph(sp, TITAN_SPEAKER_CYCLE, 0xFF3344, "§c★ ");
            } else if ("astro_boss".equals(role)) {
                handleCycleOrMorph(sp, ASTRO_BOSS_CYCLE, 0xFF6622, "§6★ ");
            } else if ("holy_meme".equals(role)) {
                CharacterDef def = firstAvailable(getFormId(), "holy_toilet", "angel_toilet", "gman_1_0", "titan_astro_duchess");
                MorphManager.setForm(sp, def, true);
                this.level().playSound(null, this.getX(), this.getY() + 1.5, this.getZ(),
                        SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.6f, 0.9f);
                if (this.level() instanceof ServerLevel sl) {
                    S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING,
                            this.position().add(0, 0.35, 0), 0.0f, 10.0f, 0xFFDD44, 24);
                }
                sp.displayClientMessage(Component.translatable("msg.gman_morph.meme_holy"), true);
            } else if ("ep1_skibidi".equals(role)) {
                CharacterDef def = firstAvailable(getFormId(), "skibidi_toilet", "big_toilet", "astro_interceptor");
                MorphManager.setForm(sp, def, true);
                this.level().playSound(null, this.getX(), this.getY() + 1.0, this.getZ(),
                        SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.NEUTRAL, 1.2f, 1.25f);
                sp.displayClientMessage(Component.translatable("msg.gman_morph.meme_ep1"), true);
            } else if ("pov_camera".equals(role)) {
                CharacterDef def = firstAvailable(getFormId(), "cameraman", "plungerman", "astro_interceptor");
                MorphManager.setForm(sp, def, true);
                this.level().playSound(null, this.getX(), this.getY() + 1.0, this.getZ(),
                        SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.NEUTRAL, 1.0f, 1.0f);
                sp.displayClientMessage(Component.translatable("msg.gman_morph.meme_pov"), true);
            } else if ("secret_agent".equals(role)) {
                if (sp.isShiftKeyDown()) {
                    CharacterDef def = firstAvailable("glitch_toilet", "tv_woman", "astro_duchess");
                    MorphManager.setForm(sp, def, true);
                    sp.displayClientMessage(Component.translatable("msg.gman_morph.alpha_gman_morph", def.displayName()), true);
                } else {
                    this.level().playSound(null, this.getX(), this.getY() + 1.0, this.getZ(),
                            SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, 1.1f, 0.75f);
                    if (this.level() instanceof ServerLevel sl) {
                        S2CSpawnEffectPacket.send(sl, EffectKind.WARP_RING,
                                this.position().add(0, 1.2, 0), sp.getYRot(), 3.6f, 0x33FF66, 20);
                    }
                    sp.displayClientMessage(Component.translatable("msg.gman_morph.meme_secret_agent"), true);
                }
            } else if ("scientist".equals(role)) {
                if (sp.isShiftKeyDown()) {
                    CharacterDef def = firstAvailable(SCIENTIST_MORPHS);
                    MorphManager.setForm(sp, def, true);
                    sp.displayClientMessage(Component.translatable("msg.gman_morph.alpha_gman_morph", def.displayName()), true);
                } else {
                    BlockPos base = this.blockPosition();
                    BlockPos foundTv = null;
                    double bestDist = Double.MAX_VALUE;
                    for (BlockPos p : BlockPos.betweenClosed(base.offset(-6, -8, -4), base.offset(6, 2, 4))) {
                        if (this.level().getBlockState(p).getBlock() instanceof AlphaTvBlock) {
                            double ds = p.distSqr(base);
                            if (ds < bestDist) {
                                bestDist = ds;
                                foundTv = p.immutable();
                            }
                        }
                    }
                    if (foundTv != null) {
                        AlphaTvBlock.TvChannel next = AlphaTvBlock.cycleConnectedTv(this.level(), foundTv, null);
                        if (next != null) {
                            Component chName = Component.translatable("msg.gman_morph.tv_channel_" + next.getSerializedName());
                            sp.displayClientMessage(Component.translatable("msg.gman_morph.scientist_tv_line", chName), true);
                        }
                    } else {
                        this.level().playSound(null, this.getX(), this.getY() + 1.0, this.getZ(),
                                SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.NEUTRAL, 0.9f, 1.1f);
                        sp.displayClientMessage(Component.translatable("msg.gman_morph.scientist_no_tv"), true);
                    }
                }
            } else {
                CharacterDef def = CharacterRegistry.byIdOrNull(getFormId());
                if (def != null && def.isAvailable()) {
                    MorphManager.setForm(sp, def, true);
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
        tag.putFloat("StationYaw", this.stationYaw);
        tag.putInt("BuildGen", this.buildGen);
        tag.putString("LandmarkKey", this.landmarkKey);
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
        if (tag.contains("StationYaw")) this.stationYaw = tag.getFloat("StationYaw");
        if (tag.contains("BuildGen")) this.buildGen = tag.getInt("BuildGen");
        if (tag.contains("LandmarkKey")) this.landmarkKey = tag.getString("LandmarkKey");
        if (tag.contains("BaseOrigin")) this.baseOrigin = BlockPos.of(tag.getLong("BaseOrigin"));
        this.refreshDimensions();
    }
}
