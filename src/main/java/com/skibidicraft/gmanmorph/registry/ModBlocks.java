package com.skibidicraft.gmanmorph.registry;

import com.skibidicraft.gmanmorph.GManMorphMod;
import com.skibidicraft.gmanmorph.block.AlphaTvBlock;
import com.skibidicraft.gmanmorph.block.BanquetBlock;
import com.skibidicraft.gmanmorph.block.CityPortalBlock;
import com.skibidicraft.gmanmorph.block.CommandTerminalBlock;
import com.skibidicraft.gmanmorph.block.NukeConsoleBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, GManMorphMod.MOD_ID);

    public static final RegistryObject<Block> CITY_PORTAL = BLOCKS.register("city_portal", CityPortalBlock::new);
    public static final RegistryObject<Block> COMMAND_TERMINAL = BLOCKS.register("command_terminal", CommandTerminalBlock::new);
    public static final RegistryObject<Block> ALPHA_TV_SCREEN = BLOCKS.register("alpha_tv_screen", AlphaTvBlock::new);
    public static final RegistryObject<Block> NUKE_CONSOLE = BLOCKS.register("nuke_console", NukeConsoleBlock::new);
    public static final RegistryObject<Block> BANQUET = BLOCKS.register("banquet", BanquetBlock::new);
    public static final RegistryObject<Block> PALACE_TABLE = BLOCKS.register("palace_table",
            () -> new Block(Block.Properties.copy(Blocks.DARK_OAK_PLANKS).noOcclusion().lightLevel(s -> 14).noLootTable()));

    private ModBlocks() {}

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
    }
}
