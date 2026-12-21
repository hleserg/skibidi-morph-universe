package com.skibidicraft.gmanmorph.item;

import com.skibidicraft.gmanmorph.entity.BaseNpcEntity;
import com.skibidicraft.gmanmorph.morph.GManSounds;
import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket;
import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket.EffectKind;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class GoldenPlungerItem extends Item {
    public GoldenPlungerItem() {
        super(new Properties().stacksTo(1).rarity(Rarity.EPIC));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
            sp.getCooldowns().addCooldown(this, 24);
            Vec3 eye = sp.getEyePosition();
            Vec3 look = sp.getLookAngle().normalize();

            // Raycast 12 blocks for any living enemy/Skibidi target (protecting BaseNpcEntity & tamed pets)
            LivingEntity best = null;
            double bestScore = Double.MAX_VALUE;
            AABB search = sp.getBoundingBox().expandTowards(look.scale(12.5)).inflate(2.2);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, search, ent ->
                    ent != sp && ent.isAlive()
                            && !(ent instanceof BaseNpcEntity)
                            && !(ent instanceof TamableAnimal ta && ta.isTame()))) {
                Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
                double dist = to.length();
                if (dist > 12.5 || dist < 0.2) continue;
                double dot = to.normalize().dot(look);
                if (dot < 0.84) continue;
                double score = dist * (1.2 - dot);
                if (score < bestScore) {
                    bestScore = score;
                    best = e;
                }
            }

            if (best != null) {
                // MEME FLUSH!
                best.hurt(sl.damageSources().playerAttack(sp), 32.0f);
                best.setDeltaMovement(best.getDeltaMovement().x * 0.2, 1.08, best.getDeltaMovement().z * 0.2);
                best.hurtMarked = true;
                GManSounds.playFlush(sl, best.getX(), best.getY(), best.getZ(), 1.25f);
                GManSounds.playPlunger(sl, sp.getX(), sp.getY(), sp.getZ(), 1.0f);
                sl.sendParticles(ParticleTypes.SPLASH, best.getX(), best.getY() + 0.8, best.getZ(), 28, 0.8, 0.7, 0.8, 0.25);
                sl.sendParticles(ParticleTypes.BUBBLE_POP, best.getX(), best.getY() + 1.0, best.getZ(), 14, 0.6, 0.6, 0.6, 0.12);
                S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, best.position().add(0, 0.3, 0),
                        sp.getYRot(), 6.5f, 0x33CCFF, 16);
                sp.displayClientMessage(Component.translatable("msg.gman_morph.plunger_flush", best.getDisplayName()), true);
            } else {
                // Plungerman Grapple Dash!
                Vec3 dash = new Vec3(look.x * 1.45, Math.max(0.42, look.y * 0.9 + 0.25), look.z * 1.45);
                sp.setDeltaMovement(dash);
                sp.fallDistance = 0.0f;
                sp.hurtMarked = true;
                GManSounds.playPlunger(sl, sp.getX(), sp.getY(), sp.getZ(), 1.1f);
                S2CSpawnEffectPacket.send(sl, EffectKind.WARP_RING, sp.position().add(0, 1.0, 0),
                        sp.getYRot(), 3.2f, 0x33BBFF, 14);
                sp.displayClientMessage(Component.translatable("msg.gman_morph.plunger_dash"), true);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("item.gman_morph.golden_plunger.tip"));
    }
}
