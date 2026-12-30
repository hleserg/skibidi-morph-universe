package com.skibidicraft.gmanmorph.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.skibidicraft.gmanmorph.GManMorphMod;
import com.skibidicraft.gmanmorph.item.SkillSlotItem;
import com.skibidicraft.gmanmorph.morph.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Renders solid beveled First-Person morph weapons in the lower-right corner
 * with 5 distinct faction silhouettes:
 *   1) Energy Katana / Blade (TV, Katana, Buzzsaw, Dark Speaker)
 *   2) Astro Triple-Claw (Detainer, Astro-Hand, Scorpio, Duchess) — flares wider on Deflect/Lasso!
 *   3) Speaker Sonic Cannon (Speakerman, Spiker, Kolonka) — pulsing bass rim!
 *   4) Camera Dual-Railgun (Cameraman, Plunger) — twin parallel cyan rail barrels!
 *   5) G-Man / Mothership / Scientist Core Gauntlet — heavy plasma cannon + spinning orb!
 * Plus secondary left stabilizer/shield emitter with holographic grid when shielding or deflecting.
 */
public final class FirstPersonMorphRenderer {
    public static final ResourceLocation FP_ARMOR_TEX =
            new ResourceLocation(GManMorphMod.MOD_ID, "textures/misc/fp_armor.png");

    private FirstPersonMorphRenderer() {}

    public static void render(PoseStack ps, MultiBufferSource buf, float partialTick, MorphState state) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        CharacterDef def = state.def();
        if (!def.isMorphed()) return;
        if (def.isBastion()) {
            BastionArms.render(ps, buf, mc, state, partialTick);
            return;
        }

        float time = mc.level.getGameTime() + partialTick;
        boolean firing = state.isFiringBeam();
        boolean attacking = state.attackAnimTicks > 0;
        boolean shielding = state.shieldTicks > 0;
        boolean deflecting = state.deflectTicks > 0;
        boolean lassoing = state.lassoTicks > 0;

        // Tint plasma glow to currently held SkillSlotItem's skill color, or active beam/accent color!
        int activeSlot = state.activeSlot;
        ItemStack held = mc.player.getMainHandItem();
        if (held.getItem() instanceof SkillSlotItem ssi) {
            activeSlot = ssi.getSlotIndex();
        }
        SkillSpec activeSkill = def.skill(activeSlot);
        int rgb = firing ? state.activeBeamColor()
                : (deflecting ? 0xFFAA22 : (lassoing ? 0xFF2244 : (activeSkill != null ? activeSkill.colorRgb : def.accentColor)));
        float ar = ((rgb >> 16) & 0xFF) / 255f;
        float ag = ((rgb >> 8) & 0xFF) / 255f;
        float ab = (rgb & 0xFF) / 255f;

        String idLow = def.id.toLowerCase();
        boolean isClaw = idLow.contains("detainer") || idLow.contains("astro_hand")
                || idLow.contains("titan_cameraman_astro") || idLow.contains("scorpio") || idLow.contains("duchess");
        boolean isBlade = !isClaw && (idLow.contains("tv") || idLow.contains("katana")
                || idLow.contains("buzzsaw") || idLow.contains("dark_speaker"));
        boolean isSpeaker = !isClaw && !isBlade && (idLow.contains("speaker") || idLow.contains("spiker") || idLow.contains("kolonka"));
        boolean isRailgun = !isClaw && !isBlade && !isSpeaker && (idLow.contains("camera") || idLow.contains("plunger"));
        boolean isOrbSkill = activeSkill != null && (activeSkill.type == AbilityType.ENERGY_ORB
                || activeSkill.type == AbilityType.TRIPLE_ORB
                || activeSkill.type == AbilityType.EMP_CANNON
                || activeSkill.type == AbilityType.ORB_BARRAGE);
        boolean isRoyal = def.faction == Faction.ASTRO;

        float bobY = Mth.sin(time * 0.14f) * 0.015f;
        float recoilZ = firing ? (0.048f + Mth.sin(time * 1.4f) * 0.022f) : (attacking ? 0.11f : 0.0f);
        float swingPitch = attacking ? -18.0f : 0.0f;

        int worldLight = mc.getEntityRenderDispatcher().getPackedLightCoords(mc.player, partialTick);
        RenderType armorRt = RenderType.entityCutoutNoCull(FP_ARMOR_TEX);
        RenderType glowRt = RenderType.beaconBeam(GManBeamAndShieldRenderer.BEAM_TEX, true);

