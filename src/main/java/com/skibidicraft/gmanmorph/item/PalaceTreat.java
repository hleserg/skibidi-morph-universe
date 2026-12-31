package com.skibidicraft.gmanmorph.item;

import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;

/** Let the host try every dish, even at full hunger. Vanilla handles food, sounds and stack use. */
public final class PalaceTreat extends Item {
    private final boolean drink;

    public PalaceTreat(int hunger, boolean drink) {
        super(new Properties().stacksTo(16).food(new FoodProperties.Builder()
                .nutrition(hunger).saturationMod(drink ? .2f : .65f).alwaysEat().build()));
        this.drink = drink;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return drink ? UseAnim.DRINK : UseAnim.EAT;
    }
}
