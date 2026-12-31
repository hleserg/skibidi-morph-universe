package com.skibidicraft.gmanmorph.registry;

import com.skibidicraft.gmanmorph.GManMorphMod;
import com.skibidicraft.gmanmorph.entity.AstroKind;
import com.skibidicraft.gmanmorph.item.*;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, GManMorphMod.MOD_ID);

    public static final RegistryObject<Item> ROYAL_CROWN = ITEMS.register("royal_crown", RoyalCrown::new);
    public static final RegistryObject<Item> PIZZA = ITEMS.register("pizza", () -> new PalaceTreat(6, false));
    public static final RegistryObject<Item> BURGER = ITEMS.register("burger", () -> new PalaceTreat(8, false));
    public static final RegistryObject<Item> ROLLS = ITEMS.register("rolls", () -> new PalaceTreat(5, false));
    public static final RegistryObject<Item> COLA = ITEMS.register("cola", () -> new PalaceTreat(2, true));
    public static final RegistryObject<Item> LEMONADE = ITEMS.register("lemonade", () -> new PalaceTreat(2, true));
    public static final RegistryObject<Item> JUICE = ITEMS.register("juice", () -> new PalaceTreat(3, true));
    public static final RegistryObject<Item> DIVINE_PICKAXE = ITEMS.register("divine_pickaxe", DivineRelics.Pick::new);
    public static final RegistryObject<Item> DIVINE_BLADE = ITEMS.register("divine_blade", DivineRelics.Blade::new);
    public static final RegistryObject<Item> VOID_SHARD = ITEMS.register("void_shard", DivineRelics.Crystal::new);
    public static final RegistryObject<Item> GMAN_CORE = ITEMS.register("gman_core", GManCoreItem::new);
    public static final RegistryObject<Item> SKILL_SLOT_1 = ITEMS.register("skill_slot_1", () -> new SkillSlotItem(0));
    public static final RegistryObject<Item> SKILL_SLOT_2 = ITEMS.register("skill_slot_2", () -> new SkillSlotItem(1));
    public static final RegistryObject<Item> SKILL_SLOT_3 = ITEMS.register("skill_slot_3", () -> new SkillSlotItem(2));
    public static final RegistryObject<Item> SKILL_SLOT_4 = ITEMS.register("skill_slot_4", () -> new SkillSlotItem(3));

    // Legacy G-Man weapons (kept for 100% save compatibility!)
    public static final RegistryObject<Item> GMAN_LASER_CANNON = ITEMS.register("gman_laser_cannon", GManLaserCannonItem::new);
    public static final RegistryObject<Item> GMAN_ORB_LAUNCHER = ITEMS.register("gman_orb_launcher", GManOrbLauncherItem::new);
    public static final RegistryObject<Item> GMAN_SHIELD = ITEMS.register("gman_shield", GManShieldItem::new);
    public static final RegistryObject<Item> GMAN_ASTRO_GAUNTLET = ITEMS.register("gman_astro_gauntlet", GManAstroGauntletItem::new);
    public static final RegistryObject<Item> GMAN_MEGA_CORE = ITEMS.register("gman_mega_core", GManMegaCoreItem::new);
    public static final RegistryObject<Item> GMAN_SUMMONER = ITEMS.register("gman_summoner", GManSummonerItem::new);

    // v2.1: Lost City Giant Arch Portal Builder + 6 Custom Astro Spawn Eggs
    public static final RegistryObject<Item> CITY_PORTAL_BUILDER = ITEMS.register("city_portal_builder", CityPortalBuilderItem::new);

    // v3.0: Titan Battle Director & Alliance Command Terminal
    public static final RegistryObject<Item> BATTLE_DIRECTOR = ITEMS.register("battle_director", BattleDirectorItem::new);
    public static final RegistryObject<Item> COMMAND_TERMINAL_ITEM = ITEMS.register("command_terminal",
            () -> new BlockItem(ModBlocks.COMMAND_TERMINAL.get(), new Item.Properties()));
    public static final RegistryObject<Item> ALPHA_TV_SCREEN_ITEM = ITEMS.register("alpha_tv_screen",
            () -> new BlockItem(ModBlocks.ALPHA_TV_SCREEN.get(), new Item.Properties()));

    // v3.9: Fun Meme Toys (Golden Plunger + Skibidi Boombox)
    public static final RegistryObject<Item> GOLDEN_PLUNGER = ITEMS.register("golden_plunger", GoldenPlungerItem::new);
    public static final RegistryObject<Item> SKIBIDI_BOOMBOX = ITEMS.register("skibidi_boombox", SkibidiBoomboxItem::new);

    // v3.10: Soviet ICBM Launch Console & Nuclear Briefcase ("Cheget")
    public static final RegistryObject<Item> NUKE_CONSOLE_ITEM = ITEMS.register("nuke_console",
            () -> new BlockItem(ModBlocks.NUKE_CONSOLE.get(), new Item.Properties()));
    public static final RegistryObject<Item> NUKE_BRIEFCASE = ITEMS.register("nuke_briefcase", NukeBriefcaseItem::new);

    public static final RegistryObject<Item> ASTRO_BASTION_SPAWN_EGG = ITEMS.register("astro_bastion_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.ASTRO_BASTION, AstroKind.BASTION.eggPrimary, AstroKind.BASTION.eggSecondary, new Item.Properties()));
    public static final RegistryObject<Item> ASTRO_INTERCEPTOR_SPAWN_EGG = ITEMS.register("astro_interceptor_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.ASTRO_INTERCEPTOR, AstroKind.INTERCEPTOR.eggPrimary, AstroKind.INTERCEPTOR.eggSecondary, new Item.Properties()));
    public static final RegistryObject<Item> ASTRO_OBLITERATOR_SPAWN_EGG = ITEMS.register("astro_obliterator_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.ASTRO_OBLITERATOR, AstroKind.OBLITERATOR.eggPrimary, AstroKind.OBLITERATOR.eggSecondary, new Item.Properties()));
    public static final RegistryObject<Item> ASTRO_DUCHESS_SPAWN_EGG = ITEMS.register("astro_duchess_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.ASTRO_DUCHESS, AstroKind.DUCHESS.eggPrimary, AstroKind.DUCHESS.eggSecondary, new Item.Properties()));
    public static final RegistryObject<Item> ASTRO_CARRIER_SPAWN_EGG = ITEMS.register("astro_carrier_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.ASTRO_CARRIER, AstroKind.CARRIER.eggPrimary, AstroKind.CARRIER.eggSecondary, new Item.Properties()));
    public static final RegistryObject<Item> TITAN_ASTRO_DUCHESS_SPAWN_EGG = ITEMS.register("titan_astro_duchess_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.TITAN_ASTRO_DUCHESS, AstroKind.TITAN_DUCHESS.eggPrimary, AstroKind.TITAN_DUCHESS.eggSecondary, new Item.Properties()));
    public static final RegistryObject<Item> ASTRO_MOTHERSHIP_SPAWN_EGG = ITEMS.register("astro_mothership_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.ASTRO_MOTHERSHIP, AstroKind.MOTHERSHIP.eggPrimary, AstroKind.MOTHERSHIP.eggSecondary, new Item.Properties()));
    public static final RegistryObject<Item> WATCHMAN_EGG = ITEMS.register("infected_titan_tv_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.WATCHMAN, AstroKind.WATCHMAN.eggPrimary, AstroKind.WATCHMAN.eggSecondary, new Item.Properties()));
    public static final RegistryObject<Item> REAPER_EGG = ITEMS.register("canyon_reaper_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.REAPER, AstroKind.REAPER.eggPrimary, AstroKind.REAPER.eggSecondary, new Item.Properties()));
    public static final RegistryObject<Item> PRISM_EGG = ITEMS.register("void_prism_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.PRISM, AstroKind.PRISM.eggPrimary, AstroKind.PRISM.eggSecondary, new Item.Properties()));
    public static final RegistryObject<Item> WALKER_EGG = ITEMS.register("siege_walker_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.WALKER, AstroKind.WALKER.eggPrimary, AstroKind.WALKER.eggSecondary, new Item.Properties()));
    public static final RegistryObject<Item> SENTRY_EGG = ITEMS.register("sky_sentry_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.SENTRY, AstroKind.SENTRY.eggPrimary, AstroKind.SENTRY.eggSecondary, new Item.Properties()));

    private ModItems() {}

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }
}
