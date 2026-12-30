package com.skibidicraft.gmanmorph.mixin;

import com.skibidicraft.gmanmorph.morph.CharacterDef;
import com.skibidicraft.gmanmorph.morph.MorphManager;
import com.skibidicraft.gmanmorph.morph.MorphState;
import com.skibidicraft.gmanmorph.morph.Obliterator;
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
                CharacterDef def = state.def();
                double distance = startingDistance * def.cameraMult(state.sizeTier);
                if (def.isObliterator() && mc.getCameraEntity() == player) {
                    int width = mc.getWindow().getWidth();
                    int height = mc.getWindow().getHeight();
                    if (width > 0 && height > 0) {
                        // Keep the wings within 85% of the frame even when the body turns.
                        double radius = def.visualHeight(state.sizeTier) * 0.5
                                * Math.hypot(Obliterator.SPAN_RATIO, Obliterator.DEPTH_RATIO);
                        double tanHalfFovX = Math.tan(Math.toRadians(mc.options.fov().get() * 0.5)) * width / height;
                        distance = Math.max(distance, radius * Math.hypot(1.0, 1.0 / (0.85 * tanHalfFovX)));
                    }
                }
                return distance;
            }
        }
        return startingDistance;
    }
}
