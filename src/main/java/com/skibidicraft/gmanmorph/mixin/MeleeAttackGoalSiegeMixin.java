package com.skibidicraft.gmanmorph.mixin;

import com.skibidicraft.gmanmorph.invasion.WorldSiegeManager;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MeleeAttackGoal.class)
public abstract class MeleeAttackGoalSiegeMixin {
    @Shadow @Final protected PathfinderMob mob;
    @Shadow @Final private boolean followingTargetEvenIfNotSeen;

    @Inject(method = "canContinueToUse", at = @At("RETURN"), cancellable = true)
    private void gmanMorph$allowSiegeMeleeCreative(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) return;
        LivingEntity target = this.mob.getTarget();
        if (target instanceof Player player && WorldSiegeManager.canSiegeAttackCreative(this.mob, player)) {
            if (!this.followingTargetEvenIfNotSeen) {
                if (!this.mob.getNavigation().isDone()) {
                    cir.setReturnValue(true);
                }
            } else if (this.mob.isWithinRestriction(target.blockPosition())) {
                cir.setReturnValue(true);
            }
        }
    }
}
