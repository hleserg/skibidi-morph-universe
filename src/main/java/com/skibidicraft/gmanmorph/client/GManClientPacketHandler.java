package com.skibidicraft.gmanmorph.client;

import com.skibidicraft.gmanmorph.client.gui.BattleDirectorScreen;
import com.skibidicraft.gmanmorph.client.gui.GManMorphScreen;
import com.skibidicraft.gmanmorph.client.gui.NukeLaunchScreen;
import com.skibidicraft.gmanmorph.client.render.GManVisualEffects;
import com.skibidicraft.gmanmorph.morph.MorphManager;
import com.skibidicraft.gmanmorph.morph.MorphState;
import com.skibidicraft.gmanmorph.network.S2CPiecePacket;
import com.skibidicraft.gmanmorph.network.S2CScreenShakePacket;
import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket;
import com.skibidicraft.gmanmorph.network.S2CSyncLocationsPacket;
import com.skibidicraft.gmanmorph.network.S2CSyncSiegePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;

import java.util.Objects;
import java.util.UUID;

public final class GManClientPacketHandler {
    private GManClientPacketHandler() {}

    public static void handleSync(UUID playerId, MorphState state) {
        MorphState prev = MorphManager.getClient(playerId);
        boolean sizeChanged = !Objects.equals(prev.formId, state.formId) || prev.sizeTier != state.sizeTier;
        MorphManager.putClient(playerId, state);

        Minecraft mc = Minecraft.getInstance();
        if (sizeChanged && mc.level != null) {
            Player p = mc.level.getPlayerByUUID(playerId);
            if (p != null) {
                p.refreshDimensions();
            }
        }
    }

    public static void handleOpenMenu() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.setScreen(new GManMorphScreen());
        }
    }

    public static void handleOpenDirector() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.setScreen(new BattleDirectorScreen());
        }
    }

    public static void handleScreenShake(S2CScreenShakePacket pkt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        double dist = mc.player.position().distanceTo(new net.minecraft.world.phys.Vec3(pkt.x, pkt.y, pkt.z));
        if (dist >= pkt.radius) return;
        float falloff = (float) (1.0 - dist / pkt.radius);
        ScreenShakeManager.addShake(pkt.intensity * falloff, pkt.durationTicks);
    }

    public static void handleEffect(S2CSpawnEffectPacket pkt) {
        GManVisualEffects.add(pkt);
        if (pkt.kind == S2CSpawnEffectPacket.EffectKind.NUKE_MUSHROOM) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                double dist = mc.player.position().distanceTo(new net.minecraft.world.phys.Vec3(pkt.x, pkt.y, pkt.z));
                if (dist < 360.0) {
                    float falloff = Math.max(0.25f, (float) (1.0 - dist / 420.0));
                    float peak = (pkt.maxRadius >= 80.0f ? 0.68f : 0.48f) * falloff;
                    int dur = pkt.maxRadius >= 80.0f ? 48 : 34;
                    ScreenShakeManager.triggerFlash(pkt.rgb, peak, dur);
                }
            }
        }
    }

    public static void handleSyncLocations(S2CSyncLocationsPacket pkt) {
        GManClientState.setLocations(pkt.hasLostCityDim,
                pkt.overworldPortal, pkt.overworldHq, pkt.cityPortal, pkt.cityHq,
                pkt.alphaBase, pkt.alphaInCity, pkt.landmarks, pkt.disableWildSpawns,
                pkt.playerBasePos, pkt.playerBaseDim, pkt.playerBaseAutoSave, pkt.playerBaseRadius);
    }

    public static void handleOpenNukeConsole(BlockPos pos) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.setScreen(new NukeLaunchScreen(pos));
        }
    }

    public static void handlePiece(S2CPiecePacket pkt) {
        var level = Minecraft.getInstance().level;
        if (level == null || !(level.getEntity(pkt.id()) instanceof net.minecraft.world.entity.Mob mob)) return;
        mob.canUpdate(!pkt.frozen());
        if (pkt.frozen()) {
            mob.moveTo(pkt.x(), pkt.y(), pkt.z(), pkt.yaw(), 0);
            mob.yBodyRot = mob.yBodyRotO = mob.yHeadRot = mob.yHeadRotO = pkt.yaw();
        }
    }

    public static void handleSyncSiege(S2CSyncSiegePacket pkt) {
        GManClientState.setSiegeState(pkt.activeMask, pkt.astroCount, pkt.allianceCount,
                pkt.skibidiCount, pkt.savedBlocks, pkt.ignorePlayer, pkt.breakWorld, pkt.reinforcements);
    }
}
