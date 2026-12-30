package com.skibidicraft.gmanmorph.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.skibidicraft.gmanmorph.client.render.FigureRenderer;
import com.skibidicraft.gmanmorph.item.Figures;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemRenderer.class)
public abstract class FigureItemMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void gmanMorph$renderFigure(ItemStack stack, ItemDisplayContext context, boolean leftHand,
            PoseStack pose, MultiBufferSource buffers, int light, int overlay, BakedModel model, CallbackInfo ci) {
        if (Figures.isFigure(stack) && FigureRenderer.draw(stack, context, leftHand, pose, buffers, light)) {
            ci.cancel();
        }
    }
}
