package com.skibidicraft.gmanmorph.client.render;

import com.skibidicraft.gmanmorph.morph.CharacterDef;
import com.skibidicraft.gmanmorph.morph.MorphState;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;
import software.bernie.geckolib.util.RenderUtils;

import java.util.UUID;

public class GManMorphAnimatable implements GeoAnimatable {
    private final UUID playerId;
    private final CharacterDef def;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public boolean moving;
    public boolean flying;
    public boolean grounded = true;
    public boolean attacking;
    public boolean shielding;
    public boolean dashing;
    public boolean inPreview;
    public float netHeadYaw;
    public float headPitch;

    public GManMorphAnimatable(UUID playerId, CharacterDef def) {
        this.playerId = playerId;
        this.def = def;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public CharacterDef getDef() {
        return def;
    }

    public void updateFrom(MorphState state, boolean moving, boolean flying, boolean grounded,
                           float netHeadYaw, float headPitch, boolean inPreview) {
        this.moving = moving;
        this.flying = flying;
        this.grounded = grounded;
        this.attacking = state != null && (state.isFiringBeam() || state.isUsingTvScreen()
                || state.isUsingVacuum() || state.attackAnimTicks > 0);
        this.shielding = state != null && state.shieldTicks > 0;
        this.dashing = state != null && state.dashTicks > 0;
        this.netHeadYaw = netHeadYaw;
        this.headPitch = headPitch;
        this.inPreview = inPreview;
    }

    public void updateForNpc(boolean attacking, float netHeadYaw, float headPitch) {
        this.moving = false;
        this.flying = false;
        this.grounded = true;
        this.attacking = attacking;
        this.shielding = false;
        this.dashing = false;
        this.netHeadYaw = netHeadYaw;
        this.headPitch = headPitch;
        this.inPreview = false;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 4, this::predicate));
    }

    private PlayState predicate(AnimationState<GManMorphAnimatable> event) {
        String anim = null;
        if (dashing && def.dashAnim != null) {
            anim = def.dashAnim;
        } else if (shielding && def.shieldAnim != null) {
            anim = def.shieldAnim;
        } else if (attacking && def.attackAnim != null) {
            anim = def.attackAnim;
        } else if ((flying || moving) && def.walkAnim != null) {
            anim = def.walkAnim;
        } else if (def.idleAnim != null) {
            anim = def.idleAnim;
        }
        if (anim != null) {
            event.getController().setAnimation(RawAnimation.begin().thenLoop(anim));
            return PlayState.CONTINUE;
        }
        return PlayState.STOP;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public double getTick(Object object) {
        return RenderUtils.getCurrentTick();
    }
}
