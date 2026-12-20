package com.skibidicraft.gmanmorph.item;

import com.skibidicraft.gmanmorph.morph.GManAbilities;
import com.skibidicraft.gmanmorph.morph.GManSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class GManAstroGauntletItem extends Item {
    public GManAstroGauntletItem() {
        super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            com.skibidicraft.gmanmorph.morph.MorphState st = com.skibidicraft.gmanmorph.morph.MorphManager.get(sp);
            if (st.isMorphed()) {
                GManAbilities.triggerSlot(sp, 2);
            } else {
                st.dashTicks = 16;
                st.dashColor = 0xFFD93D;
                com.skibidicraft.gmanmorph.morph.MorphManager.sync(sp);
            }
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!attacker.level().isClientSide && attacker instanceof ServerPlayer sp) {
            target.hurt(sp.level().damageSources().playerAttack(sp), 22.0f);
            Vec3 push = attacker.getLookAngle().normalize().scale(2.0);
            target.push(push.x, 0.75, push.z);
            GManSounds.playEmp(sp.level(), target.getX(), target.getY(), target.getZ());
            if (sp.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.EXPLOSION, target.getX(), target.getY() + 1, target.getZ(), 2, 0.4, 0.4, 0.4, 0);
                sl.sendParticles(ParticleTypes.FLAME, target.getX(), target.getY() + 1, target.getZ(), 16, 0.6, 0.6, 0.6, 0.12);
            }
        }
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("item.gman_morph.gman_astro_gauntlet.tip").withStyle(ChatFormatting.YELLOW));
    }
}
