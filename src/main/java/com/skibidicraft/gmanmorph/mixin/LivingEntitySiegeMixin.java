package com.skibidicraft.gmanmorph.mixin;

import com.skibidicraft.gmanmorph.invasion.WorldSiegeManager;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntitySiegeMixin {
    @Inject(method = "canAttack(Lnet/minecraft/world/entity/LivingEntity;)Z", at = @At("HEAD"), cancellable = true)
    private void gmanMorph$allowSiegeCreativeAttack(LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof Mob mob && target instanceof Player player) {
            if (WorldSiegeManager.canSiegeAttackCreative(mob, player)) {
                cir.setReturnValue(true);
            }
        }
    }
}
