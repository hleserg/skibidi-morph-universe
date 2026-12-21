package com.skibidicraft.gmanmorph.network;

import com.skibidicraft.gmanmorph.client.GManClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class S2CSyncSiegePacket {
    public final int activeMask;
    public final int astroCount;
    public final int allianceCount;
    public final int skibidiCount;
    public final int savedBlocks;
    public final boolean ignorePlayer;
    public final boolean breakWorld;
    public final boolean reinforcements;

    public S2CSyncSiegePacket(int activeMask, int astroCount, int allianceCount, int skibidiCount,
                              int savedBlocks, boolean ignorePlayer, boolean breakWorld, boolean reinforcements) {
        this.activeMask = activeMask;
        this.astroCount = astroCount;
        this.allianceCount = allianceCount;
        this.skibidiCount = skibidiCount;
        this.savedBlocks = savedBlocks;
        this.ignorePlayer = ignorePlayer;
        this.breakWorld = breakWorld;
        this.reinforcements = reinforcements;
    }

    public static void encode(S2CSyncSiegePacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.activeMask);
        buf.writeVarInt(msg.astroCount);
        buf.writeVarInt(msg.allianceCount);
        buf.writeVarInt(msg.skibidiCount);
        buf.writeVarInt(msg.savedBlocks);
        buf.writeBoolean(msg.ignorePlayer);
        buf.writeBoolean(msg.breakWorld);
        buf.writeBoolean(msg.reinforcements);
    }

    public static S2CSyncSiegePacket decode(FriendlyByteBuf buf) {
        return new S2CSyncSiegePacket(
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean()
        );
    }

    public static void handle(S2CSyncSiegePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> GManClientPacketHandler.handleSyncSiege(msg))
        );
        ctx.get().setPacketHandled(true);
    }
}
