package com.skibidicraft.gmanmorph.network;

import com.skibidicraft.gmanmorph.client.GManClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class S2COpenDirectorPacket {
    public S2COpenDirectorPacket() {}

    public static void encode(S2COpenDirectorPacket msg, FriendlyByteBuf buf) {}

    public static S2COpenDirectorPacket decode(FriendlyByteBuf buf) {
        return new S2COpenDirectorPacket();
    }

    public static void handle(S2COpenDirectorPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> GManClientPacketHandler::handleOpenDirector)
        );
        ctx.get().setPacketHandled(true);
    }
}
