package com.skibidicraft.gmanmorph.network;

import com.skibidicraft.gmanmorph.client.GManClientPacketHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class S2COpenNukeConsolePacket {
    public final BlockPos consolePos;

    public S2COpenNukeConsolePacket(BlockPos consolePos) {
        this.consolePos = consolePos;
    }

    public static void encode(S2COpenNukeConsolePacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.consolePos);
    }

    public static S2COpenNukeConsolePacket decode(FriendlyByteBuf buf) {
        return new S2COpenNukeConsolePacket(buf.readBlockPos());
    }

    public static void handle(S2COpenNukeConsolePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> GManClientPacketHandler.handleOpenNukeConsole(msg.consolePos))
        );
        ctx.get().setPacketHandled(true);
    }
}
