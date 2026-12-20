package com.skibidicraft.gmanmorph.item;

import com.skibidicraft.gmanmorph.client.GManClientState;
import com.skibidicraft.gmanmorph.morph.*;
import com.skibidicraft.gmanmorph.network.GManNetwork;
import com.skibidicraft.gmanmorph.network.S2COpenMenuPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class SkillSlotItem extends Item {
    private final int slotIndex;

    public SkillSlotItem(int slotIndex) {
        super(new Properties().stacksTo(1).fireResistant().rarity(slotIndex == 3 ? Rarity.EPIC : Rarity.RARE));
        this.slotIndex = slotIndex;
    }

    public int getSlotIndex() {
        return slotIndex;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return slotIndex == 3;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public Component getName(ItemStack stack) {
        Component dyn = DistExecutor.unsafeCallWhenOn(Dist.CLIENT, () -> () -> GManClientState.getDynamicSkillName(slotIndex));
        return dyn != null ? dyn : super.getName(stack);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        MorphState state = MorphManager.get(player);
        CharacterDef def = state.def();
        if (!def.isMorphed()) {
            if (!level.isClientSide && player instanceof ServerPlayer sp) {
                GManNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new S2COpenMenuPacket());
            }
            return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
        }
        SkillSpec sk = def.skill(slotIndex);
        if (sk == null) return InteractionResultHolder.pass(player.getItemInHand(hand));

        if (slotIndex == 1 && player.isShiftKeyDown() && def.hasModeSwitch()) {
            if (!level.isClientSide && player instanceof ServerPlayer sp) {
                MorphManager.cycleMode(sp);
            }
            return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
        }

        if (sk.hold) {
            player.startUsingItem(hand);
            if (!level.isClientSide && player instanceof ServerPlayer sp) {
                GManAbilities.setHoldSlot(sp, slotIndex, true, true);
            }
            return InteractionResultHolder.consume(player.getItemInHand(hand));
        } else {
            if (!level.isClientSide && player instanceof ServerPlayer sp) {
                GManAbilities.triggerSlot(sp, slotIndex);
            }
            return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (!level.isClientSide && entity instanceof ServerPlayer sp) {
            GManAbilities.setHoldSlot(sp, slotIndex, false, true);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("item.gman_morph.skill_slot.tip").withStyle(ChatFormatting.GOLD));
        if (slotIndex == 1) {
            tip.add(Component.translatable("item.gman_morph.skill_slot.tip_mode").withStyle(ChatFormatting.AQUA));
        }
    }
}
