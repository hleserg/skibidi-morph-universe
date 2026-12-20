package com.skibidicraft.gmanmorph.item;

import com.skibidicraft.gmanmorph.morph.GManAbilities;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class GManMegaCoreItem extends Item {
    public GManMegaCoreItem() {
        super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            com.skibidicraft.gmanmorph.morph.MorphState st = com.skibidicraft.gmanmorph.morph.MorphManager.get(sp);
            if (st.isMorphed()) {
                GManAbilities.triggerSlot(sp, 3);
            } else {
                st.ultBeamTicks = 60;
                st.ultBeamColor = 0xFFE94D;
                com.skibidicraft.gmanmorph.morph.MorphManager.sync(sp);
            }
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("item.gman_morph.gman_mega_core.tip").withStyle(ChatFormatting.GOLD));
    }
}
