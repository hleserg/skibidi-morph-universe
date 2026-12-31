package com.skibidicraft.gmanmorph.registry;

import com.skibidicraft.gmanmorph.GManMorphMod;
import com.skibidicraft.gmanmorph.item.Figures;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, GManMorphMod.MOD_ID);

    public static final RegistryObject<CreativeModeTab> FIGURES_TAB = TABS.register("figures",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("creativetab.gman_morph.figures"))
                    .icon(() -> new ItemStack(ModItems.WATCHMAN_EGG.get()))
                    .withTabsAfter(CreativeModeTabs.BUILDING_BLOCKS)
                    .displayItems(Figures::fill)
                    .build());

    public static final RegistryObject<CreativeModeTab> GMAN_TAB = TABS.register("gman_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("creativetab.gman_morph.gman_tab"))
                    .icon(() -> new ItemStack(ModItems.GMAN_CORE.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.GMAN_CORE.get());
                        output.accept(ModItems.DIVINE_PICKAXE.get());
                        output.accept(ModItems.DIVINE_BLADE.get());
                        output.accept(ModItems.VOID_SHARD.get());
                        output.accept(ModItems.PIZZA.get());
                        output.accept(ModItems.BURGER.get());
                        output.accept(ModItems.ROLLS.get());
                        output.accept(ModItems.COLA.get());
                        output.accept(ModItems.LEMONADE.get());
                        output.accept(ModItems.JUICE.get());
                        output.accept(ModItems.BATTLE_DIRECTOR.get());
                        output.accept(ModItems.CITY_PORTAL_BUILDER.get());
                        output.accept(ModItems.COMMAND_TERMINAL_ITEM.get());
                        output.accept(ModItems.ALPHA_TV_SCREEN_ITEM.get());
                        output.accept(ModItems.GOLDEN_PLUNGER.get());
                        output.accept(ModItems.SKIBIDI_BOOMBOX.get());
                        output.accept(ModItems.NUKE_CONSOLE_ITEM.get());
                        output.accept(ModItems.NUKE_BRIEFCASE.get());
                        output.accept(ModItems.SKILL_SLOT_1.get());
                        output.accept(ModItems.SKILL_SLOT_2.get());
                        output.accept(ModItems.SKILL_SLOT_3.get());
                        output.accept(ModItems.SKILL_SLOT_4.get());
                        output.accept(ModItems.ASTRO_BASTION_SPAWN_EGG.get());
                        output.accept(ModItems.ASTRO_INTERCEPTOR_SPAWN_EGG.get());
                        output.accept(ModItems.ASTRO_OBLITERATOR_SPAWN_EGG.get());
                        output.accept(ModItems.ASTRO_DUCHESS_SPAWN_EGG.get());
                        output.accept(ModItems.ASTRO_CARRIER_SPAWN_EGG.get());
                        output.accept(ModItems.TITAN_ASTRO_DUCHESS_SPAWN_EGG.get());
                        output.accept(ModItems.ASTRO_MOTHERSHIP_SPAWN_EGG.get());
                        output.accept(ModItems.WATCHMAN_EGG.get());
                        output.accept(ModItems.REAPER_EGG.get());
                        output.accept(ModItems.PRISM_EGG.get());
                        output.accept(ModItems.WALKER_EGG.get());
                        output.accept(ModItems.SENTRY_EGG.get());
                        output.accept(ModItems.GMAN_LASER_CANNON.get());
                        output.accept(ModItems.GMAN_ORB_LAUNCHER.get());
                        output.accept(ModItems.GMAN_SHIELD.get());
                        output.accept(ModItems.GMAN_ASTRO_GAUNTLET.get());
                        output.accept(ModItems.GMAN_MEGA_CORE.get());
                        output.accept(ModItems.GMAN_SUMMONER.get());
                    })
                    .build());

    public static void onBuildContents(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(ModItems.ASTRO_BASTION_SPAWN_EGG);
            event.accept(ModItems.ASTRO_INTERCEPTOR_SPAWN_EGG);
            event.accept(ModItems.ASTRO_OBLITERATOR_SPAWN_EGG);
            event.accept(ModItems.ASTRO_DUCHESS_SPAWN_EGG);
            event.accept(ModItems.ASTRO_CARRIER_SPAWN_EGG);
            event.accept(ModItems.TITAN_ASTRO_DUCHESS_SPAWN_EGG);
            event.accept(ModItems.ASTRO_MOTHERSHIP_SPAWN_EGG);
            event.accept(ModItems.WATCHMAN_EGG);
            event.accept(ModItems.REAPER_EGG);
            event.accept(ModItems.PRISM_EGG);
            event.accept(ModItems.WALKER_EGG);
            event.accept(ModItems.SENTRY_EGG);
        }
    }

    private ModCreativeTabs() {}

    public static void register(IEventBus bus) {
        TABS.register(bus);
    }
}
