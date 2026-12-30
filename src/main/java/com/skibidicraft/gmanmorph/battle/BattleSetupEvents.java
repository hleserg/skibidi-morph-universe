package com.skibidicraft.gmanmorph.battle;

import com.skibidicraft.gmanmorph.GManMorphMod;
import com.skibidicraft.gmanmorph.entity.GiantBodies;
import com.skibidicraft.gmanmorph.network.GManNetwork;
import com.skibidicraft.gmanmorph.network.S2CPiecePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

@Mod.EventBusSubscriber(modid = GManMorphMod.MOD_ID)
public final class BattleSetupEvents {
    private BattleSetupEvents() {}

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getItemStack().getItem() instanceof SpawnEggItem)
                || !(event.getEntity() instanceof ServerPlayer sp) || !BattleSetup.placing(sp)) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.CONSUME);
        BattleSetup.place(sp, event.getHand(), event.getPos(), event.getHitVec().getDirection());
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onEntity(PlayerInteractEvent.EntityInteract event) {
        boolean figure = event.getItemStack().getItem() instanceof SpawnEggItem;
        // DNZ titans mount the player on any right-click, even while placing a figure.
        boolean placing = figure && (GiantBodies.isRideableTitan(event.getTarget())
                || (event.getEntity() instanceof ServerPlayer sp && BattleSetup.placing(sp)));
        if (placing || BattleSetup.isPiece(event.getTarget())) {
            event.setCancellationResult(InteractionResult.CONSUME);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        Entity entity = event.getEntity();
        if (event.loadedFromDisk() && entity instanceof Mob mob && BattleSetup.isPiece(mob)) {
            if (!BattleSetup.restore(level, mob)) event.setCanceled(true);
        } else if (entity instanceof Projectile shot && !BattleSetup.trackShot(shot, event.loadedFromDisk())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel level && event.getEntity() instanceof Mob mob
                && BattleSetup.isPiece(mob) && mob.getRemovalReason() != null && mob.getRemovalReason().shouldDestroy()) {
            BattleSetup.removed(level, mob);
        }
    }

    @SubscribeEvent
    public static void onTravel(EntityTravelToDimensionEvent event) {
        if (BattleSetup.isPiece(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.LevelTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.level instanceof ServerLevel level
                && level.getGameTime() % 5 == 0) BattleSetup.tick(level);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTarget(LivingChangeTargetEvent event) {
        Entity mob = event.getEntity();
        Entity target = event.getNewTarget();
        if (target != null && (BattleSetup.isPiece(mob) || BattleSetup.isPiece(target))
                && !BattleSetup.areOpponents(mob, target)) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttack(LivingAttackEvent event) {
        Entity victim = event.getEntity(), source = event.getSource().getEntity();
        if (BattleSetup.isWaiting(victim)) {
            event.setCanceled(true);
        } else if (source != null && (BattleSetup.isPiece(victim) || BattleSetup.isPiece(source))
                && !BattleSetup.areOpponents(source, victim)) {
            event.setCanceled(true);
        } else if (source == null && BattleSetup.isBattleProjectile(event.getSource().getDirectEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer sp && event.getTarget() instanceof Mob m
                && BattleSetup.isWaiting(m)) {
            GManNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new S2CPiecePacket(m));
        }
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) BattleSetup.sync(sp);
    }

    @SubscribeEvent
    public static void changedLevel(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) BattleSetup.sync(sp);
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) BattleSetup.sync(sp);
    }
}
