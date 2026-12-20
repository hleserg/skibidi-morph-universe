package com.skibidicraft.gmanmorph.client.gui;

import com.skibidicraft.gmanmorph.client.GManClientState;
import com.skibidicraft.gmanmorph.network.C2SMorphActionPacket;
import com.skibidicraft.gmanmorph.network.C2SMorphActionPacket.Action;
import com.skibidicraft.gmanmorph.network.GManNetwork;
import com.skibidicraft.gmanmorph.portal.CityPortalManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.Level;

public class LocationsScreen extends Screen {
    private static final int PANEL_BG = 0xEC0D1017;
    private static final int GOLD = 0xFFF5B727;

    private int px, py, pw, ph;
    private Button navBtn;

    public LocationsScreen() {
        super(Component.translatable("gui.gman_morph.locations_title"));
    }

    @Override
    protected void init() {
        pw = Math.min(this.width - 12, 420);
        ph = Math.min(this.height - 12, 230);
        px = (this.width - pw) / 2;
        py = (this.height - ph) / 2;

        int innerW = pw - 20;
        int lx = px + 10;
        int cardH = 32;
        int gap = 5;
        int y = py + 26;

        // 1-Click Teleport cards (labels + live coords/distance drawn cleanly in render())
        this.addRenderableWidget(Button.builder(Component.empty(), b -> {
            GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(Action.TELEPORT_HQ));
            this.onClose();
        }).bounds(lx, y, innerW, cardH).build());
        y += cardH + gap;

        this.addRenderableWidget(Button.builder(Component.empty(), b -> {
            GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(Action.TELEPORT_PORTAL));
            this.onClose();
        }).bounds(lx, y, innerW, cardH).build());
        y += cardH + gap;

        Button cityBtn = this.addRenderableWidget(Button.builder(Component.empty(), b -> {
            GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(Action.TELEPORT_CITY));
            this.onClose();
        }).bounds(lx, y, innerW, cardH).build());
        cityBtn.active = GManClientState.hasLostCityDim();
        y += cardH + 8;

        // Build Here buttons (2 columns)
        int bw = (innerW - 6) / 2;
        this.addRenderableWidget(Button.builder(
                Component.literal("§6" + Component.translatable("gui.gman_morph.loc_build_hq").getString()), b -> {
                    GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(Action.BUILD_HQ));
                    this.onClose();
                }).bounds(lx, y, bw, 20).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("§b" + Component.translatable("gui.gman_morph.loc_build_portal").getString()), b -> {
                    GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(Action.BUILD_PORTAL));
                    this.onClose();
                }).bounds(lx + bw + 6, y, innerW - bw - 6, 20).build());
        y += 26;

        // HUD Compass Arrow Toggle
        navBtn = this.addRenderableWidget(Button.builder(Component.empty(), b -> {
            boolean on = GManClientState.toggleNavigator();
            updateNavLabel();
            if (minecraft != null) {
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, on ? 1.25f : 0.9f));
            }
        }).bounds(lx, y, innerW, 20).build());
        updateNavLabel();

        // Bottom Back button
        this.addRenderableWidget(Button.builder(
                Component.translatable("gui.gman_morph.back_menu"), b -> {
                    if (minecraft != null) minecraft.setScreen(new GManMorphScreen());
                }).bounds(px + pw / 2 - 58, py + ph - 25, 116, 18).build());
    }

    private void updateNavLabel() {
        if (navBtn != null) {
            boolean on = GManClientState.isNavigatorEnabled();
            navBtn.setMessage(Component.translatable(on ? "gui.gman_morph.nav_on" : "gui.gman_morph.nav_off"));
        }
    }

    private String coordHint(BlockPos pos, boolean inSameDim, String fallbackKey) {
        if (pos == null) return Component.translatable(fallbackKey).getString();
        String base = "X=" + pos.getX() + " Y=" + pos.getY() + " Z=" + pos.getZ();
        if (inSameDim && minecraft != null && minecraft.player != null) {
            long d = Math.round(Math.hypot(pos.getX() + 0.5 - minecraft.player.getX(),
                    pos.getZ() + 0.5 - minecraft.player.getZ()));
            return base + " (" + Component.translatable("nav.gman_morph.dist", d).getString() + ")";
        }
        return base;
    }

    @Override
    public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(gg);
        gg.fill(px, py, px + pw, py + ph, PANEL_BG);
        gg.renderOutline(px, py, pw, ph, GOLD);

        gg.drawCenteredString(this.font, this.title, px + pw / 2, py + 9, 0xFFFFE57F);

        super.render(gg, mouseX, mouseY, partialTick);

        // Colored accent stripes + crisp two-line title & live coords/distance inside each card
        int lx = px + 10;
        int cardH = 32;
        int gap = 5;
        int y = py + 26;
        boolean inCity = minecraft != null && minecraft.player != null
                && minecraft.player.level().dimension().equals(CityPortalManager.LOST_CITY_DIM);
        boolean inOw = minecraft != null && minecraft.player != null
                && minecraft.player.level().dimension().equals(Level.OVERWORLD);

        BlockPos hqTarget = GManClientState.hasLostCityDim() ? GManClientState.getCityHq() : GManClientState.getOverworldHq();
        boolean hqSameDim = GManClientState.hasLostCityDim() ? inCity : inOw;
        String[] titles = new String[]{
                "§e✦ " + Component.translatable("gui.gman_morph.loc_tp_hq").getString(),
                "§b✦ " + Component.translatable("gui.gman_morph.loc_tp_portal").getString(),
                (GManClientState.hasLostCityDim() ? "§a✦ " : "§7✦ ") + Component.translatable("gui.gman_morph.loc_tp_city").getString()
        };
        String[] subs = new String[]{
                coordHint(hqTarget, hqSameDim, "gui.gman_morph.loc_sub_hq"),
                coordHint(GManClientState.getOverworldPortal(), inOw, "gui.gman_morph.loc_sub_portal"),
                coordHint(GManClientState.getCityPortal(), inCity, "gui.gman_morph.loc_sub_city")
        };
        int[] cols = new int[]{0xFFFFD93D, 0xFF22DDFF, 0xFF44FF88};
        for (int i = 0; i < 3; i++) {
            int cy = y + i * (cardH + gap);
            gg.fill(lx + 1, cy + 1, lx + 4, cy + cardH - 1, cols[i]);
            gg.drawCenteredString(this.font, titles[i], px + pw / 2, cy + 6, 0xFFFFFFFF);
            String sub = subs[i];
            int maxW = pw - 36;
            if (this.font.width(sub) > maxW) sub = this.font.plainSubstrByWidth(sub, maxW - 4) + "..";
            gg.drawCenteredString(this.font, sub, px + pw / 2, cy + 19, 0xFFB0C4DE);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
