package com.skibidicraft.gmanmorph.network;

import com.skibidicraft.gmanmorph.morph.GManAbilities;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class C2SAbilityPacket {
    public enum Kind {
        USE_SLOT,
        HOLD_START,
        HOLD_STOP,
        MELEE_STRIKE
    }

    private final Kind kind;
    private final int slot;

    public C2SAbilityPacket(Kind kind, int slot) {
        this.kind = kind;
        this.slot = slot;
    }

    public static void encode(C2SAbilityPacket msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.kind);
        buf.writeByte(msg.slot);
    }

    public static C2SAbilityPacket decode(FriendlyByteBuf buf) {
        return new C2SAbilityPacket(buf.readEnum(Kind.class), buf.readByte());
    }

    public static void handle(C2SAbilityPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            switch (msg.kind) {
                case USE_SLOT -> GManAbilities.triggerSlot(player, msg.slot);
                case HOLD_START -> GManAbilities.setHoldSlot(player, msg.slot, true, false);
                case HOLD_STOP -> GManAbilities.setHoldSlot(player, msg.slot, false, false);
                case MELEE_STRIKE -> GManAbilities.triggerMelee(player);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
