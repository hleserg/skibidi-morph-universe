package com.skibidicraft.gmanmorph.mixin;

import com.skibidicraft.gmanmorph.entity.GiantBodies;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderDispatcher.class)
public abstract class GiantCameraMixin {
    // World culling runs before either a vanilla or GeckoLib renderer draws the mob.
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private void gmanMorph$clearView(Entity entity, Frustum frustum, double x, double y, double z,
                                     CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof Mob mob && GiantBodies.coversCamera(mob, x, y, z)) {
            cir.setReturnValue(false);
        }
    }
}
