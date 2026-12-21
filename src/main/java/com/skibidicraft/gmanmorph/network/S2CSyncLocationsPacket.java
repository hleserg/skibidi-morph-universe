package com.skibidicraft.gmanmorph.network;

import com.skibidicraft.gmanmorph.client.GManClientPacketHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

public class S2CSyncLocationsPacket {
    public record LandmarkSync(BlockPos pos, boolean inCity) {}

    public final boolean hasLostCityDim;
    @Nullable public final BlockPos overworldPortal;
    @Nullable public final BlockPos overworldHq;
    @Nullable public final BlockPos cityPortal;
    @Nullable public final BlockPos cityHq;
    @Nullable public final BlockPos alphaBase;
    public final boolean alphaInCity;
    public final Map<String, LandmarkSync> landmarks;
    public final boolean disableWildSpawns;
    @Nullable public final BlockPos playerBasePos;
    public final String playerBaseDim;
    public final boolean playerBaseAutoSave;
    public final int playerBaseRadius;

    public S2CSyncLocationsPacket(boolean hasLostCityDim,
                                  @Nullable BlockPos overworldPortal,
                                  @Nullable BlockPos overworldHq,
                                  @Nullable BlockPos cityPortal,
                                  @Nullable BlockPos cityHq,
                                  @Nullable BlockPos alphaBase,
                                  boolean alphaInCity,
                                  Map<String, LandmarkSync> landmarks,
                                  boolean disableWildSpawns,
                                  @Nullable BlockPos playerBasePos,
                                  String playerBaseDim,
                                  boolean playerBaseAutoSave,
                                  int playerBaseRadius) {
        this.hasLostCityDim = hasLostCityDim;
        this.overworldPortal = overworldPortal;
        this.overworldHq = overworldHq;
        this.cityPortal = cityPortal;
        this.cityHq = cityHq;
        this.alphaBase = alphaBase;
        this.alphaInCity = alphaInCity;
        this.landmarks = landmarks == null ? Map.of() : landmarks;
        this.disableWildSpawns = disableWildSpawns;
        this.playerBasePos = playerBasePos;
        this.playerBaseDim = playerBaseDim == null ? "" : playerBaseDim;
        this.playerBaseAutoSave = playerBaseAutoSave;
        this.playerBaseRadius = playerBaseRadius;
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
        buf.writeVarInt(msg.landmarks.size());
        for (Map.Entry<String, LandmarkSync> e : msg.landmarks.entrySet()) {
            buf.writeUtf(e.getKey(), 32);
            buf.writeBlockPos(e.getValue().pos());
            buf.writeBoolean(e.getValue().inCity());
        }
        buf.writeBoolean(msg.disableWildSpawns);
        writeOptPos(buf, msg.playerBasePos);
        buf.writeUtf(msg.playerBaseDim, 64);
        buf.writeBoolean(msg.playerBaseAutoSave);
        buf.writeVarInt(msg.playerBaseRadius);
    }

    public static S2CSyncLocationsPacket decode(FriendlyByteBuf buf) {
        boolean hasCity = buf.readBoolean();
        BlockPos owPortal = readOptPos(buf);
        BlockPos owHq = readOptPos(buf);
        BlockPos cPortal = readOptPos(buf);
        BlockPos cHq = readOptPos(buf);
        BlockPos aBase = readOptPos(buf);
        boolean aInCity = buf.readBoolean();
        int count = Math.min(32, Math.max(0, buf.readVarInt()));
        Map<String, LandmarkSync> map = new LinkedHashMap<>();
        for (int i = 0; i < count; i++) {
            String key = buf.readUtf(32);
            BlockPos pos = buf.readBlockPos();
            boolean inCity = buf.readBoolean();
            map.put(key, new LandmarkSync(pos, inCity));
        }
        boolean disableWild = buf.readBoolean();
        BlockPos pbPos = readOptPos(buf);
        String pbDim = buf.readUtf(64);
        boolean pbAuto = buf.readBoolean();
        int pbRad = buf.readVarInt();
        return new S2CSyncLocationsPacket(hasCity, owPortal, owHq, cPortal, cHq, aBase, aInCity, map, disableWild,
                pbPos, pbDim, pbAuto, pbRad);
    }

    public static void handle(S2CSyncLocationsPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> GManClientPacketHandler.handleSyncLocations(msg))
        );
        ctx.get().setPacketHandled(true);
    }
}
