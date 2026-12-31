package com.skibidicraft.gmanmorph.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;

public final class RoyalCrown extends Item {
    public RoyalCrown() {
        super(new Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    }

    @Override
    public EquipmentSlot getEquipmentSlot(ItemStack stack) {
        return EquipmentSlot.HEAD;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) return InteractionResultHolder.fail(stack);
        player.setItemSlot(EquipmentSlot.HEAD, stack.split(1));
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
