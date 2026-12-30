package com.skibidicraft.gmanmorph.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.skibidicraft.gmanmorph.GManMorphMod;
import com.skibidicraft.gmanmorph.morph.CharacterDef;
import com.skibidicraft.gmanmorph.morph.GManAbilities;
import com.skibidicraft.gmanmorph.morph.MorphManager;
import com.skibidicraft.gmanmorph.morph.MorphState;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public final class GManBeamAndShieldRenderer {
    public static final ResourceLocation BEAM_TEX = new ResourceLocation(GManMorphMod.MOD_ID, "textures/misc/beam.png");
    public static final ResourceLocation SHIELD_TEX = new ResourceLocation(GManMorphMod.MOD_ID, "textures/misc/shield.png");
    public static final ResourceLocation ORB_TEX = new ResourceLocation(GManMorphMod.MOD_ID, "textures/misc/orb.png");

    private GManBeamAndShieldRenderer() {}

    public static void render(PoseStack poseStack, float partialTick, Camera camera) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        Vec3 camPos = camera.getPosition();

        // Render active 3D shockwave/warp/summon/whip/slash/orbital effects
        GManVisualEffects.render(poseStack, buf, partialTick, camPos);

        boolean firstPerson = mc.options.getCameraType().isFirstPerson();
        float time = (mc.level.getGameTime() + partialTick);

        RenderType coreType = RenderType.beaconBeam(BEAM_TEX, false);
        RenderType haloType = RenderType.beaconBeam(BEAM_TEX, true);
        RenderType flareType = RenderType.beaconBeam(ORB_TEX, true);
        RenderType shieldType = RenderType.beaconBeam(SHIELD_TEX, true);

        boolean drewBeam = false;
        boolean drewShield = false;

        for (Player player : mc.level.players()) {
            MorphState state = MorphManager.get(player);
            boolean firing = state.isFiringBeam();
            boolean shielding = state.shieldTicks > 0;
            boolean tvScreen = state.isUsingTvScreen();
            if (!firing && !shielding && !tvScreen) continue;

            CharacterDef def = state.def();
            boolean isLocal = (player == mc.player);
            double px = Mth.lerp(partialTick, player.xo, player.getX());
            double py = Mth.lerp(partialTick, player.yo, player.getY());
            double pz = Mth.lerp(partialTick, player.zo, player.getZ());
            float bodyYaw = def.isObliterator()
                    ? Mth.rotLerp(partialTick, player.yHeadRotO, player.yHeadRot)
                    : Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
            float yawRad = -bodyYaw * Mth.DEG_TO_RAD;
            Vec3 forwardXZ = new Vec3(Math.sin(yawRad), 0, Math.cos(yawRad)).normalize();
            Vec3 rightXZ = new Vec3(-forwardXZ.z, 0, forwardXZ.x);

            float visH = state.isMorphed() ? def.visualHeight(state.sizeTier) : 1.8f;

            if (firing) {
                drewBeam = true;
                boolean isUlt = state.ultBeamTicks > 0;
                Vec3 target = GManAbilities.raycastTarget(player, isUlt ? 95.0 : GManAbilities.LASER_RANGE);
                int rgb = state.activeBeamColor();
                float r = ((rgb >> 16) & 0xFF) / 255f;
                float g = ((rgb >> 8) & 0xFF) / 255f;
                float b = (rgb & 0xFF) / 255f;
                float pulse = 0.88f + 0.14f * Mth.sin(time * 0.9f);
                float baseRadius = (0.09f + visH * 0.028f) * (isUlt ? 1.65f : 1.0f) * pulse;

                float[][] offsets = (state.isMorphed() && def.muzzleOffsets.length > 0)
                        ? def.muzzleOffsets
                        : new float[][]{{0.35f, 0.72f, 0.55f}};

                if (isLocal && firstPerson) {
                    Vec3 eye = player.getEyePosition(partialTick);
                    Vec3 look = player.getViewVector(partialTick).normalize();
                    Vec3 right = look.cross(new Vec3(0, 1, 0));
                    if (right.lengthSqr() < 1e-4) right = new Vec3(1, 0, 0);
                    else right = right.normalize();
                    Vec3 up = right.cross(look).normalize();

                    int count = Math.min(offsets.length, 4);
                    if (count == 1) {
                        Vec3 s = eye.add(look.scale(0.9)).add(right.scale(0.28)).add(up.scale(-0.22));
                        drawBeam(poseStack, buf, coreType, haloType, camPos, s, target, (isUlt ? 0.18f : 0.09f) * pulse, r, g, b);
                    } else {
                        for (int i = 0; i < count; i++) {
                            float side = (i % 2 == 0) ? -1f : 1f;
                            float row = (i >= 2) ? -0.34f : -0.18f;
                            float spread = (i >= 2) ? 0.52f : 0.24f;
                            Vec3 s = eye.add(look.scale(0.9)).add(right.scale(side * spread)).add(up.scale(row));
                            drawBeam(poseStack, buf, coreType, haloType, camPos, s, target, (isUlt ? 0.16f : 0.09f) * pulse, r, g, b);
                        }
                    }
                    if (isUlt) {
                        Vec3 coreStart = eye.add(look.scale(1.0)).add(up.scale(-0.42));
                        drawBeam(poseStack, buf, coreType, haloType, camPos, coreStart, target, 0.36f * pulse, r, g, b);
                        drawHelix(poseStack, buf, haloType, camPos, coreStart, target, 0.65f, time, r, g, b);
                    }
                    drawFlare(poseStack, buf, flareType, camera, camPos, target, isUlt ? 3.4f : 1.5f, r, g, b);
                } else {
                    for (float[] off : offsets) {
                        Vec3 start = new Vec3(px, py + off[1] * visH, pz)
                                .add(rightXZ.scale(off[0] * visH))
                                .add(forwardXZ.scale(off[2] * visH));
                        drawBeam(poseStack, buf, coreType, haloType, camPos, start, target, baseRadius, r, g, b);
                        drawFlare(poseStack, buf, flareType, camera, camPos, start, baseRadius * 3.4f, r, g, b);
                    }
                    if (isUlt) {
                        Vec3 coreStart = def.isObliterator()
                                ? new Vec3(px, py + visH * 13 / 48, pz).add(forwardXZ.scale(visH * 0.5))
                                : new Vec3(px, py + visH * 0.52, pz).add(forwardXZ.scale(visH * 0.42));
                        drawBeam(poseStack, buf, coreType, haloType, camPos, coreStart, target, baseRadius * 2.8f, r, g, b);
                        drawHelix(poseStack, buf, haloType, camPos, coreStart, target, baseRadius * 4.2f, time, r, g, b);
                        drawFlare(poseStack, buf, flareType, camera, camPos, coreStart, baseRadius * 6.8f, r, g, b);
                    }
                    drawFlare(poseStack, buf, flareType, camera, camPos, target, baseRadius * (isUlt ? 8.0f : 4.6f), r, g, b);
                }
            }

            if (tvScreen) {
                drewBeam = true;
                int rgb = state.activeTvScreenColor();
                float r = ((rgb >> 16) & 0xFF) / 255f;
                float g = ((rgb >> 8) & 0xFF) / 255f;
                float b = (rgb & 0xFF) / 255f;
                float pulse = 0.78f + 0.22f * Mth.sin(time * 1.3f);
                Vec3 screenCenter = new Vec3(px, py + visH * 0.80, pz).add(forwardXZ.scale(visH * 0.46));
                if (isLocal && firstPerson) {
                    Vec3 eye = player.getEyePosition(partialTick);
                    Vec3 look = player.getViewVector(partialTick).normalize();
                    drawFlare(poseStack, buf, flareType, camera, camPos, eye.add(look.scale(1.6)), 2.2f * pulse, r, g, b);
                } else {
                    drawFlare(poseStack, buf, flareType, camera, camPos, screenCenter, Math.max(2.0f, visH * 0.48f) * pulse, r, g, b);
                }
            }

            if (shielding) {
                drewShield = true;
                int srgb = state.shieldColor;
                float sr = ((srgb >> 16) & 0xFF) / 255f;
                float sg = ((srgb >> 8) & 0xFF) / 255f;
                float sb = (srgb & 0xFF) / 255f;
                float alpha = Math.min(0.72f, (state.shieldTicks / 15.0f) * 0.72f);
                if (isLocal && firstPerson) {
                    alpha *= 0.48f;
                }
                float shieldH = visH * 0.94f;
                float panelW = visH * 0.58f;
                float dist = visH * 0.68f;
                Vec3 center = new Vec3(px, py + visH * 0.48, pz).add(forwardXZ.scale(dist));

                poseStack.pushPose();
                poseStack.translate(center.x - camPos.x, center.y - camPos.y, center.z - camPos.z);
                poseStack.mulPose(Axis.YP.rotationDegrees(180.0f - bodyYaw));
                VertexConsumer vcShield = buf.getBuffer(shieldType);
                drawShieldPanel(poseStack, vcShield, 0, 0, 0, 0, panelW, shieldH, sr, sg, sb, alpha);
                drawShieldPanel(poseStack, vcShield, -panelW * 0.88f, 0, -panelW * 0.28f, 28f, panelW * 0.85f, shieldH, sr, sg, sb, alpha * 0.88f);
                drawShieldPanel(poseStack, vcShield, panelW * 0.88f, 0, -panelW * 0.28f, -28f, panelW * 0.85f, shieldH, sr, sg, sb, alpha * 0.88f);

                VertexConsumer vcEdge = buf.getBuffer(coreType);
                float edgeAlpha = Math.min(1.0f, alpha * 1.35f);
                float er = Math.min(1.0f, sr * 0.65f + 0.35f);
                float eg = Math.min(1.0f, sg * 0.65f + 0.35f);
                float eb = Math.min(1.0f, sb * 0.65f + 0.35f);
                drawShieldBorder(poseStack, vcEdge, 0, 0, 0, 0, panelW, shieldH, er, eg, eb, edgeAlpha);
                drawShieldBorder(poseStack, vcEdge, -panelW * 0.88f, 0, -panelW * 0.28f, 28f, panelW * 0.85f, shieldH, er, eg, eb, edgeAlpha * 0.9f);
                drawShieldBorder(poseStack, vcEdge, panelW * 0.88f, 0, -panelW * 0.28f, -28f, panelW * 0.85f, shieldH, er, eg, eb, edgeAlpha * 0.9f);
                poseStack.popPose();
            }
        }

        if (drewBeam || drewShield) {
            buf.endBatch(coreType);
            buf.endBatch(haloType);
        }
        if (drewBeam) {
            buf.endBatch(flareType);
        }
        if (drewShield) {
            buf.endBatch(shieldType);
        }
    }

    private static void drawBeam(PoseStack ps, MultiBufferSource buf, RenderType coreType, RenderType haloType,
                                 Vec3 camPos, Vec3 start, Vec3 end, float radius, float r, float g, float b) {
        Vec3 diff = end.subtract(start);
        double len = diff.length();
        if (len < 0.1) return;
        Vec3 dir = diff.scale(1.0 / len);
        Vec3 ref = Math.abs(dir.y) < 0.9 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
        Vec3 u = dir.cross(ref).normalize();
        Vec3 v = dir.cross(u).normalize();

        double sx = start.x - camPos.x, sy = start.y - camPos.y, sz = start.z - camPos.z;
        double ex = end.x - camPos.x, ey = end.y - camPos.y, ez = end.z - camPos.z;

        ps.pushPose();
        Matrix4f mat = ps.last().pose();
        Matrix3f norm = ps.last().normal();

        VertexConsumer vcCore = buf.getBuffer(coreType);
        float cr = radius * 0.55f;
        emitBeamQuad(vcCore, mat, norm, sx, sy, sz, ex, ey, ez, u.scale(cr), 1.0f, 1.0f, 0.94f, 1.0f);
        emitBeamQuad(vcCore, mat, norm, sx, sy, sz, ex, ey, ez, v.scale(cr), 1.0f, 1.0f, 0.94f, 1.0f);

        VertexConsumer vcHalo = buf.getBuffer(haloType);
        Vec3 d1 = u.add(v).normalize().scale(radius * 1.55f);
        Vec3 d2 = u.subtract(v).normalize().scale(radius * 1.55f);
        emitBeamQuad(vcHalo, mat, norm, sx, sy, sz, ex, ey, ez, d1, r, g, b, 0.56f);
        emitBeamQuad(vcHalo, mat, norm, sx, sy, sz, ex, ey, ez, d2, r, g, b, 0.56f);

        ps.popPose();
    }

    private static void drawHelix(PoseStack ps, MultiBufferSource buf, RenderType haloType,
                                  Vec3 camPos, Vec3 start, Vec3 end, float helixRad, float time,
                                  float r, float g, float b) {
        Vec3 diff = end.subtract(start);
        double len = diff.length();
        if (len < 1.0) return;
        Vec3 dir = diff.scale(1.0 / len);
        Vec3 ref = Math.abs(dir.y) < 0.9 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
        Vec3 u = dir.cross(ref).normalize();
        Vec3 v = dir.cross(u).normalize();

        int steps = Math.min(24, Math.max(8, (int) (len / 2.2)));
        VertexConsumer vc = buf.getBuffer(haloType);
        ps.pushPose();
        Matrix4f mat = ps.last().pose();
        Matrix3f norm = ps.last().normal();

        Vec3 prevPt = null;
        for (int i = 0; i <= steps; i++) {
            double frac = (double) i / steps;
            double ang = frac * len * 0.45 - time * 0.6;
            Vec3 pt = start.lerp(end, frac)
                    .add(u.scale(Math.cos(ang) * helixRad))
                    .add(v.scale(Math.sin(ang) * helixRad));
            if (prevPt != null) {
                Vec3 segHalf = u.scale(helixRad * 0.22);
                emitBeamQuad(vc, mat, norm,
                        prevPt.x - camPos.x, prevPt.y - camPos.y, prevPt.z - camPos.z,
                        pt.x - camPos.x, pt.y - camPos.y, pt.z - camPos.z,
                        segHalf, r, g, b, 0.72f);
            }
            prevPt = pt;
        }
        ps.popPose();
    }

    private static void emitBeamQuad(VertexConsumer vc, Matrix4f mat, Matrix3f norm,
                                     double sx, double sy, double sz, double ex, double ey, double ez,
                                     Vec3 half, float r, float g, float b, float a) {
        float x0 = (float) (sx - half.x), y0 = (float) (sy - half.y), z0 = (float) (sz - half.z);
        float x1 = (float) (sx + half.x), y1 = (float) (sy + half.y), z1 = (float) (sz + half.z);
        float x2 = (float) (ex + half.x), y2 = (float) (ey + half.y), z2 = (float) (ez + half.z);
        float x3 = (float) (ex - half.x), y3 = (float) (ey - half.y), z3 = (float) (ez - half.z);

        vc.vertex(mat, x0, y0, z0).color(r, g, b, a).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        vc.vertex(mat, x1, y1, z1).color(r, g, b, a).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        vc.vertex(mat, x2, y2, z2).color(r, g, b, a).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        vc.vertex(mat, x3, y3, z3).color(r, g, b, a).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();

        vc.vertex(mat, x3, y3, z3).color(r, g, b, a).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        vc.vertex(mat, x2, y2, z2).color(r, g, b, a).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        vc.vertex(mat, x1, y1, z1).color(r, g, b, a).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        vc.vertex(mat, x0, y0, z0).color(r, g, b, a).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
    }

    private static void drawFlare(PoseStack ps, MultiBufferSource buf, RenderType rt, Camera cam,
                                  Vec3 camPos, Vec3 pos, float size, float r, float g, float b) {
        ps.pushPose();
        ps.translate(pos.x - camPos.x, pos.y - camPos.y, pos.z - camPos.z);
        ps.mulPose(cam.rotation());
        ps.mulPose(Axis.YP.rotationDegrees(180.0F));
        Matrix4f mat = ps.last().pose();
        Matrix3f norm = ps.last().normal();
        VertexConsumer vc = buf.getBuffer(rt);
        float h = size * 0.5f;
        vc.vertex(mat, -h, -h, 0).color(r, g, b, 0.92f).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        vc.vertex(mat, h, -h, 0).color(r, g, b, 0.92f).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        vc.vertex(mat, h, h, 0).color(r, g, b, 0.92f).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        vc.vertex(mat, -h, h, 0).color(r, g, b, 0.92f).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();

        vc.vertex(mat, -h, h, 0).color(r, g, b, 0.92f).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        vc.vertex(mat, h, h, 0).color(r, g, b, 0.92f).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        vc.vertex(mat, h, -h, 0).color(r, g, b, 0.92f).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        vc.vertex(mat, -h, -h, 0).color(r, g, b, 0.92f).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 1, 0).endVertex();
        ps.popPose();
    }

    private static void drawShieldPanel(PoseStack ps, VertexConsumer vc, float ox, float oy, float oz,
                                        float rotY, float w, float h, float r, float g, float b, float alpha) {
        ps.pushPose();
        ps.translate(ox, oy, oz);
        ps.mulPose(Axis.YP.rotationDegrees(rotY));
        Matrix4f mat = ps.last().pose();
        Matrix3f norm = ps.last().normal();
        float hw = w * 0.5f;
        float hh = h * 0.5f;
        vc.vertex(mat, -hw, -hh, 0).color(r, g, b, alpha).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 0, 1).endVertex();
        vc.vertex(mat, hw, -hh, 0).color(r, g, b, alpha).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 0, 1).endVertex();
        vc.vertex(mat, hw, hh, 0).color(r, g, b, alpha).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 0, 1).endVertex();
        vc.vertex(mat, -hw, hh, 0).color(r, g, b, alpha).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 0, 1).endVertex();

        vc.vertex(mat, -hw, hh, 0).color(r, g, b, alpha).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 0, -1).endVertex();
        vc.vertex(mat, hw, hh, 0).color(r, g, b, alpha).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 0, -1).endVertex();
        vc.vertex(mat, hw, -hh, 0).color(r, g, b, alpha).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 0, -1).endVertex();
        vc.vertex(mat, -hw, -hh, 0).color(r, g, b, alpha).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 0, -1).endVertex();
        ps.popPose();
    }

    private static void drawShieldBorder(PoseStack ps, VertexConsumer vc, float ox, float oy, float oz,
                                         float rotY, float w, float h, float r, float g, float b, float alpha) {
        ps.pushPose();
        ps.translate(ox, oy, oz);
        ps.mulPose(Axis.YP.rotationDegrees(rotY));
        Matrix4f mat = ps.last().pose();
        Matrix3f norm = ps.last().normal();
        float hw = w * 0.5f;
        float hh = h * 0.5f;
        float t = Math.max(0.06f, w * 0.035f);
        emitBorderRect(vc, mat, norm, -hw, hh - t, hw, hh + t, 0.01f, r, g, b, alpha);
        emitBorderRect(vc, mat, norm, -hw, -hh - t, hw, -hh + t, 0.01f, r, g, b, alpha);
        emitBorderRect(vc, mat, norm, -hw - t, -hh, -hw + t, hh, 0.01f, r, g, b, alpha);
        emitBorderRect(vc, mat, norm, hw - t, -hh, hw + t, hh, 0.01f, r, g, b, alpha);
        ps.popPose();
    }

    private static void emitBorderRect(VertexConsumer vc, Matrix4f mat, Matrix3f norm,
                                       float x0, float y0, float x1, float y1, float z,
                                       float r, float g, float b, float alpha) {
        vc.vertex(mat, x0, y0, z).color(r, g, b, alpha).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 0, 1).endVertex();
        vc.vertex(mat, x1, y0, z).color(r, g, b, alpha).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 0, 1).endVertex();
        vc.vertex(mat, x1, y1, z).color(r, g, b, alpha).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 0, 1).endVertex();
        vc.vertex(mat, x0, y1, z).color(r, g, b, alpha).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 0, 1).endVertex();

        vc.vertex(mat, x0, y1, z).color(r, g, b, alpha).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 0, -1).endVertex();
        vc.vertex(mat, x1, y1, z).color(r, g, b, alpha).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 0, -1).endVertex();
        vc.vertex(mat, x1, y0, z).color(r, g, b, alpha).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 0, -1).endVertex();
        vc.vertex(mat, x0, y0, z).color(r, g, b, alpha).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(norm, 0, 0, -1).endVertex();
    }
}
