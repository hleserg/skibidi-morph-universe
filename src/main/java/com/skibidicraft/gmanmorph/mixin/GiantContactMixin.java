package com.skibidicraft.gmanmorph.mixin;

import com.skibidicraft.gmanmorph.entity.GiantBodies;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(Entity.class)
public abstract class GiantContactMixin {
    // Use the ordinary slide/stop solver on both sides. Keep these shapes local to
    // walking/flying physics, out of reach, placement and server teleport checks.
    @ModifyVariable(method = "collide", at = @At("STORE"), ordinal = 0)
    private List<VoxelShape> gmanMorph$flightObstacles(List<VoxelShape> shapes, Vec3 movement) {
        return (Object) this instanceof Player player
                ? GiantBodies.flightObstacles(player, movement, shapes) : shapes;
    }

    // Vanilla can call this on either participant. Explicit attacks use push(x,y,z).
    @Inject(method = "push(Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private void gmanMorph$ignoreCrowdPush(Entity other, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (self instanceof Player player && other instanceof Mob mob && GiantBodies.ignoreCrowdPush(player, mob)) {
            ci.cancel();
        } else if (self instanceof Mob mob && other instanceof Player player && GiantBodies.ignoreCrowdPush(player, mob)) {
            ci.cancel();
        }
    }
}
