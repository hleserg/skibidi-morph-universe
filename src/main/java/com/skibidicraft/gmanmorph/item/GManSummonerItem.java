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
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class GManSummonerItem extends Item {
    public GManSummonerItem() {
        super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.RARE));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            if (!sp.getCooldowns().isOnCooldown(this)) {
                Vec3 target = GManAbilities.raycastTarget(sp, 20.0);
                com.skibidicraft.gmanmorph.morph.CharacterDef def = com.skibidicraft.gmanmorph.morph.MorphManager.get(sp).def();
                GManAbilities.summonSquad(sp, target, 4, def.allianceSide, def.accentColor);
                sp.getCooldowns().addCooldown(this, 60);
            }
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("item.gman_morph.gman_summoner.tip").withStyle(ChatFormatting.YELLOW));
    }
}
