package com.skibidicraft.gmanmorph.item;

import com.skibidicraft.gmanmorph.morph.GManAbilities;
import com.skibidicraft.gmanmorph.morph.MorphManager;
import com.skibidicraft.gmanmorph.morph.MorphState;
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

public class GManOrbLauncherItem extends Item {
    public GManOrbLauncherItem() {
        super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.RARE));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            MorphState state = MorphManager.get(sp);
            if (sp.isShiftKeyDown()) {
                MorphManager.cycleMode(sp);
            } else if (state.isMorphed()) {
                GManAbilities.triggerSlot(sp, 1);
            } else {
                GManAbilities.spawnOrb(sp, state.activeOrbType(), 1.2f, 0f);
            }
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("item.gman_morph.gman_orb_launcher.tip").withStyle(ChatFormatting.LIGHT_PURPLE));
    }
}