        float mr = isRoyal ? 0.28f : (isRailgun ? 0.21f : (isSpeaker ? 0.26f : 0.24f));
        float mg = isRoyal ? 0.19f : (isRailgun ? 0.24f : (isSpeaker ? 0.18f : 0.27f));
        float mb = isRoyal ? 0.30f : (isRailgun ? 0.34f : (isSpeaker ? 0.20f : 0.34f));
        float glowAlpha = (firing || deflecting || lassoing) ? 0.98f : (shielding ? 0.90f : 0.80f);

        // PRIMARY RIGHT ARM — 5 distinct faction silhouettes
        ps.pushPose();
        try {
            ps.translate(0.66f, -0.52f + bobY, -0.88f + recoilZ);
            ps.mulPose(Axis.YP.rotationDegrees(-14.0f));
            ps.mulPose(Axis.XP.rotationDegrees(10.0f + swingPitch));
            ps.mulPose(Axis.ZP.rotationDegrees(-6.0f));

            VertexConsumer vcArmor = buf.getBuffer(armorRt);
            // Shared wrist gauntlet base
            drawBox(ps, vcArmor, -0.11f, -0.10f, -0.34f, 0.11f, 0.10f, 0.26f, mr, mg, mb, 1.0f, worldLight);
            drawBox(ps, vcArmor, -0.125f, 0.07f, -0.26f, 0.125f, 0.128f, 0.18f, mr + 0.14f, mg + 0.14f, mb + 0.16f, 1.0f, worldLight);

            VertexConsumer vcGlow = buf.getBuffer(glowRt);
            drawBox(ps, vcGlow, -0.122f, -0.02f, -0.33f, -0.106f, 0.03f, 0.16f, ar, ag, ab, glowAlpha, LightTexture.FULL_BRIGHT);
            drawBox(ps, vcGlow, 0.106f, -0.02f, -0.33f, 0.122f, 0.03f, 0.16f, ar, ag, ab, glowAlpha, LightTexture.FULL_BRIGHT);

            if (isBlade) {
                // 1) Energy Katana / Blade with angled hilt guard + twin plasma edges
                drawBox(ps, vcArmor, -0.15f, -0.07f, -0.38f, 0.15f, 0.07f, -0.31f, 0.28f, 0.30f, 0.38f, 1.0f, worldLight);
                drawBox(ps, vcArmor, -0.032f, -0.024f, -0.82f, 0.032f, 0.024f, -0.34f, 0.36f, 0.38f, 0.46f, 1.0f, worldLight);
                drawBox(ps, vcGlow, -0.052f, -0.014f, -0.90f, -0.030f, 0.014f, -0.34f, ar, ag, ab, 0.95f, LightTexture.FULL_BRIGHT);
                drawBox(ps, vcGlow, 0.030f, -0.014f, -0.90f, 0.052f, 0.014f, -0.34f, ar, ag, ab, 0.95f, LightTexture.FULL_BRIGHT);
            } else if (isClaw) {
                // 2) Astro Triple-Claw — flares outward dramatically when deflecting or lassoing!
                float flare = (deflecting || lassoing) ? (0.075f + Mth.sin(time * 0.6f) * 0.018f) : 0.0f;
                drawBox(ps, vcArmor, -0.115f, -0.095f, -0.44f, 0.115f, 0.095f, -0.33f, 0.24f, 0.20f, 0.28f, 1.0f, worldLight);
                // Center glowing capture lens
                float cs = (deflecting || lassoing) ? 0.078f : 0.050f;
                drawBox(ps, vcGlow, -cs, -cs, -0.47f, cs, cs, -0.41f, Math.min(1f, ar + 0.3f), Math.min(1f, ag + 0.3f), Math.min(1f, ab + 0.3f), 0.95f, LightTexture.FULL_BRIGHT);
                // Top prong
                drawBox(ps, vcArmor, -0.028f, 0.09f + flare, -0.68f, 0.028f, 0.14f + flare, -0.34f, 0.34f, 0.30f, 0.40f, 1.0f, worldLight);
                drawBox(ps, vcGlow, -0.018f, 0.075f + flare, -0.74f, 0.018f, 0.105f + flare, -0.44f, ar, ag, ab, 0.95f, LightTexture.FULL_BRIGHT);
                // Left prong
                drawBox(ps, vcArmor, -0.175f - flare, -0.06f, -0.68f, -0.115f - flare, 0.01f, -0.34f, 0.34f, 0.30f, 0.40f, 1.0f, worldLight);
                drawBox(ps, vcGlow, -0.14f - flare, -0.045f, -0.74f, -0.10f - flare, -0.005f, -0.44f, ar, ag, ab, 0.95f, LightTexture.FULL_BRIGHT);
                // Right prong
                drawBox(ps, vcArmor, 0.115f + flare, -0.06f, -0.68f, 0.175f + flare, 0.01f, -0.34f, 0.34f, 0.30f, 0.40f, 1.0f, worldLight);
                drawBox(ps, vcGlow, 0.10f + flare, -0.045f, -0.74f, 0.14f + flare, -0.005f, -0.44f, ar, ag, ab, 0.95f, LightTexture.FULL_BRIGHT);
            } else if (isSpeaker) {
                // 3) Speaker Sonic Cannon — bulky acoustic baffle + pulsing bass ring!
                float pulse = firing ? (0.026f * Mth.sin(time * 1.6f)) : (0.012f * Mth.sin(time * 0.25f));
                drawBox(ps, vcArmor, -0.145f, -0.135f, -0.52f, 0.145f, 0.135f, -0.32f, 0.22f, 0.18f, 0.20f, 1.0f, worldLight);
                // Acoustic rim lips
                drawBox(ps, vcArmor, -0.17f - pulse, 0.11f + pulse, -0.56f, 0.17f + pulse, 0.155f + pulse, -0.48f, 0.34f, 0.30f, 0.34f, 1.0f, worldLight);
                drawBox(ps, vcArmor, -0.17f - pulse, -0.155f - pulse, -0.56f, 0.17f + pulse, -0.11f - pulse, -0.48f, 0.34f, 0.30f, 0.34f, 1.0f, worldLight);
                // Glowing concentric speaker cone
                drawBox(ps, vcGlow, -0.13f - pulse, -0.11f - pulse, -0.55f, 0.13f + pulse, 0.11f + pulse, -0.51f, ar, ag, ab, 0.85f, LightTexture.FULL_BRIGHT);
                drawBox(ps, vcArmor, -0.055f, -0.055f, -0.57f, 0.055f, 0.055f, -0.53f, 0.16f, 0.16f, 0.20f, 1.0f, worldLight);
            } else if (isRailgun) {
                // 4) Camera Dual-Railgun — twin parallel long armored barrels + glowing core strip!
                drawBox(ps, vcArmor, -0.125f, -0.055f, -0.78f, -0.055f, 0.055f, -0.32f, 0.24f, 0.28f, 0.36f, 1.0f, worldLight);
                drawBox(ps, vcArmor, 0.055f, -0.055f, -0.78f, 0.125f, 0.055f, -0.32f, 0.24f, 0.28f, 0.36f, 1.0f, worldLight);
                // Cross-brace clamps
                drawBox(ps, vcArmor, -0.135f, -0.065f, -0.48f, 0.135f, 0.065f, -0.42f, 0.38f, 0.42f, 0.50f, 1.0f, worldLight);
                drawBox(ps, vcGlow, -0.052f, -0.024f, -0.76f, 0.052f, 0.024f, -0.34f, ar, ag, ab, 0.94f, LightTexture.FULL_BRIGHT);
                drawBox(ps, vcGlow, -0.095f, 0.056f, -0.74f, -0.075f, 0.070f, -0.36f, ar, ag, ab, 0.86f, LightTexture.FULL_BRIGHT);
                drawBox(ps, vcGlow, 0.075f, 0.056f, -0.74f, 0.095f, 0.070f, -0.36f, ar, ag, ab, 0.86f, LightTexture.FULL_BRIGHT);
            } else {
                // 5) G-Man / Mothership / Scientist Core Gauntlet — heavy plasma cannon + fins
                drawBox(ps, vcArmor, -0.095f, -0.08f, -0.50f, 0.095f, 0.08f, -0.34f, 0.36f, 0.38f, 0.44f, 1.0f, worldLight);
                float coreSize = firing ? 0.078f : 0.054f;
                drawBox(ps, vcGlow, -coreSize, -coreSize, -0.54f, coreSize, coreSize, -0.48f,
                        Math.min(1.0f, ar + 0.35f), Math.min(1.0f, ag + 0.35f), Math.min(1.0f, ab + 0.35f), glowAlpha, LightTexture.FULL_BRIGHT);
                drawBox(ps, vcGlow, -0.145f, 0.02f, -0.50f, -0.095f, 0.06f, -0.30f, ar, ag, ab, 0.88f, LightTexture.FULL_BRIGHT);
                drawBox(ps, vcGlow, 0.095f, 0.02f, -0.50f, 0.145f, 0.06f, -0.30f, ar, ag, ab, 0.88f, LightTexture.FULL_BRIGHT);
            }

            // Spinning glowing energy orb core hovering in front of nozzle when orb skill is selected!
            if (isOrbSkill) {
                ps.pushPose();
                ps.translate(0.0f, 0.0f, isRailgun ? -0.88f : -0.66f);
                ps.mulPose(Axis.YP.rotationDegrees(time * 6.0f));
                ps.mulPose(Axis.XP.rotationDegrees(time * 4.5f));
                float os = 0.065f + Mth.sin(time * 0.35f) * 0.012f;
                drawBox(ps, vcGlow, -os, -os, -os, os, os, os,
                        Math.min(1.0f, ar + 0.25f), Math.min(1.0f, ag + 0.25f), Math.min(1.0f, ab + 0.25f), 0.94f, LightTexture.FULL_BRIGHT);
                ps.popPose();
            }
        } finally {
            ps.popPose();
        }

