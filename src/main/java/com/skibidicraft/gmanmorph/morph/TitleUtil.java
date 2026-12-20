package com.skibidicraft.gmanmorph.morph;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Helper for sending big cinematic Minecraft title banners (Wave announcements,
 * Boss Phase 2 Enrage, Evolution upgrades, Battle victories).
 */
public final class TitleUtil {
    private TitleUtil() {}

    public static void sendTitle(ServerPlayer sp, Component title, Component subtitle,
                                 int fadeIn, int stay, int fadeOut) {
        if (sp == null || sp.connection == null) return;
        sp.connection.send(new ClientboundSetTitlesAnimationPacket(fadeIn, stay, fadeOut));
        sp.connection.send(new ClientboundSetSubtitleTextPacket(subtitle != null ? subtitle : Component.empty()));
        sp.connection.send(new ClientboundSetTitleTextPacket(title));
    }

    public static void broadcastTitle(ServerLevel sl, Vec3 center, double radius,
                                      Component title, Component subtitle,
                                      int fadeIn, int stay, int fadeOut) {
        double radSq = radius * radius;
        for (ServerPlayer sp : sl.players()) {
            if (sp.position().distanceToSqr(center) <= radSq) {
                sendTitle(sp, title, subtitle, fadeIn, stay, fadeOut);
            }
        }
    }
}
