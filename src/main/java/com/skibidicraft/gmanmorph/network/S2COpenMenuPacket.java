package com.skibidicraft.gmanmorph.network;

import com.skibidicraft.gmanmorph.client.GManClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class S2COpenMenuPacket {
    public S2COpenMenuPacket() {}

    public static void encode(S2COpenMenuPacket msg, FriendlyByteBuf buf) {}

    public static S2COpenMenuPacket decode(FriendlyByteBuf buf) {
        return new S2COpenMenuPacket();
    }

    public static void handle(S2COpenMenuPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> GManClientPacketHandler::handleOpenMenu)
        );
        ctx.get().setPacketHandled(true);
    }
}
