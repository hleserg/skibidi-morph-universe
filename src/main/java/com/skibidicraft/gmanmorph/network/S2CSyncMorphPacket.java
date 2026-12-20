package com.skibidicraft.gmanmorph.network;

import com.skibidicraft.gmanmorph.client.GManClientPacketHandler;
import com.skibidicraft.gmanmorph.morph.MorphState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

public class S2CSyncMorphPacket {
    private final UUID playerId;
    private final MorphState state;

    public S2CSyncMorphPacket(UUID playerId, MorphState state) {
        this.playerId = playerId;
        this.state = state;
    }

    public static void encode(S2CSyncMorphPacket msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.playerId);
        msg.state.toBuf(buf);
    }

    public static S2CSyncMorphPacket decode(FriendlyByteBuf buf) {
        UUID id = buf.readUUID();
        MorphState s = new MorphState();
        s.fromBuf(buf);
        return new S2CSyncMorphPacket(id, s);
    }

    public static void handle(S2CSyncMorphPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> GManClientPacketHandler.handleSync(msg.playerId, msg.state))
        );
        ctx.get().setPacketHandled(true);
    }
}
