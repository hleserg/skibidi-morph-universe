package com.skibidicraft.gmanmorph.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.skibidicraft.gmanmorph.client.GManClientState;
import com.skibidicraft.gmanmorph.entity.BaseNpcEntity;
import com.skibidicraft.gmanmorph.morph.CharacterDef;
import com.skibidicraft.gmanmorph.morph.CharacterRegistry;
import com.skibidicraft.gmanmorph.portal.PalaceBattle;
import com.skibidicraft.gmanmorph.portal.PalaceLab;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class BaseNpcRenderer extends EntityRenderer<BaseNpcEntity> {

    public BaseNpcRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0.0f;
    }

    private CharacterDef resolveDef(BaseNpcEntity entity) {
        CharacterDef def = CharacterRegistry.byIdOrNull(entity.getFormId());
        if (def == null || !def.isAvailable() || def.geo == null || def.texture == null) {
            return CharacterRegistry.byId("titan_astro_duchess");
        }
        return def;
    }

    @Override
    public void render(BaseNpcEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        CharacterDef def = resolveDef(entity);
        if (def.geo != null && def.texture != null) {
            float bodyYaw = entity.getStationYaw();
            float headYaw = Mth.rotLerp(partialTick, entity.yHeadRotO, entity.yHeadRot);
            float netHeadYaw = Mth.wrapDegrees(headYaw - bodyYaw);
            float headPitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());

            float age = entity.tickCount + partialTick + ((entity.getId() * 11) % 67);
            String role = entity.getRole();
            String lk = entity.getLandmarkKey();
            boolean dancing = entity.getDanceTicks() > 0;
            boolean speakerRave = "speaker".equals(lk) || "titan_speaker".equals(role);

            poseStack.pushPose();
            // Lively procedural motion by role & active meme dance state
            boolean royal = PalaceBattle.isPalaceNpc(entity);
            if (royal && !PalaceLab.PROFESSOR.equals(role)) {
                // Tilt around the feet along the local forward axis, towards the wearer.
                poseStack.mulPose(Axis.YP.rotationDegrees(-bodyYaw));
                if (dancing) {
                    float bow = Mth.sin((entity.getDanceTicks() - partialTick) * Mth.PI / PalaceBattle.BOW_TICKS);
                    poseStack.translate(0, -0.18 * bow, 0);
                    poseStack.mulPose(Axis.XP.rotationDegrees(bow * 38));
                } else if (entity.getPoseTicks() > 0) {
                    float hit = Mth.sin((entity.getPoseTicks() - partialTick) * Mth.PI / 8);
                    poseStack.translate(0, 0.12 * hit, 0.45 * hit);
                    poseStack.mulPose(Axis.XP.rotationDegrees(12 * hit));
                }
                poseStack.mulPose(Axis.YP.rotationDegrees(bodyYaw));
            } else if (dancing || speakerRave) {
                float speed = dancing ? 0.48f : 0.34f;
                float bounceAmp = dancing ? 0.24f : 0.12f;
                float rollAmp = dancing ? 8.5f : 4.0f;
                float bounce = Math.abs(Mth.sin(age * speed)) * bounceAmp;
                float roll = Mth.sin(age * (speed * 0.5f)) * rollAmp;
                poseStack.translate(0.0, bounce, 0.0);
                poseStack.mulPose(Axis.ZP.rotationDegrees(roll));
            } else if ("holy_meme".equals(role) || "astro_boss".equals(role)) {
                float hover = 0.22f * Mth.sin(age * 0.11f) + 0.18f;
                poseStack.translate(0.0, hover, 0.0);
                poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.sin(age * 0.06f) * 2.5f));
            } else if ("ep1_skibidi".equals(role)) {
                float bob = Math.abs(Mth.sin(age * 0.38f)) * 0.14f;
                poseStack.translate(0.0, bob, 0.0);
                poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.sin(age * 0.24f) * 6.5f));
            } else if ("cathedral".equals(lk) && "assistant".equals(role)) {
                float bow = Math.max(0.0f, Mth.sin(age * 0.14f)) * 12.0f;
                poseStack.mulPose(Axis.XP.rotationDegrees(bow));
            } else if ("secret_agent".equals(role)) {
                int cycle = ((int) age) % 42;
                if (cycle < 3) {
                    float gx = Mth.sin(age * 7.3f) * 0.09f;
                    float gz = Mth.cos(age * 5.9f) * 0.09f;
                    poseStack.translate(gx, 0.04f, gz);
                }
            } else if ("pov_camera".equals(role)) {
                float shiver = Mth.sin(age * 0.85f) * 1.4f;
                poseStack.mulPose(Axis.ZP.rotationDegrees(shiver));
            } else if ("soviet_officer".equals(role)) {
                float check = Mth.sin(age * 0.14f) * 3.5f;
                poseStack.mulPose(Axis.XP.rotationDegrees(check));
            } else if ("soviet_guard".equals(role)) {
                float march = Math.abs(Mth.sin(age * 0.18f)) * 0.06f;
                poseStack.translate(0.0, march, 0.0);
                poseStack.mulPose(Axis.YP.rotationDegrees(Mth.sin(age * 0.05f) * 14.0f));
            } else {
                // Subtle breathing life even for guards & titans
                float sway = Mth.sin(age * 0.08f) * 1.5f;
                poseStack.mulPose(Axis.ZP.rotationDegrees(sway));
            }

            GManMorphAnimatable anim = GManClientState.getAnimatable(entity.getUUID(), def);
            anim.updateForNpc(entity.getPoseTicks() > 0, netHeadYaw, headPitch);
            if (royal) anim.moving = Math.abs(entity.getX() - entity.xo) + Math.abs(entity.getZ() - entity.zo) > 0.01;

            float scale = entity.getVisualHeight() / def.rawHeight;
            GManMorphRenderer renderer = GManClientState.getRenderer(def);
            renderer.renderForPlayer(poseStack, anim, bufferSource, bodyYaw, partialTick, packedLight, scale);
            poseStack.popPose();
        }
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(BaseNpcEntity entity) {
        CharacterDef def = resolveDef(entity);
        return def.texture != null ? def.texture : GManBeamAndShieldRenderer.BEAM_TEX;
    }
}
