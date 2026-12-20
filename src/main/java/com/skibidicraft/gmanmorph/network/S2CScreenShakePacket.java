package com.skibidicraft.gmanmorph.network;

import com.skibidicraft.gmanmorph.client.GManClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.function.Supplier;

public class S2CScreenShakePacket {
    public final double x, y, z;
    public final float radius;
    public final float intensity;
    public final int durationTicks;

    public S2CScreenShakePacket(double x, double y, double z, float radius, float intensity, int durationTicks) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.radius = radius;
        this.intensity = intensity;
        this.durationTicks = durationTicks;
    }

    public static void send(ServerLevel level, Vec3 pos, float radius, float intensity, int durationTicks) {
        S2CScreenShakePacket pkt = new S2CScreenShakePacket(pos.x, pos.y, pos.z, radius, intensity, durationTicks);
        GManNetwork.CHANNEL.send(
                PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(pos.x, pos.y, pos.z, radius, level.dimension())),
                pkt
        );
    }

    public static void encode(S2CScreenShakePacket msg, FriendlyByteBuf buf) {
        buf.writeDouble(msg.x);
        buf.writeDouble(msg.y);
        buf.writeDouble(msg.z);
        buf.writeFloat(msg.radius);
        buf.writeFloat(msg.intensity);
        buf.writeVarInt(msg.durationTicks);
    }

    public static S2CScreenShakePacket decode(FriendlyByteBuf buf) {
        return new S2CScreenShakePacket(
                buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readFloat(), buf.readFloat(), buf.readVarInt()
        );
    }

    public static void handle(S2CScreenShakePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> GManClientPacketHandler.handleScreenShake(msg))
        );
        ctx.get().setPacketHandled(true);
    }
}
