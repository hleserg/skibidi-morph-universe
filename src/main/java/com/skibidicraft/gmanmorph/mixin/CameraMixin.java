package com.skibidicraft.gmanmorph.mixin;

import com.skibidicraft.gmanmorph.morph.MorphManager;
import com.skibidicraft.gmanmorph.morph.MorphState;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Camera.class)
public class CameraMixin {
    @ModifyVariable(method = "getMaxZoom", at = @At("HEAD"), argsOnly = true)
    private double gmanmorph$scaleCameraDistance(double startingDistance) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player != null && startingDistance > 0.0) {
            MorphState state = MorphManager.get(player);
            if (state.isMorphed()) {
                return startingDistance * state.def().cameraMult(state.sizeTier);
            }
        }
        return startingDistance;
    }
}
