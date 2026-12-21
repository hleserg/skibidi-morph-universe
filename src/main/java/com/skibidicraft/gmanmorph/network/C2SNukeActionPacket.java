package com.skibidicraft.gmanmorph.network;

import com.skibidicraft.gmanmorph.nuke.NukeMissileManager;
import com.skibidicraft.gmanmorph.portal.CityPortalManager;
import com.skibidicraft.gmanmorph.portal.CityPortalSavedData;
import com.skibidicraft.gmanmorph.portal.LandmarkKind;
import com.skibidicraft.gmanmorph.portal.SovietMissileBaseBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class C2SNukeActionPacket {
    public enum Action {
        LAUNCH,
        RELOAD_SILO,
        GIVE_BRIEFCASE,
        TOGGLE_HATCH,
        HEAL_CRATERS
    }

    private final Action action;
    private final BlockPos origin;
    private final int warheadIdx;
    private final int distanceBlocks;
    private final int dirMode;
    private final boolean craterMode;

    public C2SNukeActionPacket(Action action, BlockPos origin, int warheadIdx, int distanceBlocks, int dirMode, boolean craterMode) {
        this.action = action;
        this.origin = origin;
        this.warheadIdx = warheadIdx;
        this.distanceBlocks = distanceBlocks;
        this.dirMode = dirMode;
        this.craterMode = craterMode;
    }

    public static void encode(C2SNukeActionPacket msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.action);
        buf.writeBlockPos(msg.origin);
        buf.writeVarInt(msg.warheadIdx);
        buf.writeVarInt(msg.distanceBlocks);
        buf.writeVarInt(msg.dirMode);
        buf.writeBoolean(msg.craterMode);
    }

    public static C2SNukeActionPacket decode(FriendlyByteBuf buf) {
        return new C2SNukeActionPacket(
                buf.readEnum(Action.class),
                buf.readBlockPos(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readBoolean()
        );
    }

    public static void handle(C2SNukeActionPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null || !(sp.level() instanceof ServerLevel sl) || sp.server == null) return;
            switch (msg.action) {
                case LAUNCH -> NukeMissileManager.launchFromSilo(
                        sp, msg.origin, NukeMissileManager.Warhead.byIndex(msg.warheadIdx),
                        msg.distanceBlocks, msg.dirMode, msg.craterMode);
                case GIVE_BRIEFCASE -> NukeMissileManager.giveObserverKit(sp);
                case HEAL_CRATERS -> NukeMissileManager.healCraters(sp, msg.origin);
                case RELOAD_SILO -> {
                    CityPortalSavedData data = CityPortalSavedData.get(sp.server.overworld());
                    CityPortalSavedData.LandmarkRecord sov = data.landmarks.get(LandmarkKind.SOVIET_SILO.id);
                    boolean inCity = sl.dimension().equals(CityPortalManager.LOST_CITY_DIM);
                    if (sov != null && sov.inCity == inCity) {
                        SovietMissileBaseBuilder.buildSiloRocket(sl, sov.pos);
                        SovietMissileBaseBuilder.setSiloHatch(sl, sov.pos, false);
                        sl.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                                SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1.0f, 0.9f);
                        sp.displayClientMessage(Component.translatable("msg.gman_morph.silo_reloaded"), true);
                    } else {
                        sp.displayClientMessage(Component.translatable("msg.gman_morph.silo_not_nearby"), true);
                    }
                }
                case TOGGLE_HATCH -> {
                    CityPortalSavedData data = CityPortalSavedData.get(sp.server.overworld());
                    CityPortalSavedData.LandmarkRecord sov = data.landmarks.get(LandmarkKind.SOVIET_SILO.id);
                    boolean inCity = sl.dimension().equals(CityPortalManager.LOST_CITY_DIM);
                    if (sov != null && sov.inCity == inCity) {
                        boolean open = SovietMissileBaseBuilder.toggleSiloHatch(sl, sov.pos);
                        sp.displayClientMessage(Component.translatable(
                                open ? "msg.gman_morph.silo_hatch_open" : "msg.gman_morph.silo_hatch_closed"), true);
                    } else {
                        sp.displayClientMessage(Component.translatable("msg.gman_morph.silo_not_nearby"), true);
                    }
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
