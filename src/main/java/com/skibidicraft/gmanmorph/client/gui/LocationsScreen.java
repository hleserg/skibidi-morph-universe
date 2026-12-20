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
    private static final int CARD_H = 28;
    private static final int CARD_GAP = 4;
    private static final int CARDS_TOP = 20;
    private static final int RESET_W = 72;
    private static final int RESET_GAP = 4;

    private int px, py, pw, ph;
    private Button navBtn;

    public LocationsScreen() {
        super(Component.translatable("gui.gman_morph.locations_title"));
    }

    @Override
    protected void init() {
        pw = Math.min(this.width - 12, 420);
        ph = Math.min(this.height - 8, 232);
        px = (this.width - pw) / 2;
        py = (this.height - ph) / 2;

        int innerW = pw - 20;
        int tpW = innerW - RESET_W - RESET_GAP;
        int lx = px + 10;
        int rx = lx + tpW + RESET_GAP;
        int y = py + CARDS_TOP;

        String resetText = Component.translatable("gui.gman_morph.loc_reset").getString();
        boolean hasCity = GManClientState.hasLostCityDim();

        // 4 split location rows: left Teleport card + right 1-click Reset/Repair button
        Action[] tpActions = {Action.TELEPORT_ALPHA, Action.TELEPORT_HQ, Action.TELEPORT_PORTAL, Action.TELEPORT_CITY};
        Action[] resetActions = {Action.RESET_ALPHA, Action.RESET_HQ, Action.RESET_PORTAL, Action.RESET_CITY};
        String[] resetColors = {"§a", "§e", "§b", hasCity ? "§2" : "§7"};

        for (int i = 0; i < 4; i++) {
            final Action tpAct = tpActions[i];
            final Action rsAct = resetActions[i];
            Button tpBtn = this.addRenderableWidget(Button.builder(Component.empty(), b -> {
                GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(tpAct));
                this.onClose();
            }).bounds(lx, y, tpW, CARD_H).build());
            Button rsBtn = this.addRenderableWidget(Button.builder(
                    Component.literal(resetColors[i] + resetText), b -> {
                        GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(rsAct));
                        this.onClose();
                    }).bounds(rx, y, RESET_W, CARD_H).build());
            if (i == 3) {
                tpBtn.active = hasCity;
                rsBtn.active = hasCity;
            }
            y += CARD_H + CARD_GAP;
        }
        y += 2;

        // Build Here buttons (3 equal columns)
        int bgap = 5;
        int bw = (innerW - bgap * 2) / 3;
        this.addRenderableWidget(Button.builder(
                Component.literal("§a" + Component.translatable("gui.gman_morph.loc_build_alpha").getString()), b -> {
                    GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(Action.BUILD_ALPHA));
                    this.onClose();
                }).bounds(lx, y, bw, 19).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("§6" + Component.translatable("gui.gman_morph.loc_build_hq").getString()), b -> {
                    GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(Action.BUILD_HQ));
                    this.onClose();
                }).bounds(lx + bw + bgap, y, bw, 19).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("§b" + Component.translatable("gui.gman_morph.loc_build_portal").getString()), b -> {
                    GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(Action.BUILD_PORTAL));
                    this.onClose();
                }).bounds(lx + (bw + bgap) * 2, y, innerW - (bw + bgap) * 2, 19).build());
        y += 24;

        // HUD Compass Arrow Toggle
        navBtn = this.addRenderableWidget(Button.builder(Component.empty(), b -> {
            boolean on = GManClientState.toggleNavigator();
            updateNavLabel();
            if (minecraft != null) {
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, on ? 1.25f : 0.9f));
            }
        }).bounds(lx, y, innerW, 19).build());
        updateNavLabel();

        // Bottom Back button
        this.addRenderableWidget(Button.builder(
                Component.translatable("gui.gman_morph.back_menu"), b -> {
                    if (minecraft != null) minecraft.setScreen(new GManMorphScreen());
                }).bounds(px + pw / 2 - 58, py + ph - 24, 116, 18).build());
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

        gg.drawCenteredString(this.font, this.title, px + pw / 2, py + 7, 0xFFFFE57F);

        super.render(gg, mouseX, mouseY, partialTick);

        // Colored accent stripes + crisp two-line title & live coords/distance centered inside each left Teleport card
        int innerW = pw - 20;
        int tpW = innerW - RESET_W - RESET_GAP;
        int lx = px + 10;
        int cardCenterX = lx + tpW / 2;
        int maxW = tpW - 14;
        int y = py + CARDS_TOP;
        boolean inCity = minecraft != null && minecraft.player != null
                && minecraft.player.level().dimension().equals(CityPortalManager.LOST_CITY_DIM);
        boolean inOw = minecraft != null && minecraft.player != null
                && minecraft.player.level().dimension().equals(Level.OVERWORLD);

        BlockPos alphaTarget = GManClientState.getAlphaBase();
        boolean alphaSameDim = GManClientState.isAlphaInCity() ? inCity : inOw;
        BlockPos hqTarget = GManClientState.hasLostCityDim() ? GManClientState.getCityHq() : GManClientState.getOverworldHq();
        boolean hqSameDim = GManClientState.hasLostCityDim() ? inCity : inOw;

        String[] titles = {
                "§a✦ " + Component.translatable("gui.gman_morph.loc_tp_alpha").getString(),
                "§e✦ " + Component.translatable("gui.gman_morph.loc_tp_hq").getString(),
                "§b✦ " + Component.translatable("gui.gman_morph.loc_tp_portal").getString(),
                (GManClientState.hasLostCityDim() ? "§2✦ " : "§7✦ ") + Component.translatable("gui.gman_morph.loc_tp_city").getString()
        };
        String[] subs = {
                coordHint(alphaTarget, alphaSameDim, "gui.gman_morph.loc_sub_alpha"),
                coordHint(hqTarget, hqSameDim, "gui.gman_morph.loc_sub_hq"),
                coordHint(GManClientState.getOverworldPortal(), inOw, "gui.gman_morph.loc_sub_portal"),
                coordHint(GManClientState.getCityPortal(), inCity, "gui.gman_morph.loc_sub_city")
        };
        int[] cols = {0xFF55FF66, 0xFFFFD93D, 0xFF22DDFF, 0xFF44FF88};
        for (int i = 0; i < 4; i++) {
            int cy = y + i * (CARD_H + CARD_GAP);
            gg.fill(lx + 1, cy + 1, lx + 4, cy + CARD_H - 1, cols[i]);
            String ttl = titles[i];
            if (this.font.width(ttl) > maxW) ttl = this.font.plainSubstrByWidth(ttl, maxW - 4) + "..";
            gg.drawCenteredString(this.font, ttl, cardCenterX, cy + 4, 0xFFFFFFFF);
            String sub = subs[i];
            if (this.font.width(sub) > maxW) sub = this.font.plainSubstrByWidth(sub, maxW - 4) + "..";
            gg.drawCenteredString(this.font, sub, cardCenterX, cy + 16, 0xFFB0C4DE);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
