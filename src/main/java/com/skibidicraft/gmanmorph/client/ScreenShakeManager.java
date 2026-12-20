package com.skibidicraft.gmanmorph.client;

import net.minecraft.util.Mth;
import net.minecraftforge.client.event.ViewportEvent;

public final class ScreenShakeManager {
    private static float intensity = 0.0f;
    private static int remainingTicks = 0;
    private static int maxTicks = 1;
    private static float phase = 0.0f;

    private ScreenShakeManager() {}

    public static void addShake(float newIntensity, int durationTicks) {
        if (durationTicks <= 0 || newIntensity <= 0.0f) return;
        if (newIntensity >= intensity || remainingTicks <= 0) {
            intensity = Math.min(4.5f, Math.max(intensity, newIntensity));
            remainingTicks = Math.max(remainingTicks, durationTicks);
            maxTicks = Math.max(1, remainingTicks);
        }
    }

    public static void tick() {
        if (remainingTicks > 0) {
            remainingTicks--;
            phase += 1.65f;
            if (remainingTicks <= 0) {
                intensity = 0.0f;
            }
        }
    }

    public static void clear() {
        intensity = 0.0f;
        remainingTicks = 0;
        maxTicks = 1;
        phase = 0.0f;
    }

    public static void applyToCamera(ViewportEvent.ComputeCameraAngles event, float partialTick) {
        if (remainingTicks <= 0 || intensity <= 0.001f) return;
        float t = Math.max(0.0f, (remainingTicks - partialTick) / maxTicks);
        float amp = intensity * t * t;
        float p = phase + partialTick * 1.65f;
        event.setPitch(event.getPitch() + Mth.sin(p * 3.1f) * amp * 1.15f);
        event.setYaw(event.getYaw() + Mth.cos(p * 2.7f) * amp * 1.05f);
        event.setRoll(event.getRoll() + Mth.sin(p * 4.3f) * amp * 0.85f);
    }
}
