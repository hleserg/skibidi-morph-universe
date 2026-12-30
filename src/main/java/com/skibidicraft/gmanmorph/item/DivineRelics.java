package com.skibidicraft.gmanmorph.item;

import com.skibidicraft.gmanmorph.entity.BaseNpcEntity;
import com.skibidicraft.gmanmorph.morph.GManAbilities;
import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket;
import com.skibidicraft.gmanmorph.network.S2CSpawnEffectPacket.EffectKind;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public final class DivineRelics {
    private DivineRelics() {}

    private static Item.Properties relic() {
        return new Item.Properties().rarity(Rarity.EPIC).fireResistant().stacksTo(1);
    }

    private static boolean enemy(Mob mob) {
        return !(mob instanceof BaseNpcEntity) && !(mob instanceof TamableAnimal pet && pet.isTame())
                && !mob.getTags().contains(GManAbilities.ALLY_TAG);
    }

    public static final class Pick extends PickaxeItem {
        public Pick() { super(Tiers.NETHERITE, 10, -1.0f, relic()); }

        @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            if (level instanceof ServerLevel sl) {
                Vec3 end = GManAbilities.raycastTarget(player, 72);
                S2CSpawnEffectPacket.sendLine(sl, EffectKind.BEAM_WHIP, player.getEyePosition(), end,
                        player.getYRot(), 1.15f, 0x79FFFF, 10);
                S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, end, 0, 5, 0xBFFFFF, 10);
                for (Mob mob : sl.getEntitiesOfClass(Mob.class, AABB.ofSize(end, 8, 8, 8), DivineRelics::enemy)) {
                    mob.hurt(sl.damageSources().indirectMagic(player, player), 72);
                    mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 3));
                }
                sl.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THUNDER, SoundSource.PLAYERS, 0.6f, 1.6f);
                player.getCooldowns().addCooldown(this, 14);
            }
            return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
        }

        @Override public void appendHoverText(ItemStack s, Level l, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.translatable("tip.gman_morph.divine_pickaxe"));
        }
    }

    public static final class Blade extends SwordItem {
        public Blade() { super(Tiers.NETHERITE, 29, -1.8f, relic()); }

        @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            if (level instanceof ServerLevel sl) {
                S2CSpawnEffectPacket.send(sl, EffectKind.SHOCKWAVE_RING, player.position(), 0, 12, 0x86FFFF, 16);
                for (Mob mob : sl.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(10), DivineRelics::enemy)) {
                    Vec3 impulse = mob.position().subtract(player.position()).normalize().scale(1.7);
                    mob.hurt(sl.damageSources().playerAttack(player), 52);
                    mob.push(impulse.x, 0.85, impulse.z);
                    mob.hurtMarked = true;
                }
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 2));
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 100, 3));
                sl.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1, 1.4f);
                player.getCooldowns().addCooldown(this, 100);
            }
            return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
        }

        @Override public void appendHoverText(ItemStack s, Level l, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.translatable("tip.gman_morph.divine_blade"));
        }
    }

    public static final class Crystal extends Item {
        public Crystal() { super(relic()); }

        @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            if (level instanceof ServerLevel sl) {
                S2CSpawnEffectPacket.send(sl, EffectKind.WARP_RING, player.position(), 0, 4, 0xC43BFF, 14);
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 400));
                Vec3 look = player.getLookAngle();
                player.setDeltaMovement(look.x * 1.35, 1.65, look.z * 1.35);
                player.hurtMarked = true;
                player.fallDistance = 0;
                sl.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, 1);
                player.getCooldowns().addCooldown(this, 40);
            }
            return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
        }

        @Override public void appendHoverText(ItemStack s, Level l, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.translatable("tip.gman_morph.void_shard"));
        }
    }
}
