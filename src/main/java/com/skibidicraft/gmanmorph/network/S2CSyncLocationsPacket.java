package com.skibidicraft.gmanmorph.network;

import com.skibidicraft.gmanmorph.client.GManClientPacketHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

public class S2CSyncLocationsPacket {
    public final boolean hasLostCityDim;
    @Nullable public final BlockPos overworldPortal;
    @Nullable public final BlockPos overworldHq;
    @Nullable public final BlockPos cityPortal;
    @Nullable public final BlockPos cityHq;
    @Nullable public final BlockPos alphaBase;
    public final boolean alphaInCity;

    public S2CSyncLocationsPacket(boolean hasLostCityDim,
                                  @Nullable BlockPos overworldPortal,
                                  @Nullable BlockPos overworldHq,
                                  @Nullable BlockPos cityPortal,
                                  @Nullable BlockPos cityHq,
                                  @Nullable BlockPos alphaBase,
                                  boolean alphaInCity) {
        this.hasLostCityDim = hasLostCityDim;
        this.overworldPortal = overworldPortal;
        this.overworldHq = overworldHq;
        this.cityPortal = cityPortal;
        this.cityHq = cityHq;
        this.alphaBase = alphaBase;
        this.alphaInCity = alphaInCity;
    }

    private static void writeOptPos(FriendlyByteBuf buf, @Nullable BlockPos pos) {
        buf.writeBoolean(pos != null);
        if (pos != null) buf.writeBlockPos(pos);
    }

    private static @Nullable BlockPos readOptPos(FriendlyByteBuf buf) {
        return buf.readBoolean() ? buf.readBlockPos() : null;
    }

    public static void encode(S2CSyncLocationsPacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.hasLostCityDim);
        writeOptPos(buf, msg.overworldPortal);
        writeOptPos(buf, msg.overworldHq);
        writeOptPos(buf, msg.cityPortal);
        writeOptPos(buf, msg.cityHq);
        writeOptPos(buf, msg.alphaBase);
        buf.writeBoolean(msg.alphaInCity);
    }

    public static S2CSyncLocationsPacket decode(FriendlyByteBuf buf) {
        return new S2CSyncLocationsPacket(
                buf.readBoolean(),
                readOptPos(buf),
                readOptPos(buf),
                readOptPos(buf),
                readOptPos(buf),
                readOptPos(buf),
                buf.readBoolean()
        );
    }

    public static void handle(S2CSyncLocationsPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> GManClientPacketHandler.handleSyncLocations(msg))
        );
        ctx.get().setPacketHandled(true);
    }
}
