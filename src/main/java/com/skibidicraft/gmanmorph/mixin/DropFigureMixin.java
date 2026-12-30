package com.skibidicraft.gmanmorph.mixin;

import com.skibidicraft.gmanmorph.battle.FigureThrows;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public abstract class DropFigureMixin {
    // At this point Forge has checked onDroppedByPlayer and the selected slot is still intact.
    // ItemTossEvent would also fire for inventory drops and cannot distinguish Ctrl+Q on a single item.
    @Inject(method = "drop(Z)Z", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Inventory;removeFromSelected(Z)Lnet/minecraft/world/item/ItemStack;"),
            cancellable = true)
    private void gmanMorph$throwFigure(boolean wholeStack, CallbackInfoReturnable<Boolean> cir) {
        if (!wholeStack && FigureThrows.dropOne((ServerPlayer) (Object) this)) cir.setReturnValue(true);
    }
}
