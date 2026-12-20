package com.skibidicraft.gmanmorph.mixin;

import com.skibidicraft.gmanmorph.client.GManClientState;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InventoryScreen.class)
public class InventoryScreenMixin {
    @Inject(method = "renderEntityInInventory", at = @At("HEAD"))
    private static void gmanmorph$beginInventoryRender(
            GuiGraphics guiGraphics, int x, int y, int scale,
            Quaternionf pose, Quaternionf cameraOrientation, LivingEntity entity, CallbackInfo ci) {
        if (entity instanceof Player) {
            GManClientState.setRenderingInventory(true);
        }
    }

    @Inject(method = "renderEntityInInventory", at = @At("RETURN"))
    private static void gmanmorph$endInventoryRender(
            GuiGraphics guiGraphics, int x, int y, int scale,
            Quaternionf pose, Quaternionf cameraOrientation, LivingEntity entity, CallbackInfo ci) {
        if (entity instanceof Player) {
            GManClientState.setRenderingInventory(false);
        }
    }
}
