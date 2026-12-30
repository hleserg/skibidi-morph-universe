package com.skibidicraft.gmanmorph.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.skibidicraft.gmanmorph.morph.MorphState;
import com.skibidicraft.gmanmorph.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;

/** Twin launchers in camera space. The muzzle points down local -Z. */
final class BastionArms {
    private static final int CARBON = 0x182439, GUNMETAL = 0x435672, EDGE = 0x8197AE;
    private static final int CERAMIC = 0xE2EDF3, CYAN = 0x21ECFF, AMBER = 0xFF9118;
    private static final float CORNER = 0.414214f; // tan(pi / 8), radius measured to a flat
    private static final float[] X = {1, CORNER, -CORNER, -1, -1, -CORNER, CORNER, 1};
    private static final float[] Y = {CORNER, 1, 1, CORNER, -CORNER, -1, -1, -CORNER};

    private BastionArms() {}

    static void render(PoseStack pose, MultiBufferSource buffers, Minecraft mc, MorphState state, float partialTick) {
        float time = mc.player.tickCount + partialTick;
        // The local cooldown is interpolated each frame, even between server state updates.
        float remaining = mc.player.getCooldowns().getCooldownPercent(ModItems.SKILL_SLOT_1.get(), partialTick);
        float elapsed = (1 - remaining) * Math.max(8, state.slotCooldownMax[0]);
        float kick = remaining > 0 ? Mth.clamp(1 - elapsed / 7f, 0, 1) : 0;
        kick *= kick;
        float blade = mc.player.getCooldowns().getCooldownPercent(ModItems.SKILL_SLOT_2.get(), partialTick);
        float slashAge = (1 - blade) * Math.max(8, state.slotCooldownMax[1]);
        float slash = blade > 0 && slashAge < 9 ? Mth.sin(Mth.PI * slashAge / 9) : 0;
        int light = mc.getEntityRenderDispatcher().getPackedLightCoords(mc.player, partialTick);
        // Keep both muzzles on screen on narrower viewports.
        float aspect = (float) mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getHeight());
        float spread = Mth.clamp(aspect * .42f, .52f, .84f);

