package com.skibidicraft.gmanmorph.client;

import net.minecraft.util.Mth;
import net.minecraftforge.client.event.ViewportEvent;

public final class ScreenShakeManager {
    private static float intensity = 0.0f;
    private static int remainingTicks = 0;
    private static int maxTicks = 1;
    private static float phase = 0.0f;

    private static int flashRgb = 0xFFFFFF;
    private static float flashPeakAlpha = 0.0f;
    private static int flashRemainingTicks = 0;
    private static int flashMaxTicks = 1;

    private ScreenShakeManager() {}

    public static void addShake(float newIntensity, int durationTicks) {
        if (durationTicks <= 0 || newIntensity <= 0.0f) return;
        if (newIntensity >= intensity || remainingTicks <= 0) {
            intensity = Math.min(6.0f, Math.max(intensity, newIntensity));
            remainingTicks = Math.max(remainingTicks, durationTicks);
            maxTicks = Math.max(1, remainingTicks);
        }
    }

    public static void triggerFlash(int rgb, float peakAlpha, int durationTicks) {
        if (durationTicks <= 0 || peakAlpha <= 0.0f) return;
        float clamped = Math.min(0.68f, peakAlpha);
        if (clamped >= flashPeakAlpha || flashRemainingTicks <= 0) {
            flashRgb = rgb & 0xFFFFFF;
            flashPeakAlpha = clamped;
            flashRemainingTicks = Math.max(flashRemainingTicks, durationTicks);
            flashMaxTicks = Math.max(1, flashRemainingTicks);
        }
    }

    public static int getFlashArgb(float partialTick) {
        if (flashRemainingTicks <= 0 || flashPeakAlpha <= 0.001f) return 0;
        float t = Math.max(0.0f, (flashRemainingTicks - partialTick) / flashMaxTicks);
        float alpha = flashPeakAlpha * t * t;
        int a = Math.min(255, Math.max(0, (int) (alpha * 255.0f)));
        if (a <= 1) return 0;
        // Blend from blinding warm white at peak toward the warhead tint as it fades
        float whiteMix = Math.min(1.0f, t * 1.45f);
        int tr = (flashRgb >> 16) & 0xFF;
        int tg = (flashRgb >> 8) & 0xFF;
        int tb = flashRgb & 0xFF;
        int r = (int) Mth.lerp(whiteMix, tr, 255);
        int g = (int) Mth.lerp(whiteMix, tg, 252);
        int b = (int) Mth.lerp(whiteMix, tb, 238);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static void tick() {
        if (remainingTicks > 0) {
            remainingTicks--;
            phase += 1.65f;
            if (remainingTicks <= 0) {
                intensity = 0.0f;
            }
        }
        if (flashRemainingTicks > 0) {
            flashRemainingTicks--;
            if (flashRemainingTicks <= 0) {
                flashPeakAlpha = 0.0f;
            }
        }
    }

    public static void clear() {
        intensity = 0.0f;
        remainingTicks = 0;
        maxTicks = 1;
        phase = 0.0f;
        flashPeakAlpha = 0.0f;
        flashRemainingTicks = 0;
        flashMaxTicks = 1;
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
