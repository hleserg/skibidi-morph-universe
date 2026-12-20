package com.skibidicraft.gmanmorph.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.skibidicraft.gmanmorph.client.GManClientState;
import com.skibidicraft.gmanmorph.entity.BaseNpcEntity;
import com.skibidicraft.gmanmorph.morph.CharacterDef;
import com.skibidicraft.gmanmorph.morph.CharacterRegistry;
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

            GManMorphAnimatable anim = GManClientState.getAnimatable(entity.getUUID(), def);
            anim.updateFrom(null, false, false, true, netHeadYaw, headPitch, false);

            float scale = entity.getVisualHeight() / def.rawHeight;
            GManMorphRenderer renderer = GManClientState.getRenderer(def);
            renderer.renderForPlayer(poseStack, anim, bufferSource, bodyYaw, partialTick, packedLight, scale);
        }
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(BaseNpcEntity entity) {
        CharacterDef def = resolveDef(entity);
        return def.texture != null ? def.texture : GManBeamAndShieldRenderer.BEAM_TEX;
    }
}
