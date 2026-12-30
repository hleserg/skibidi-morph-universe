package com.skibidicraft.gmanmorph.mixin;

import com.skibidicraft.gmanmorph.battle.BattleSetup;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public abstract class BattlePieceMixin {
    // Peaceful removes monsters before Minecraft checks the persistence flag, even with AI disabled.
    @Inject(method = "checkDespawn", at = @At("HEAD"), cancellable = true)
    private void gmanMorph$keepBattlePieces(CallbackInfo ci) {
        if (BattleSetup.isPiece((Mob) (Object) this)) ci.cancel();
    }
}
