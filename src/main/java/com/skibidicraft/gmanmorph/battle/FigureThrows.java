package com.skibidicraft.gmanmorph.battle;

import com.skibidicraft.gmanmorph.GManMorphMod;
import com.skibidicraft.gmanmorph.entity.ThrownFigure;
import com.skibidicraft.gmanmorph.item.Figures;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GManMorphMod.MOD_ID)
public final class FigureThrows {
    private FigureThrows() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onUse(PlayerInteractEvent.RightClickItem event) {
        if (!Figures.isFigure(event.getItemStack()) || event.getEntity().isSpectator()) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        if (event.getEntity() instanceof ServerPlayer sp) launch(sp, sp.getItemInHand(event.getHand()));
    }

    public static boolean dropOne(ServerPlayer sp) {
        ItemStack stack = sp.getInventory().getSelected();
        if (!Figures.isFigure(stack)) return false;
        launch(sp, stack);
        // Vanilla predicts a removed item on Q, including in creative and when the throw was denied.
        sp.connection.send(new ClientboundContainerSetSlotPacket(ClientboundContainerSetSlotPacket.PLAYER_INVENTORY,
                0, sp.getInventory().selected, sp.getInventory().getSelected()));
        return true;
    }

    private static void launch(ServerPlayer sp, ItemStack stack) {
        if (!sp.isAlive() || sp.isSpectator() || !Figures.isFigure(stack)
                || !stack.isItemEnabled(sp.level().enabledFeatures())
                || sp.getCooldowns().isOnCooldown(stack.getItem())) return;
        ThrownFigure figure = new ThrownFigure(sp, stack, BattleSetup.placement(sp));
        figure.shootFromRotation(sp, sp.getXRot(), sp.getYRot(), -4f, 1.05f, 0f);
        if (!sp.serverLevel().addFreshEntity(figure)) return;
        sp.awardStat(Stats.ITEM_USED.get(stack.getItem()));
        sp.getCooldowns().addCooldown(stack.getItem(), 4);
        if (!sp.getAbilities().instabuild) stack.shrink(1);
        sp.level().playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.6f, 1.1f);
    }
}