        VertexConsumer armor = buffers.getBuffer(RenderType.entityCutoutNoCull(FirstPersonMorphRenderer.FP_ARMOR_TEX));
        for (int side = -1; side <= 1; side += 2) {
            arm(pose, armor, light, side, spread, time, kick, slash, false);
        }
        VertexConsumer glow = buffers.getBuffer(RenderType.entityCutoutNoCull(GManBeamAndShieldRenderer.BEAM_TEX));
        for (int side = -1; side <= 1; side += 2) {
            arm(pose, glow, LightTexture.FULL_BRIGHT, side, spread, time, kick, slash, true);
        }
    }

    private static void arm(PoseStack ps, VertexConsumer vc, int light, int side, float spread, float time,
                            float kick, float slash, boolean glow) {
        ps.pushPose();
        try {
            float bob = Mth.sin(time * .135f + side * .24f) * .009f;
            float swing = side > 0 ? slash : 0;
            ps.translate(side * spread - .19f * swing, -.465f + bob + .08f * swing, -.90f + .115f * kick);
            ps.mulPose(Axis.YP.rotationDegrees(side * 9f + swing * 11f));
            ps.mulPose(Axis.XP.rotationDegrees(8f + 6f * kick));
            ps.mulPose(Axis.ZP.rotationDegrees(-side * 5f + swing * 31f));
            if (glow) {
                band(ps, vc, -.692f, .184f, -.665f, .184f, kick > .2f ? 0xFFF9DE : AMBER, light);
                band(ps, vc, -.495f, .172f, -.449f, .172f, CYAN, light);
                band(ps, vc, -.254f, .197f, -.218f, .197f, CYAN, light);
                band(ps, vc, .018f, .224f, .040f, .224f, CYAN, light);
                if (kick > .1f) {
                    band(ps, vc, -.75f, .125f, -.80f - kick * .43f, .008f, 0xFFE992, light);
                }
            } else {
                // Flared muzzle, cooling jacket and stepped breech.
                band(ps, vc, -.75f, .194f, -.724f, .206f, EDGE, light);
                band(ps, vc, -.724f, .206f, -.692f, .206f, CARBON, light);
                band(ps, vc, -.692f, .206f, -.692f, .17f, GUNMETAL, light);
                band(ps, vc, -.692f, .17f, -.665f, .17f, CARBON, light);
                band(ps, vc, -.665f, .198f, -.635f, .198f, GUNMETAL, light);
                band(ps, vc, -.635f, .198f, -.61f, .167f, EDGE, light);
                band(ps, vc, -.61f, .167f, -.26f, .167f, CARBON, light);
                for (int i = 0; i < 3; i++) {
                    float z = -.585f + i * .031f;
                    band(ps, vc, z, .181f, z + .018f, .181f, GUNMETAL, light);
                    band(ps, vc, z + .018f, .181f, z + .024f, .167f, EDGE, light);
                }
                band(ps, vc, -.438f, .186f, -.295f, .186f, GUNMETAL, light);
                band(ps, vc, -.295f, .186f, -.265f, .21f, EDGE, light);
                band(ps, vc, -.265f, .21f, -.255f, .193f, CARBON, light);
                band(ps, vc, -.255f, .193f, -.212f, .193f, CARBON, light);
                band(ps, vc, -.212f, .193f, -.184f, .221f, EDGE, light);
                band(ps, vc, -.184f, .221f, .14f, .221f, CARBON, light);
                band(ps, vc, .14f, .221f, .17f, .235f, GUNMETAL, light);
                band(ps, vc, .17f, .235f, .53f, .235f, GUNMETAL, light);
            }
            // Top and inner faces carry the visible rails, ceramic plates and status lights.
            for (int i = 0; i < 3; i++) {
                if (glow) {
                    box(ps, vc, -.013f, .198f, -.422f, .013f, .204f, -.299f, CYAN, light);
                    box(ps, vc, -.015f, .236f, -.15f, .015f, .245f, -.005f, CYAN, light);
                    for (int j = 0; j < 3; j++) {
                        float z = .065f + .024f * j;
                        box(ps, vc, -.044f, .235f, z, .044f, .24f, z + .011f, AMBER, light);
                    }
                } else {
                    box(ps, vc, -.04f, .18f, -.435f, .04f, .2f, -.295f, CARBON, light);
                    box(ps, vc, -.08f, .214f, -.17f, .08f, .238f, .003f, GUNMETAL, light);
                    box(ps, vc, -.066f, .215f, .051f, .066f, .236f, .134f, CARBON, light);
                    box(ps, vc, -.085f, .23f, .178f, .085f, .253f, .49f, CERAMIC, light);
                    box(ps, vc, -.073f, .185f, -.408f, -.044f, .194f, -.305f, CERAMIC, light);
                    box(ps, vc, .044f, .185f, -.408f, .073f, .194f, -.305f, CERAMIC, light);
                }
                ps.mulPose(Axis.ZP.rotationDegrees(45f * side));
            }
            if (side > 0) {
                ps.mulPose(Axis.ZP.rotationDegrees(-135));
                ps.translate(.215, .105, -.34);
                ps.mulPose(Axis.YP.rotationDegrees(-14));
                ps.mulPose(Axis.XP.rotationDegrees(14));
                if (glow) {
                    ps.scale(.67f, 1.57f, 1);
                    band(ps, vc, .01f, .043f, -.55f, .043f, 0xFF5410, light);
                    band(ps, vc, -.55f, .043f, -.79f, 0, 0xFF7C0D, light);
                    box(ps, vc, -.047f, -.008f, -.575f, -.042f, .009f, -.02f, 0xFFEF86, light);
                } else {
                    box(ps, vc, -.075f, -.093f, -.02f, .071f, .069f, .172f, GUNMETAL, light);
                    box(ps, vc, -.078f, -.06f, -.037f, .075f, .074f, -.013f, CARBON, light);
                }
            }
        } finally {
            ps.popPose();
        }
    }

    private static void box(PoseStack ps, VertexConsumer vc, float x, float y, float z,
                            float x1, float y1, float z1, int rgb, int light) {
        FirstPersonMorphRenderer.drawBox(ps, vc, x, y, z, x1, y1, z1,
                (rgb >> 16) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, 1, light);
    }

    /** Join two octagons. Varying radius gives raised collars and chamfered shoulders. */
    private static void band(PoseStack ps, VertexConsumer vc, float z0, float r0, float z1, float r1,
                             int rgb, int light) {
        var pose = ps.last();
        for (int i = 0; i < 8; i++) {
            int j = (i + 1) & 7;
            float nx = (X[i] + X[j]) * .5f, ny = (Y[i] + Y[j]) * .5f;
            float shade = .86f + ny * .14f;
            float red = (rgb >> 16) * shade / 255, green = (rgb >> 8 & 255) * shade / 255, blue = (rgb & 255) * shade / 255;
            for (int v = 0; v < 4; v++) {
                int k = v == 0 || v == 3 ? i : j;
                float r = v < 2 ? r0 : r1;
                vc.vertex(pose.pose(), X[k] * r, Y[k] * r, v < 2 ? z0 : z1)
                        .color(red, green, blue, 1).uv(k == i ? .04f : .45f, v < 2 ? .04f : .45f)
                        .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                        .normal(pose.normal(), nx, ny, 0).endVertex();
            }
        }
    }
}
