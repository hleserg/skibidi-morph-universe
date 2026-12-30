package com.skibidicraft.gmanmorph.network;

import com.skibidicraft.gmanmorph.client.GManClientState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record S2CSetupPacket(int side, int red, int blue) {
    public static void encode(S2CSetupPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.side);
        buf.writeVarInt(msg.red);
        buf.writeVarInt(msg.blue);
    }

    public static S2CSetupPacket decode(FriendlyByteBuf buf) {
        return new S2CSetupPacket(buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(S2CSetupPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> GManClientState.updateSetup(msg.side, msg.red, msg.blue)));
        ctx.get().setPacketHandled(true);
    }
}
