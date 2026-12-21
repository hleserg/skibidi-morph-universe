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

public class S2CSpawnEffectPacket {
    public enum EffectKind {
        SHOCKWAVE_RING,
        WARP_RING,
        SUMMON_PILLAR,
        TV_CONE,
        SLASH_ARC,
        BEAM_WHIP,
        ORBITAL_BEAM,
        TV_DRONE,
        HOLO_BEACON,
        NUKE_MISSILE,
        NUKE_MUSHROOM
    }

    public final EffectKind kind;
    public final double x, y, z;
    public final double tx, ty, tz;
    public final float yaw;
    public final float maxRadius;
    public final int rgb;
    public final int durationTicks;

    public S2CSpawnEffectPacket(EffectKind kind, double x, double y, double z,
                                double tx, double ty, double tz,
                                float yaw, float maxRadius, int rgb, int durationTicks) {
        this.kind = kind;
        this.x = x; this.y = y; this.z = z;
        this.tx = tx; this.ty = ty; this.tz = tz;
        this.yaw = yaw;
        this.maxRadius = maxRadius;
        this.rgb = rgb;
        this.durationTicks = durationTicks;
    }

    public static void send(ServerLevel level, EffectKind kind, Vec3 pos,
                            float yaw, float maxRadius, int rgb, int durationTicks) {
        sendLine(level, kind, pos, pos, yaw, maxRadius, rgb, durationTicks);
    }

    public static void sendLine(ServerLevel level, EffectKind kind, Vec3 start, Vec3 end,
                                float yaw, float maxRadius, int rgb, int durationTicks) {
        S2CSpawnEffectPacket pkt = new S2CSpawnEffectPacket(kind, start.x, start.y, start.z,
                end.x, end.y, end.z, yaw, maxRadius, rgb, durationTicks);
        double range = (kind == EffectKind.NUKE_MISSILE
                || kind == EffectKind.NUKE_MUSHROOM
                || kind == EffectKind.ORBITAL_BEAM
                || (kind == EffectKind.SHOCKWAVE_RING && maxRadius >= 30.0f))
                ? 420.0 : 180.0;
        GManNetwork.CHANNEL.send(
                PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(start.x, start.y, start.z, range, level.dimension())),
                pkt
        );
    }

    public static void encode(S2CSpawnEffectPacket msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.kind);
        buf.writeDouble(msg.x); buf.writeDouble(msg.y); buf.writeDouble(msg.z);
        buf.writeDouble(msg.tx); buf.writeDouble(msg.ty); buf.writeDouble(msg.tz);
        buf.writeFloat(msg.yaw);
        buf.writeFloat(msg.maxRadius);
        buf.writeInt(msg.rgb);
        buf.writeVarInt(msg.durationTicks);
    }

    public static S2CSpawnEffectPacket decode(FriendlyByteBuf buf) {
        return new S2CSpawnEffectPacket(
                buf.readEnum(EffectKind.class),
                buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readFloat(),
                buf.readFloat(),
                buf.readInt(),
                buf.readVarInt()
        );
    }

    public static void handle(S2CSpawnEffectPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> GManClientPacketHandler.handleEffect(msg))
        );
        ctx.get().setPacketHandled(true);
    }
}
