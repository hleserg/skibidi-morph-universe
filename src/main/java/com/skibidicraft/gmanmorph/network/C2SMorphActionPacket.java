package com.skibidicraft.gmanmorph.network;

import com.skibidicraft.gmanmorph.morph.*;
import com.skibidicraft.gmanmorph.portal.AlphaHillsBaseBuilder;
import com.skibidicraft.gmanmorph.portal.CityHQBuilder;
import com.skibidicraft.gmanmorph.portal.CityPortalManager;
import com.skibidicraft.gmanmorph.portal.LandmarkKind;
import com.skibidicraft.gmanmorph.portal.PlayerBaseManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class C2SMorphActionPacket {
    public enum Action {
        SET_FORM,
        NEXT_FORM,
        PREV_FORM,
        CYCLE_SIZE,
        SET_SIZE,
        TOGGLE_BREAK_BLOCKS,
        GIVE_KIT,
        GIVE_WEAPONS,
        CYCLE_MODE,
        SET_ACTIVE_SLOT,
        TELEPORT_PORTAL,
        TELEPORT_HQ,
        TELEPORT_CITY,
        TELEPORT_ALPHA,
        BUILD_PORTAL,
        BUILD_HQ,
        BUILD_ALPHA,
        RESET_ALPHA,
        RESET_HQ,
        RESET_PORTAL,
        RESET_CITY,
        TELEPORT_LANDMARK,
        RESET_LANDMARK,
        BUILD_LANDMARK,
        TOGGLE_EVOLUTION,
        CLEAR_WILD_MOBS,
        TOGGLE_WILD_SPAWNS,
        GIVE_FUN_KIT,
        TELEPORT_MY_BASE,
        SAVE_MY_BASE,
        RESTORE_MY_BASE
    }

    private final Action action;
    private final String arg;

    public C2SMorphActionPacket(Action action, String arg) {
        this.action = action;
        this.arg = arg == null ? "" : arg;
    }

    public C2SMorphActionPacket(Action action) {
        this(action, "");
    }

    public static void encode(C2SMorphActionPacket msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.action);
        buf.writeUtf(msg.arg, 64);
    }

    public static C2SMorphActionPacket decode(FriendlyByteBuf buf) {
        return new C2SMorphActionPacket(buf.readEnum(Action.class), buf.readUtf(64));
    }

    public static void handle(C2SMorphActionPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            MorphState state = MorphManager.get(player);
            switch (msg.action) {
                case SET_FORM -> {
                    CharacterDef d = CharacterRegistry.byIdOrNull(msg.arg);
                    if (d != null) MorphManager.setForm(player, d, true);
                }
                case NEXT_FORM -> MorphManager.setForm(player, CharacterRegistry.nextAvailable(state.def()), true);
                case PREV_FORM -> MorphManager.setForm(player, CharacterRegistry.prevAvailable(state.def()), true);
                case CYCLE_SIZE -> MorphManager.setSize(player, state.sizeTier.next());
                case SET_SIZE -> MorphManager.setSize(player, SizeTier.byId(msg.arg));
                case TOGGLE_BREAK_BLOCKS -> MorphManager.setBreakBlocks(player, !state.breakBlocks);
                case GIVE_KIT -> GManAbilities.giveSkillHotbar(player);
                case GIVE_WEAPONS -> GManAbilities.giveWeaponKit(player);
                case CYCLE_MODE -> MorphManager.cycleMode(player);
                case SET_ACTIVE_SLOT -> {
                    try {
                        MorphManager.setActiveSlot(player, Integer.parseInt(msg.arg));
                    } catch (NumberFormatException ignored) {}
                }
                case TELEPORT_PORTAL -> CityPortalManager.teleportToOverworldArch(player);
                case TELEPORT_HQ -> CityPortalManager.teleportToAllianceHQ(player);
                case TELEPORT_CITY -> CityPortalManager.teleportToCityArch(player);
                case TELEPORT_ALPHA -> CityPortalManager.teleportToAlphaHills(player);
                case BUILD_PORTAL -> CityPortalManager.buildPortalNearPlayer(player);
                case BUILD_HQ -> CityHQBuilder.buildNearPlayer(player);
                case BUILD_ALPHA -> AlphaHillsBaseBuilder.buildNearPlayer(player);
                case RESET_ALPHA -> CityPortalManager.resetAlphaHillsBase(player);
                case RESET_HQ -> CityPortalManager.resetAllianceHQ(player);
                case RESET_PORTAL -> CityPortalManager.resetOverworldPortal(player);
                case RESET_CITY -> CityPortalManager.resetCityPortal(player);
                case TELEPORT_LANDMARK -> {
                    LandmarkKind k = LandmarkKind.byId(msg.arg);
                    if (k != null) CityPortalManager.teleportToLandmark(player, k);
                }
                case RESET_LANDMARK -> {
                    LandmarkKind k = LandmarkKind.byId(msg.arg);
                    if (k != null) CityPortalManager.resetLandmark(player, k);
                }
                case BUILD_LANDMARK -> {
                    LandmarkKind k = LandmarkKind.byId(msg.arg);
                    if (k != null) CityPortalManager.buildLandmarkNearPlayer(player, k);
                }
                case TOGGLE_EVOLUTION -> EvolutionManager.setEvolutionMode(player, !state.evolutionMode);
                case CLEAR_WILD_MOBS -> CityPortalManager.clearWildSkibidiMobs(player);
                case TOGGLE_WILD_SPAWNS -> CityPortalManager.toggleWildSpawns(player);
                case GIVE_FUN_KIT -> GManAbilities.giveFunKit(player);
                case TELEPORT_MY_BASE -> PlayerBaseManager.teleportToBase(player);
                case SAVE_MY_BASE -> PlayerBaseManager.saveBase(player, 32);
                case RESTORE_MY_BASE -> PlayerBaseManager.restoreBase(player);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
