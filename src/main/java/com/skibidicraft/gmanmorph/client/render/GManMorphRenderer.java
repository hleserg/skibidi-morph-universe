package com.skibidicraft.gmanmorph.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.skibidicraft.gmanmorph.GManMorphMod;
import com.skibidicraft.gmanmorph.morph.CharacterDef;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoObjectRenderer;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class GManMorphRenderer extends GeoObjectRenderer<GManMorphAnimatable> {
    private static final Set<String> LOGGED_ERRORS = ConcurrentHashMap.newKeySet();
    private final CharacterDef def;

    public GManMorphRenderer(CharacterDef def) {
        super(new FormGeoModel(def));
        this.def = def;
        if (def.glowTexture != null) {
            this.addRenderLayer(new GManGlowLayer(this, def.glowTexture));
        }
    }

    @Override
    public long getInstanceId(GManMorphAnimatable animatable) {
        return animatable.getPlayerId().getLeastSignificantBits();
    }

    @Override
    public RenderType getRenderType(GManMorphAnimatable animatable, ResourceLocation texture,
                                    @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityCutoutNoCull(texture);
    }

    @Override
    public void preRender(PoseStack poseStack, GManMorphAnimatable animatable, BakedGeoModel model,
                          MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender,
                          float partialTick, int packedLight, int packedOverlay,
                          float red, float green, float blue, float alpha) {
        // Intentionally omit GeoObjectRenderer's default (0.5, 0.51, 0.5) block offset!
        this.objectRenderTranslations = new Matrix4f(poseStack.last().pose());
        scaleModelForRender(this.scaleWidth, this.scaleHeight, poseStack, animatable, model,
                isReRender, partialTick, packedLight, packedOverlay);
    }

    @Override
    public void renderRecursively(PoseStack poseStack, GManMorphAnimatable animatable, GeoBone bone,
                                  RenderType renderType, MultiBufferSource bufferSource, VertexConsumer buffer,
                                  boolean isReRender, float partialTick, int packedLight, int packedOverlay,
                                  float red, float green, float blue, float alpha) {
        String name = bone.getName().toLowerCase();
        // Skip baked-in static 130-400 block laser beam cubes; our dynamic aimed beams replace them
        if (name.startsWith("lisr") || name.startsWith("lasirs") || name.equals("lazer") || name.startsWith("lazer")) {
            return;
        }
        // Only hide exact "lasir" on G-Man models (on Scientist 4.0, lasir/lasir2..4 are the cannon barrels!)
        if (name.equals("lasir") && def.id.startsWith("gman_")) {
            return;
        }
        // Built-in shield bone ("hit" = щит on G-Man 4.0 / Titan Cameraman 2.0)
        if (name.equals("hit")) {
            if (!animatable.shielding) {
                return;
            }
            bone.setScaleY(1.0f);
        }
        // Jetpack flames: hide when idle on ground (preserve ogonmlot hammer flame)
        if (name.startsWith("ogon") && !name.equals("ogonmlot")
                && animatable.grounded && !animatable.flying && !animatable.dashing && !animatable.inPreview) {
            return;
        }
        super.renderRecursively(poseStack, animatable, bone, renderType, bufferSource, buffer,
                isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
    }

    public void renderForPlayer(PoseStack poseStack, GManMorphAnimatable animatable,
                                MultiBufferSource bufferSource, float bodyYaw,
                                float partialTick, int packedLight, float scale) {
        if (def.geo == null || def.texture == null) return;
        poseStack.pushPose();
        try {
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
            this.animatable = animatable;
            this.withScale(scale);
            RenderType rt = getRenderType(animatable, def.texture, bufferSource, partialTick);
            // Call defaultRender directly so we never replace the caller's bufferSource (critical for Oculus/GUI!)
            this.defaultRender(poseStack, animatable, bufferSource, rt, bufferSource.getBuffer(rt),
                    bodyYaw, partialTick, packedLight);
        } catch (Throwable t) {
            if (LOGGED_ERRORS.add(def.id)) {
                GManMorphMod.LOGGER.error("Failed to render morph character {}", def.id, t);
            }
        } finally {
            poseStack.popPose();
        }
    }

    private static final class FormGeoModel extends GeoModel<GManMorphAnimatable> {
        private final CharacterDef def;

        FormGeoModel(CharacterDef def) {
            this.def = def;
        }

        @Override
        public ResourceLocation getModelResource(GManMorphAnimatable animatable) {
            return def.geo;
        }

        @Override
        public ResourceLocation getTextureResource(GManMorphAnimatable animatable) {
            return def.texture;
        }

        @Override
        public ResourceLocation getAnimationResource(GManMorphAnimatable animatable) {
            return def.animation;
        }

        @Override
        public void setCustomAnimations(GManMorphAnimatable animatable, long instanceId, AnimationState<GManMorphAnimatable> animationState) {
            super.setCustomAnimations(animatable, instanceId, animationState);
            if (animatable.inPreview) return;
            CoreGeoBone head = this.getAnimationProcessor().getBone("head");
            if (head == null) head = this.getAnimationProcessor().getBone("Head");
            if (head == null) head = this.getAnimationProcessor().getBone("golova");
            if (head != null) {
                float yaw = Mth.clamp(animatable.netHeadYaw, -45.0f, 45.0f) * Mth.DEG_TO_RAD;
                float pitch = Mth.clamp(animatable.headPitch, -30.0f, 30.0f) * Mth.DEG_TO_RAD;
                head.setRotY(yaw * 0.65f);
                head.setRotX(-pitch * 0.55f);
            }
        }
    }

    private static final class GManGlowLayer extends GeoRenderLayer<GManMorphAnimatable> {
        private final ResourceLocation glowTex;

        GManGlowLayer(GeoRenderer<GManMorphAnimatable> renderer, ResourceLocation glowTex) {
            super(renderer);
            this.glowTex = glowTex;
        }

        @Override
        public void render(PoseStack poseStack, GManMorphAnimatable animatable, BakedGeoModel bakedModel,
                           RenderType renderType, MultiBufferSource bufferSource, VertexConsumer buffer,
                           float partialTick, int packedLight, int packedOverlay) {
            RenderType glowType = RenderType.eyes(glowTex);
            getRenderer().reRender(bakedModel, poseStack, bufferSource, animatable, glowType,
                    bufferSource.getBuffer(glowType), partialTick, LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY, 1.0f, 1.0f, 1.0f, 1.0f);
        }
    }
}
