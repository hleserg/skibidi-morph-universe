package com.skibidicraft.gmanmorph.morph;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class MorphState {
    public String formId = "human";
    public SizeTier sizeTier = SizeTier.AUTO;
    public int activeSlot = 0; // 0..3 for empty-hand RMB & radial wheel
    public int modeIndex = 0;  // 0..2 for orb color or TV screen color
    public boolean breakBlocks = false;
    public boolean evolutionMode = false;
    public int coreEnergy = 0; // 0..100 for Evolution Mode

    // Transient synced state
    public int holdSlot = -1; // -1 = not holding, 0..3 = holding continuous skill
    public int ultBeamTicks = 0;
    public int ultBeamColor = 0xFFE94D;
    public int shieldTicks = 0;
    public int shieldMaxTicks = 100;
    public int shieldColor = 0xFFD93D;
    public int dashTicks = 0;
    public int dashColor = 0xFFD93D;
    public int rageTicks = 0;
    public int attackAnimTicks = 0;

    public final int[] slotCooldown = new int[4];
    public final int[] slotCooldownMax = new int[]{20, 20, 80, 200};

    // Synced special combat states (visible on HUD status pills & 1st-person weapon!)
    public int lassoTicks = 0;
    public int deflectTicks = 0;
    public int tvDroneTicks = 0;
    public int killStreak = 0;

    // Server-only transient
    public boolean wasGrantedFlight = false;
    public boolean holdFromItem = false;
    public int holdPulseTicks = 0;
    public int meleeCooldown = 0;
    public int holdSoundTick = 0;
    public int shieldSoundTick = 0;
    public int syncTick = 0;

    // v3.0+ Signature Mechanics & Titan Game Feel (server-only backing fields)
    public int lassoTargetId = -1;
    @Nullable public Vec3 tvDronePos = null;
    public int tvDroneColor = 0xFF2233;
    @Nullable public UUID decoyUuid = null;
    public int decoyTicks = 0;
    public double stepDistAccum = 0.0;
    public double lastStepX = Double.NaN;
    public double lastStepZ = Double.NaN;
    public boolean wasOnGround = true;
    public float peakFallDist = 0.0f;
    public long lastKillMs = 0L;

    public CharacterDef def() {
        return CharacterRegistry.byId(formId);
    }

    public boolean isMorphed() {
        return def().isMorphed();
    }

    public boolean isHoldingSkill() {
        return holdSlot >= 0 && holdSlot < 4;
    }

    public boolean isFiringBeam() {
        if (ultBeamTicks > 0) return true;
        if (holdSlot >= 0 && holdSlot < 4) {
            if (!isMorphed()) return true;
            SkillSpec sk = def().skill(holdSlot);
            return sk != null && (sk.type == AbilityType.LASER_BEAM || sk.type == AbilityType.ACID_STREAM);
        }
        return false;
    }

    public boolean isUsingTvScreen() {
        if (holdSlot >= 0 && holdSlot < 4 && isMorphed()) {
            SkillSpec sk = def().skill(holdSlot);
            return sk != null && sk.type == AbilityType.TV_SCREEN;
        }
        return false;
    }

    public boolean isUsingVacuum() {
        if (holdSlot >= 0 && holdSlot < 4 && isMorphed()) {
            SkillSpec sk = def().skill(holdSlot);
            return sk != null && sk.type == AbilityType.VACUUM_PULL;
        }
        return false;
    }

    public int activeBeamColor() {
        if (ultBeamTicks > 0) return ultBeamColor;
        if (holdSlot >= 0 && holdSlot < 4 && isMorphed()) {
            SkillSpec sk = def().skill(holdSlot);
            if (sk != null) return sk.colorRgb;
        }
        return isMorphed() ? def().accentColor : 0xFFE24A;
    }

    public int activeTvScreenColor() {
        return switch (modeIndex % 3) {
            case 1 -> 0xBB44FF;
            case 2 -> 0xFF7711;
            default -> 0xFF2233;
        };
    }

    public OrbType activeOrbType() {
        return OrbType.byIndex(modeIndex % 3);
    }

    public boolean hasActiveTimer() {
        if (holdSlot >= 0 || ultBeamTicks > 0 || shieldTicks > 0 || dashTicks > 0
                || rageTicks > 0 || attackAnimTicks > 0 || lassoTicks > 0
                || deflectTicks > 0 || tvDroneTicks > 0 || decoyTicks > 0) return true;
        for (int cd : slotCooldown) if (cd > 0) return true;
        return false;
    }

    public CompoundTag savePersistent() {
        CompoundTag tag = new CompoundTag();
        tag.putString("form", formId);
        tag.putString("size", sizeTier.id);
        tag.putInt("activeSlot", activeSlot);
        tag.putInt("modeIndex", modeIndex);
        tag.putBoolean("breakBlocks", breakBlocks);
        tag.putBoolean("evolutionMode", evolutionMode);
        tag.putInt("coreEnergy", coreEnergy);
        return tag;
    }

    public void loadPersistent(CompoundTag tag) {
        if (tag == null) return;
        CharacterDef loaded = CharacterRegistry.byId(tag.getString("form"));
        this.formId = loaded.isAvailable() ? loaded.id : "human";
        this.sizeTier = tag.contains("size") ? SizeTier.byId(tag.getString("size")) : SizeTier.AUTO;
        this.activeSlot = Math.max(0, Math.min(3, tag.getInt("activeSlot")));
        if (tag.contains("modeIndex")) {
            this.modeIndex = Math.max(0, Math.min(2, tag.getInt("modeIndex")));
        } else if (tag.contains("orb")) {
            this.modeIndex = OrbType.byId(tag.getString("orb")).index % 3;
        }
        this.breakBlocks = tag.getBoolean("breakBlocks");
        this.evolutionMode = tag.getBoolean("evolutionMode");
        this.coreEnergy = Math.max(0, Math.min(100, tag.getInt("coreEnergy")));
    }

    public void toBuf(FriendlyByteBuf buf) {
        buf.writeUtf(formId, 64);
        buf.writeUtf(sizeTier.id, 32);
        buf.writeByte(activeSlot);
        buf.writeByte(modeIndex);
        buf.writeBoolean(breakBlocks);
        buf.writeBoolean(evolutionMode);
        buf.writeByte(coreEnergy);
        buf.writeByte(holdSlot);
        buf.writeVarInt(ultBeamTicks);
        buf.writeInt(ultBeamColor);
        buf.writeVarInt(shieldTicks);
        buf.writeVarInt(shieldMaxTicks);
        buf.writeInt(shieldColor);
        buf.writeVarInt(dashTicks);
        buf.writeInt(dashColor);
        buf.writeVarInt(rageTicks);
        buf.writeVarInt(attackAnimTicks);
        buf.writeVarInt(lassoTicks);
        buf.writeVarInt(deflectTicks);
        buf.writeVarInt(tvDroneTicks);
        buf.writeByte(Math.max(0, Math.min(127, killStreak)));
        for (int i = 0; i < 4; i++) {
            buf.writeVarInt(slotCooldown[i]);
            buf.writeVarInt(slotCooldownMax[i]);
        }
    }

    public void fromBuf(FriendlyByteBuf buf) {
        this.formId = buf.readUtf(64);
        this.sizeTier = SizeTier.byId(buf.readUtf(32));
        this.activeSlot = Math.max(0, Math.min(3, buf.readByte()));
        this.modeIndex = Math.max(0, Math.min(2, buf.readByte()));
        this.breakBlocks = buf.readBoolean();
        this.evolutionMode = buf.readBoolean();
        this.coreEnergy = Math.max(0, Math.min(100, buf.readByte()));
        this.holdSlot = buf.readByte();
        this.ultBeamTicks = buf.readVarInt();
        this.ultBeamColor = buf.readInt();
        this.shieldTicks = buf.readVarInt();
        this.shieldMaxTicks = buf.readVarInt();
        this.shieldColor = buf.readInt();
        this.dashTicks = buf.readVarInt();
        this.dashColor = buf.readInt();
        this.rageTicks = buf.readVarInt();
        this.attackAnimTicks = buf.readVarInt();
        this.lassoTicks = buf.readVarInt();
        this.deflectTicks = buf.readVarInt();
        this.tvDroneTicks = buf.readVarInt();
        this.killStreak = Math.max(0, buf.readByte());
        for (int i = 0; i < 4; i++) {
            this.slotCooldown[i] = buf.readVarInt();
            this.slotCooldownMax[i] = Math.max(1, buf.readVarInt());
        }
    }

    public MorphState copySynced() {
        MorphState s = new MorphState();
        s.formId = this.formId;
        s.sizeTier = this.sizeTier;
        s.activeSlot = this.activeSlot;
        s.modeIndex = this.modeIndex;
        s.breakBlocks = this.breakBlocks;
        s.evolutionMode = this.evolutionMode;
        s.coreEnergy = this.coreEnergy;
        s.holdSlot = this.holdSlot;
        s.ultBeamTicks = this.ultBeamTicks;
        s.ultBeamColor = this.ultBeamColor;
        s.shieldTicks = this.shieldTicks;
        s.shieldMaxTicks = this.shieldMaxTicks;
        s.shieldColor = this.shieldColor;
        s.dashTicks = this.dashTicks;
        s.dashColor = this.dashColor;
        s.rageTicks = this.rageTicks;
        s.attackAnimTicks = this.attackAnimTicks;
        s.lassoTicks = this.lassoTicks;
        s.deflectTicks = this.deflectTicks;
        s.tvDroneTicks = this.tvDroneTicks;
        s.killStreak = this.killStreak;
        System.arraycopy(this.slotCooldown, 0, s.slotCooldown, 0, 4);
        System.arraycopy(this.slotCooldownMax, 0, s.slotCooldownMax, 0, 4);
        return s;
    }
}
