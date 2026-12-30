package com.skibidicraft.gmanmorph.morph;

import com.skibidicraft.gmanmorph.network.GManNetwork;
import com.skibidicraft.gmanmorph.network.S2CSyncMorphPacket;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.network.PacketDistributor;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class MorphManager {
    public static final String NBT_KEY = "gman_morph";

    private static final UUID MOD_HEALTH = UUID.fromString("a1e4d001-7c2b-4a8e-9b01-000000000001");
    private static final UUID MOD_ARMOR = UUID.fromString("a1e4d001-7c2b-4a8e-9b01-000000000002");
    private static final UUID MOD_KB = UUID.fromString("a1e4d001-7c2b-4a8e-9b01-000000000003");
    private static final UUID MOD_STEP = UUID.fromString("a1e4d001-7c2b-4a8e-9b01-000000000004");
    private static final UUID MOD_ENTITY_REACH = UUID.fromString("a1e4d001-7c2b-4a8e-9b01-000000000005");
    private static final UUID MOD_BLOCK_REACH = UUID.fromString("a1e4d001-7c2b-4a8e-9b01-000000000006");
    private static final UUID MOD_SPEED = UUID.fromString("a1e4d001-7c2b-4a8e-9b01-000000000007");

    private static final Map<UUID, MorphState> SERVER_STATES = new ConcurrentHashMap<>();
    private static final Map<UUID, MorphState> CLIENT_STATES = new ConcurrentHashMap<>();

    private MorphManager() {}

    public static MorphState get(Player player) {
        if (player == null) return new MorphState();
        Map<UUID, MorphState> map = player.level().isClientSide ? CLIENT_STATES : SERVER_STATES;
        return map.computeIfAbsent(player.getUUID(), id -> new MorphState());
    }

    public static MorphState getClient(UUID uuid) {
        return CLIENT_STATES.computeIfAbsent(uuid, id -> new MorphState());
    }

    public static void putClient(UUID uuid, MorphState state) {
        CLIENT_STATES.put(uuid, state);
    }

    public static void clearServer() {
        SERVER_STATES.clear();
    }

    public static void clearClient() {
        CLIENT_STATES.clear();
    }

    public static void cleanupTransientEntities(ServerPlayer player, MorphState state) {
        state.lassoTargetId = -1;
        state.lassoTicks = 0;
        state.deflectTicks = 0;
        state.tvDroneTicks = 0;
        state.tvDronePos = null;
        if (state.decoyUuid != null && player.level() instanceof ServerLevel sl) {
            net.minecraft.world.entity.Entity old = sl.getEntity(state.decoyUuid);
            if (old != null) old.discard();
        }
        state.decoyUuid = null;
        state.decoyTicks = 0;
    }

    public static void removeServer(UUID uuid) {
        SERVER_STATES.remove(uuid);
    }

    public static void loadFromPersistent(ServerPlayer player) {
        MorphState state = get(player);
        CompoundTag data = player.getPersistentData();
        if (data.contains(NBT_KEY, CompoundTag.TAG_COMPOUND)) {
            state.loadPersistent(data.getCompound(NBT_KEY));
        }
        applyAttributes(player, state, false);
        player.refreshDimensions();
        sync(player);
    }

    public static void saveToPersistent(ServerPlayer player) {
        MorphState state = get(player);
        player.getPersistentData().put(NBT_KEY, state.savePersistent());
    }

    public static void copyPersistentOnClone(Player oldPlayer, Player newPlayer) {
        CompoundTag oldData = oldPlayer.getPersistentData();
        if (oldData.contains(NBT_KEY, CompoundTag.TAG_COMPOUND)) {
            newPlayer.getPersistentData().put(NBT_KEY, oldData.getCompound(NBT_KEY).copy());
        }
    }

    public static void setForm(ServerPlayer player, CharacterDef def, boolean withFx) {
        if (def == null) def = CharacterRegistry.HUMAN;
        if (!def.isAvailable()) {
            player.displayClientMessage(Component.translatable("msg.gman_morph.form_unavailable",
                    def.sourceModId == null ? "?" : def.sourceModId), true);
            return;
        }
        MorphState state = get(player);
        CharacterDef prev = state.def();
        cleanupTransientEntities(player, state);
        state.formId = def.id;
        if (def.isWatchman()) state.modeIndex = 0;
        state.holdSlot = -1;
        state.holdFromItem = false;
        state.holdPulseTicks = 0;
        if (!def.isMorphed()) {
            state.ultBeamTicks = 0;
            state.shieldTicks = 0;
            state.dashTicks = 0;
            state.rageTicks = 0;
        }
        applyAttributes(player, state, def.maxHealth > prev.maxHealth || (def.isWatchman() && !prev.isWatchman()));
        player.refreshDimensions();
        saveToPersistent(player);
        sync(player);

        if (withFx && prev != def) {
            if (!def.isMorphed()) {
                player.displayClientMessage(Component.translatable("msg.gman_morph.unmorphed"), true);
            } else {
                player.displayClientMessage(Component.translatable("msg.gman_morph.morphed", def.displayName()), true);
                GManSounds.playMorph(player, def);
                if (player.level() instanceof ServerLevel sl) {
                    float r = Math.max(0.8f, def.visualHeight(state.sizeTier) * 0.25f);
                    sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + r, player.getZ(), 45, r, r, r, 0.35);
                    sl.sendParticles(ParticleTypes.FLASH, player.getX(), player.getY() + r, player.getZ(), 2, 0.2, 0.2, 0.2, 0);
                }
            }
        }
    }

    public static void setSize(ServerPlayer player, SizeTier tier) {
        MorphState state = get(player);
        state.sizeTier = tier;
        applyAttributes(player, state, false);
        player.refreshDimensions();
        saveToPersistent(player);
        sync(player);
        player.displayClientMessage(Component.translatable("msg.gman_morph.size_set", tier.displayName()), true);
    }

    public static void setActiveSlot(ServerPlayer player, int slot) {
        MorphState state = get(player);
        state.activeSlot = Math.max(0, Math.min(3, slot));
        if (state.holdSlot >= 0 && !state.holdFromItem) {
            state.holdSlot = -1;
        }
        saveToPersistent(player);
        sync(player);
        CharacterDef def = state.def();
        if (def.isMorphed()) {
            SkillSpec sk = def.skill(state.activeSlot);
            if (sk != null) {
                player.displayClientMessage(Component.translatable("msg.gman_morph.active_slot", state.activeSlot + 1, sk.displayName()), true);
            }
        }
    }

    public static void cycleMode(ServerPlayer player) {
        MorphState state = get(player);
        CharacterDef def = state.def();
        int cap = def.hasModeSwitch() ? def.skill(1).modeCount : 3;
        state.modeIndex = (state.modeIndex + 1) % Math.max(1, cap);
        saveToPersistent(player);
        sync(player);
        Component label = def.isTvScreenMode()
                ? Component.translatable("screen.gman_morph." + (state.modeIndex % 3))
                : state.activeOrbType().displayName();
        player.displayClientMessage(Component.translatable("msg.gman_morph.orb_set", label), true);
    }

    public static void setBreakBlocks(ServerPlayer player, boolean enabled) {
        MorphState state = get(player);
        state.breakBlocks = enabled;
        saveToPersistent(player);
        sync(player);
        player.displayClientMessage(Component.translatable(enabled ? "msg.gman_morph.blocks_on" : "msg.gman_morph.blocks_off"), true);
    }

    public static void applyAttributes(ServerPlayer player, MorphState state, boolean healOnIncrease) {
        clearModifier(player, Attributes.MAX_HEALTH, MOD_HEALTH);
        clearModifier(player, Attributes.ARMOR, MOD_ARMOR);
        clearModifier(player, Attributes.KNOCKBACK_RESISTANCE, MOD_KB);
        clearModifier(player, Attributes.MOVEMENT_SPEED, MOD_SPEED);
        clearModifier(player, ForgeMod.STEP_HEIGHT_ADDITION.get(), MOD_STEP);
        clearModifier(player, ForgeMod.ENTITY_REACH.get(), MOD_ENTITY_REACH);
        clearModifier(player, ForgeMod.BLOCK_REACH.get(), MOD_BLOCK_REACH);

        if (state.isMorphed()) {
            CharacterDef d = state.def();
            SizeTier t = state.sizeTier;
            double hpBonus = d.maxHealth - 20.0;
            if (hpBonus != 0) addModifier(player, Attributes.MAX_HEALTH, MOD_HEALTH, "gman_hp", hpBonus, AttributeModifier.Operation.ADDITION);
            if (d.armor > 0) addModifier(player, Attributes.ARMOR, MOD_ARMOR, "gman_armor", d.armor, AttributeModifier.Operation.ADDITION);
            if (d.knockbackResist > 0) addModifier(player, Attributes.KNOCKBACK_RESISTANCE, MOD_KB, "gman_kb", d.knockbackResist, AttributeModifier.Operation.ADDITION);
            double spd = d.id.contains("glitch") ? 0.45 : (d.faction == Faction.ASTRO ? 0.25 : 0.16);
            addModifier(player, Attributes.MOVEMENT_SPEED, MOD_SPEED, "gman_speed", spd, AttributeModifier.Operation.MULTIPLY_TOTAL);
            addModifier(player, ForgeMod.STEP_HEIGHT_ADDITION.get(), MOD_STEP, "gman_step", d.stepAdd(t), AttributeModifier.Operation.ADDITION);
            addModifier(player, ForgeMod.ENTITY_REACH.get(), MOD_ENTITY_REACH, "gman_ereach", d.reachAdd(t), AttributeModifier.Operation.ADDITION);
            addModifier(player, ForgeMod.BLOCK_REACH.get(), MOD_BLOCK_REACH, "gman_breach", d.reachAdd(t), AttributeModifier.Operation.ADDITION);

            if (healOnIncrease) {
                player.setHealth(player.getMaxHealth());
            }
        } else {
            if (player.getHealth() > player.getMaxHealth()) {
                player.setHealth(player.getMaxHealth());
            }
            if (!player.isCreative() && !player.isSpectator() && state.wasGrantedFlight) {
                player.getAbilities().mayfly = false;
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
                state.wasGrantedFlight = false;
            }
        }
    }

    private static void clearModifier(Player player, Attribute attr, UUID uuid) {
        if (attr == null) return;
        AttributeInstance inst = player.getAttribute(attr);
        if (inst != null && inst.getModifier(uuid) != null) {
            inst.removeModifier(uuid);
        }
    }

    private static void addModifier(Player player, Attribute attr, UUID uuid, String name, double value, AttributeModifier.Operation op) {
        if (attr == null) return;
        AttributeInstance inst = player.getAttribute(attr);
        if (inst != null) {
            inst.addTransientModifier(new AttributeModifier(uuid, name, value, op));
        }
    }

    public static void sync(ServerPlayer player) {
        MorphState state = get(player);
        S2CSyncMorphPacket pkt = new S2CSyncMorphPacket(player.getUUID(), state.copySynced());
        GManNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), pkt);
    }

    public static void syncTo(ServerPlayer target, ServerPlayer viewer) {
        MorphState state = get(target);
        S2CSyncMorphPacket pkt = new S2CSyncMorphPacket(target.getUUID(), state.copySynced());
        GManNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> viewer), pkt);
    }
}
