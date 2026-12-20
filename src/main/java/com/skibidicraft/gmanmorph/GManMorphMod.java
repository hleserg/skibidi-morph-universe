package com.skibidicraft.gmanmorph;

import com.mojang.logging.LogUtils;
import com.skibidicraft.gmanmorph.client.GManClientSetup;
import com.skibidicraft.gmanmorph.event.GManCommonEvents;
import com.skibidicraft.gmanmorph.network.GManNetwork;
import com.skibidicraft.gmanmorph.registry.ModBlocks;
import com.skibidicraft.gmanmorph.registry.ModCreativeTabs;
import com.skibidicraft.gmanmorph.registry.ModEntities;
import com.skibidicraft.gmanmorph.registry.ModItems;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(GManMorphMod.MOD_ID)
public class GManMorphMod {
    public static final String MOD_ID = "gman_morph";
    public static final Logger LOGGER = LogUtils.getLogger();

    public GManMorphMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModBlocks.register(modBus);
        ModEntities.register(modBus);
        ModItems.register(modBus);
        ModCreativeTabs.register(modBus);
        modBus.addListener(ModEntities::onAttributes);
        modBus.addListener(ModEntities::onSpawnPlacements);
        modBus.addListener(ModCreativeTabs::onBuildContents);
        GManNetwork.register();

        MinecraftForge.EVENT_BUS.register(new GManCommonEvents());
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> GManClientSetup.register(modBus));

        LOGGER.info("G-Man Morph initialized!");
    }
}
