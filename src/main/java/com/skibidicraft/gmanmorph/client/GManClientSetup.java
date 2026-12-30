package com.skibidicraft.gmanmorph.client;

import com.skibidicraft.gmanmorph.GManMorphMod;
import com.skibidicraft.gmanmorph.client.gui.GManHudOverlay;
import com.skibidicraft.gmanmorph.client.render.AstroEntityRenderer;
import com.skibidicraft.gmanmorph.client.render.BaseNpcRenderer;
import com.skibidicraft.gmanmorph.client.render.GManEnergyOrbRenderer;
import com.skibidicraft.gmanmorph.client.render.FigureRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import com.skibidicraft.gmanmorph.entity.AstroKind;
import com.skibidicraft.gmanmorph.morph.CharacterDef;
import com.skibidicraft.gmanmorph.morph.CharacterRegistry;
import com.skibidicraft.gmanmorph.registry.ModEntities;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;

public final class GManClientSetup {
    private GManClientSetup() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(GManKeybinds::register);
        modBus.addListener(GManClientSetup::onRegisterRenderers);
        modBus.addListener(GManClientSetup::onRegisterOverlays);
        modBus.addListener(GManClientSetup::onRegisterReloadListeners);

        MinecraftForge.EVENT_BUS.register(new GManClientEvents());
    }

    private static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.ENERGY_ORB.get(), GManEnergyOrbRenderer::new);
        event.registerEntityRenderer(ModEntities.THROWN_FIGURE.get(), ctx -> new ThrownItemRenderer<>(ctx, 1.4f, true));
        event.registerEntityRenderer(ModEntities.ASTRO_BASTION.get(), ctx -> new AstroEntityRenderer(ctx, AstroKind.BASTION));
        event.registerEntityRenderer(ModEntities.ASTRO_INTERCEPTOR.get(), ctx -> new AstroEntityRenderer(ctx, AstroKind.INTERCEPTOR));
        event.registerEntityRenderer(ModEntities.ASTRO_OBLITERATOR.get(), ctx -> new AstroEntityRenderer(ctx, AstroKind.OBLITERATOR));
        event.registerEntityRenderer(ModEntities.ASTRO_DUCHESS.get(), ctx -> new AstroEntityRenderer(ctx, AstroKind.DUCHESS));
        event.registerEntityRenderer(ModEntities.ASTRO_CARRIER.get(), ctx -> new AstroEntityRenderer(ctx, AstroKind.CARRIER));
        event.registerEntityRenderer(ModEntities.TITAN_ASTRO_DUCHESS.get(), ctx -> new AstroEntityRenderer(ctx, AstroKind.TITAN_DUCHESS));
        event.registerEntityRenderer(ModEntities.ASTRO_MOTHERSHIP.get(), ctx -> new AstroEntityRenderer(ctx, AstroKind.MOTHERSHIP));
        event.registerEntityRenderer(ModEntities.WATCHMAN.get(), ctx -> new AstroEntityRenderer(ctx, AstroKind.WATCHMAN));
        event.registerEntityRenderer(ModEntities.REAPER.get(), ctx -> new AstroEntityRenderer(ctx, AstroKind.REAPER));
        event.registerEntityRenderer(ModEntities.PRISM.get(), ctx -> new AstroEntityRenderer(ctx, AstroKind.PRISM));
        event.registerEntityRenderer(ModEntities.WALKER.get(), ctx -> new AstroEntityRenderer(ctx, AstroKind.WALKER));
        event.registerEntityRenderer(ModEntities.SENTRY.get(), ctx -> new AstroEntityRenderer(ctx, AstroKind.SENTRY));
        event.registerEntityRenderer(ModEntities.BASE_NPC.get(), BaseNpcRenderer::new);
    }

    private static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("gman_hud", GManHudOverlay.HUD);
    }

    private static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) GManClientSetup::selfCheckResources);
    }

    private static void selfCheckResources(ResourceManager rm) {
        FigureRenderer.clear();
        int total = 0;
        int valid = 0;
        for (CharacterDef d : CharacterRegistry.all()) {
            if (!d.isMorphed()) continue;
            total++;
            if (!d.isAvailable()) continue;
            boolean ok = true;
            ok &= checkRes(rm, d.id, "geo", d.geo);
            ok &= checkRes(rm, d.id, "texture", d.texture);
            ok &= checkRes(rm, d.id, "animation", d.animation);
            if (d.glowTexture != null) {
                ok &= checkRes(rm, d.id, "glowTexture", d.glowTexture);
            }
            if (ok) valid++;
        }
        GManMorphMod.LOGGER.info("SkibidiMorph resource self-check: {}/{} characters valid", valid, total);
    }

    private static boolean checkRes(ResourceManager rm, String formId, String kind, ResourceLocation rl) {
        if (rl == null || rm.getResource(rl).isEmpty()) {
            GManMorphMod.LOGGER.warn("SkibidiMorph MISSING {} for {}: {}", kind, formId, rl);
            return false;
        }
        return true;
    }
}
