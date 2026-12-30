package com.skibidicraft.gmanmorph.network;

import com.skibidicraft.gmanmorph.client.GManClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Forge persists canUpdate but doesn't send it to players tracking a mob. */
public record S2CPiecePacket(int id, boolean frozen, double x, double y, double z, float yaw) {
    public S2CPiecePacket(Mob mob) {
        this(mob.getId(), !mob.canUpdate(), mob.getX(), mob.getY(), mob.getZ(), mob.yBodyRot);
    }

    public static void encode(S2CPiecePacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.id);
        buf.writeBoolean(msg.frozen);
        buf.writeDouble(msg.x);
        buf.writeDouble(msg.y);
        buf.writeDouble(msg.z);
        buf.writeFloat(msg.yaw);
    }

    public static S2CPiecePacket decode(FriendlyByteBuf buf) {
        return new S2CPiecePacket(buf.readVarInt(), buf.readBoolean(), buf.readDouble(), buf.readDouble(),
                buf.readDouble(), buf.readFloat());
    }

    public static void handle(S2CPiecePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> GManClientPacketHandler.handlePiece(msg)));
        ctx.get().setPacketHandled(true);
    }
}
