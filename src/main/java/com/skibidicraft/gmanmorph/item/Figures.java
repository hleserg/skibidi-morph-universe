package com.skibidicraft.gmanmorph.item;

import com.skibidicraft.gmanmorph.GManMorphMod;
import com.skibidicraft.gmanmorph.portal.CityPortalManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Comparator;

/** The stack stays an ordinary spawn egg, including its type, custom data and inventory slot. */
public final class Figures {
    private Figures() {}

    public static boolean isFigure(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof SpawnEggItem;
    }

    public static EntityType<?> typeOf(ItemStack stack) {
        if (!(stack.getItem() instanceof SpawnEggItem egg)) return null;
        try {
            return egg.getType(stack.getTag());
        } catch (RuntimeException invalidEgg) {
            // Some modded eggs need additional NBT before they can identify a mob.
            return null;
        }
    }

    private static int group(ResourceLocation id) {
        if (id.getNamespace().equals(GManMorphMod.MOD_ID)) return 0;
        if (CityPortalManager.SKIBIDI_NAMESPACES.contains(id.getNamespace())) return 1;
        return id.getNamespace().equals("minecraft") ? 2 : 3;
    }

    public static void fill(CreativeModeTab.ItemDisplayParameters params, CreativeModeTab.Output output) {
        // Stable ordering across languages. Keep the mod's own figures at the front.
        ForgeRegistries.ITEMS.getKeys().stream()
                .filter(id -> ForgeRegistries.ITEMS.getValue(id) instanceof SpawnEggItem)
                .sorted(Comparator.comparingInt(Figures::group).thenComparing(ResourceLocation::toString))
                .map(ForgeRegistries.ITEMS::getValue)
                .filter(item -> params.hasPermissions() || (item != Items.ENDER_DRAGON_SPAWN_EGG
                        && item != Items.WITHER_SPAWN_EGG))
                .filter(item -> item.isEnabled(params.enabledFeatures()))
                .forEach(item -> output.accept(item, CreativeModeTab.TabVisibility.PARENT_TAB_ONLY));
    }
}