        // SECONDARY LEFT STABILIZER CLAW / HOLO-SHIELD EMITTER
        if (firing || shielding || deflecting || lassoing) {
            ps.pushPose();
            try {
                ps.translate(-0.72f, -0.58f - bobY, -0.92f + (firing ? 0.04f : 0.0f));
                ps.mulPose(Axis.YP.rotationDegrees(18.0f));
                ps.mulPose(Axis.XP.rotationDegrees((shielding || deflecting) ? -8.0f : 8.0f));
                ps.mulPose(Axis.ZP.rotationDegrees(8.0f));

                VertexConsumer vcArmor = buf.getBuffer(armorRt);
                drawBox(ps, vcArmor, -0.09f, -0.08f, -0.28f, 0.09f, 0.08f, 0.22f, mr, mg, mb, 1.0f, worldLight);
                VertexConsumer vcGlow = buf.getBuffer(glowRt);
                int sCol = shielding ? state.shieldColor : (deflecting ? 0xFFAA22 : rgb);
                float sr = ((sCol >> 16) & 0xFF) / 255f;
                float sg = ((sCol >> 8) & 0xFF) / 255f;
                float sb = (sCol & 0xFF) / 255f;
                drawBox(ps, vcGlow, -0.11f, -0.06f, -0.34f, 0.11f, 0.06f, -0.26f, sr, sg, sb, 0.90f, LightTexture.FULL_BRIGHT);
                // Projected translucent holographic shield grid when shielding or deflecting!
                if (shielding || deflecting) {
                    drawBox(ps, vcGlow, -0.28f, -0.24f, -0.38f, 0.28f, 0.24f, -0.365f, sr, sg, sb, 0.34f, LightTexture.FULL_BRIGHT);
                    drawBox(ps, vcGlow, -0.29f, 0.22f, -0.39f, 0.29f, 0.25f, -0.36f, sr, sg, sb, 0.85f, LightTexture.FULL_BRIGHT);
                    drawBox(ps, vcGlow, -0.29f, -0.25f, -0.39f, 0.29f, -0.22f, -0.36f, sr, sg, sb, 0.85f, LightTexture.FULL_BRIGHT);
                }
            } finally {
                ps.popPose();
            }
        }
    }

    static void drawBox(PoseStack ps, VertexConsumer vc,
                                float x0, float y0, float z0, float x1, float y1, float z1,
                                float r, float g, float b, float a, int light) {
        Matrix4f m = ps.last().pose();
        Matrix3f n = ps.last().normal();
        quad(vc, m, n, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, r, g, b, a, light);
        quad(vc, m, n, x1, y0, z1, x0, y0, z1, x0, y1, z1, x1, y1, z1, r * 0.8f, g * 0.8f, b * 0.8f, a, light);
        quad(vc, m, n, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, Math.min(1f, r * 1.18f), Math.min(1f, g * 1.18f), Math.min(1f, b * 1.18f), a, light);
        quad(vc, m, n, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, r * 0.65f, g * 0.65f, b * 0.65f, a, light);
        quad(vc, m, n, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, r * 0.9f, g * 0.9f, b * 0.9f, a, light);
        quad(vc, m, n, x0, y0, z1, x0, y0, z0, x0, y1, z0, x0, y1, z1, r * 0.85f, g * 0.85f, b * 0.85f, a, light);
    }

    private static void quad(VertexConsumer vc, Matrix4f m, Matrix3f n,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3,
                             float r, float g, float b, float a, int light) {
        vc.vertex(m, x0, y0, z0).color(r, g, b, a).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0, 1, 0).endVertex();
        vc.vertex(m, x1, y1, z1).color(r, g, b, a).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0, 1, 0).endVertex();
        vc.vertex(m, x2, y2, z2).color(r, g, b, a).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0, 1, 0).endVertex();
        vc.vertex(m, x3, y3, z3).color(r, g, b, a).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0, 1, 0).endVertex();
        vc.vertex(m, x3, y3, z3).color(r, g, b, a).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0, 1, 0).endVertex();
        vc.vertex(m, x2, y2, z2).color(r, g, b, a).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0, 1, 0).endVertex();
        vc.vertex(m, x1, y1, z1).color(r, g, b, a).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0, 1, 0).endVertex();
        vc.vertex(m, x0, y0, z0).color(r, g, b, a).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0, 1, 0).endVertex();
    }
}
