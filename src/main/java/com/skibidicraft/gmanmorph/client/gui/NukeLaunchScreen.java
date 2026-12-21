package com.skibidicraft.gmanmorph.client.gui;

import com.skibidicraft.gmanmorph.network.C2SNukeActionPacket;
import com.skibidicraft.gmanmorph.network.C2SNukeActionPacket.Action;
import com.skibidicraft.gmanmorph.network.GManNetwork;
import com.skibidicraft.gmanmorph.nuke.NukeMissileManager.Warhead;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

public class NukeLaunchScreen extends Screen {
    private static final int PANEL_BG = 0xEE0D1114;
    private static final int CRIMSON = 0xFFD93838;
    private static final int GOLD = 0xFFF5B727;
    private static final int CRT_GREEN = 0xFF55FF88;

    private static final int[] DISTANCES = {85, 115, 155};
    private static int selectedWarhead = 1; // Default: Tsar Bomba!
    private static int selectedDistIdx = 1; // Default: 115m safe panoramic view outside scorch ring
    private static int selectedDirIdx = 0;  // Default: North (out the observation window)
    private static boolean craterMode = true;

    private final BlockPos consolePos;
    private int px, py, pw, ph;
    private Button craterBtn;

    public NukeLaunchScreen(BlockPos consolePos) {
        super(Component.translatable("gui.gman_morph.nuke_title"));
        this.consolePos = consolePos;
    }

    private void playClick(float pitch) {
        if (minecraft != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, pitch));
        }
    }

    @Override
    protected void init() {
        pw = Math.min(this.width - 12, 420);
        ph = Math.min(this.height - 8, 224);
        px = (this.width - pw) / 2;
        py = (this.height - ph) / 2;

        int lx = px + 10;
        int innerW = pw - 20;
        int gap = 4;

        // Row 1: 4 Warhead selector pills
        int r1Y = py + 50;
        int w1 = (innerW - gap * 3) / 4;
        String[] wKeys = {
                "nuke.gman_morph.warhead.tactical_short",
                "nuke.gman_morph.warhead.tsar_short",
                "nuke.gman_morph.warhead.plasma_short",
                "nuke.gman_morph.warhead.salvo_short"
        };
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            int bx = lx + i * (w1 + gap);
            int curW = (i < 3) ? w1 : (innerW - (w1 + gap) * 3);
            String pre = (selectedWarhead == i) ? "§e" : "§7";
            this.addRenderableWidget(Button.builder(
                    Component.literal(pre + Component.translatable(wKeys[i]).getString()), b -> {
                        selectedWarhead = idx;
                        playClick(1.1f);
                        this.rebuildWidgets();
                    }).bounds(bx, r1Y, curW, 20).build());
        }

        // Row 2: 3 Distance selector pills (65m / 95m / 135m)
        int r2Y = r1Y + 34;
        int w2 = (innerW - gap * 2) / 3;
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            int bx = lx + i * (w2 + gap);
            int curW = (i < 2) ? w2 : (innerW - (w2 + gap) * 2);
            String pre = (selectedDistIdx == i) ? "§a" : "§7";
            this.addRenderableWidget(Button.builder(
                    Component.literal(pre + Component.translatable("gui.gman_morph.nuke_dist_btn", DISTANCES[i]).getString()), b -> {
                        selectedDistIdx = idx;
                        playClick(1.05f);
                        this.rebuildWidgets();
                    }).bounds(bx, r2Y, curW, 18).build());
        }

        // Row 3: 4 Direction pills (North Window | East | West | Look)
        int r3Y = r2Y + 32;
        int w3 = (innerW - gap * 3) / 4;
        String[] dKeys = {
                "gui.gman_morph.nuke_dir_0",
                "gui.gman_morph.nuke_dir_1",
                "gui.gman_morph.nuke_dir_2",
                "gui.gman_morph.nuke_dir_3"
        };
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            int bx = lx + i * (w3 + gap);
            int curW = (i < 3) ? w3 : (innerW - (w3 + gap) * 3);
            String pre = (selectedDirIdx == i) ? "§b" : "§7";
            this.addRenderableWidget(Button.builder(
                    Component.literal(pre + Component.translatable(dKeys[i]).getString()), b -> {
                        selectedDirIdx = idx;
                        playClick(1.08f);
                        this.rebuildWidgets();
                    }).bounds(bx, r3Y, curW, 18).build());
        }

        // Row 4: Utility (Craters ON/OFF | Heal Craters | Reload Silo | Briefcase + Spyglass)
        int r4Y = r3Y + 24;
        int ugap = 3;
        int w4 = (innerW - ugap * 3) / 4;
        craterBtn = this.addRenderableWidget(Button.builder(Component.empty(), b -> {
            craterMode = !craterMode;
            updateCraterLabel();
            playClick(craterMode ? 1.2f : 0.85f);
        }).bounds(lx, r4Y, w4, 18).build());
        updateCraterLabel();

        this.addRenderableWidget(Button.builder(
                Component.literal("§a" + Component.translatable("gui.gman_morph.nuke_heal").getString()), b -> {
                    GManNetwork.CHANNEL.sendToServer(new C2SNukeActionPacket(
                            Action.HEAL_CRATERS, consolePos, selectedWarhead, DISTANCES[selectedDistIdx], selectedDirIdx, craterMode));
                    playClick(1.25f);
                    this.onClose();
                }).bounds(lx + w4 + ugap, r4Y, w4, 18)
                .tooltip(Tooltip.create(Component.translatable("gui.gman_morph.nuke_heal_tip"))).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("§e" + Component.translatable("gui.gman_morph.nuke_reload").getString()), b -> {
                    GManNetwork.CHANNEL.sendToServer(new C2SNukeActionPacket(
                            Action.RELOAD_SILO, consolePos, selectedWarhead, DISTANCES[selectedDistIdx], selectedDirIdx, craterMode));
                    playClick(0.95f);
                }).bounds(lx + (w4 + ugap) * 2, r4Y, w4, 18).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("§6" + Component.translatable("gui.gman_morph.nuke_kit").getString()), b -> {
                    GManNetwork.CHANNEL.sendToServer(new C2SNukeActionPacket(
                            Action.GIVE_BRIEFCASE, consolePos, selectedWarhead, DISTANCES[selectedDistIdx], selectedDirIdx, craterMode));
                    playClick(1.25f);
                }).bounds(lx + (w4 + ugap) * 3, r4Y, innerW - (w4 + ugap) * 3, 18).build());

        // Row 5: Big Hero Crimson LAUNCH button + Close button
        int r5Y = py + ph - 30;
        int closeW = 86;
        int launchW = innerW - closeW - 6;
        this.addRenderableWidget(Button.builder(
                Component.literal("§c§l" + Component.translatable("gui.gman_morph.nuke_launch_btn").getString()), b -> {
                    GManNetwork.CHANNEL.sendToServer(new C2SNukeActionPacket(
                            Action.LAUNCH, consolePos, selectedWarhead, DISTANCES[selectedDistIdx], selectedDirIdx, craterMode));
                    playClick(0.75f);
                    this.onClose();
                }).bounds(lx, r5Y, launchW, 22).build());

        this.addRenderableWidget(Button.builder(
                Component.translatable("gui.gman_morph.nuke_close"), b -> this.onClose())
                .bounds(lx + launchW + 6, r5Y, closeW, 22).build());
    }

    private void updateCraterLabel() {
        if (craterBtn != null) {
            craterBtn.setMessage(Component.translatable(
                    craterMode ? "gui.gman_morph.nuke_crater_on" : "gui.gman_morph.nuke_crater_off"));
        }
    }

    @Override
    public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(gg);
        gg.fill(px, py, px + pw, py + ph, PANEL_BG);
        gg.renderOutline(px, py, pw, ph, CRIMSON);
        gg.fill(px + 2, py + 2, px + pw - 2, py + 4, CRIMSON);

        gg.drawCenteredString(this.font, this.title, px + pw / 2, py + 8, 0xFFFFD966);

        // Retro CRT status readout bar
        int lx = px + 10;
        int innerW = pw - 20;
        gg.fill(lx, py + 20, lx + innerW, py + 35, 0xFF06160D);
        gg.renderOutline(lx, py + 20, innerW, 15, 0xFF286E42);
        Warhead w = Warhead.byIndex(selectedWarhead);
        String dirShort = Component.translatable("gui.gman_morph.nuke_dir_" + selectedDirIdx).getString();
        String crt = Component.translatable("gui.gman_morph.nuke_status",
                Component.translatable(w.langKey).getString(),
                DISTANCES[selectedDistIdx],
                dirShort).getString();
        if (this.font.width(crt) > innerW - 10) {
            crt = this.font.plainSubstrByWidth(crt, innerW - 14) + "..";
        }
        gg.drawCenteredString(this.font, crt, px + pw / 2, py + 24, CRT_GREEN);

        // Crisp section captions
        gg.drawString(this.font, Component.translatable("gui.gman_morph.nuke_hdr_warhead"), lx, py + 39, 0xFFFFB84D, false);
        gg.drawString(this.font, Component.translatable("gui.gman_morph.nuke_hdr_dist"), lx, py + 73, 0xFF88EEAA, false);
        gg.drawString(this.font, Component.translatable("gui.gman_morph.nuke_hdr_dir"), lx, py + 105, 0xFF77CCFF, false);

        super.render(gg, mouseX, mouseY, partialTick);

        // Gold/Crimson highlight outlines on currently selected options & hero launch button
        int gap = 4;
        int r1Y = py + 50;
        int w1 = (innerW - gap * 3) / 4;
        int sel1X = lx + selectedWarhead * (w1 + gap);
        int sel1W = (selectedWarhead < 3) ? w1 : (innerW - (w1 + gap) * 3);
        gg.renderOutline(sel1X, r1Y, sel1W, 20, GOLD);

        int r2Y = r1Y + 34;
        int w2 = (innerW - gap * 2) / 3;
        int sel2X = lx + selectedDistIdx * (w2 + gap);
        int sel2W = (selectedDistIdx < 2) ? w2 : (innerW - (w2 + gap) * 2);
        gg.renderOutline(sel2X, r2Y, sel2W, 18, CRT_GREEN);

        int r3Y = r2Y + 32;
        int w3 = (innerW - gap * 3) / 4;
        int sel3X = lx + selectedDirIdx * (w3 + gap);
        int sel3W = (selectedDirIdx < 3) ? w3 : (innerW - (w3 + gap) * 3);
        gg.renderOutline(sel3X, r3Y, sel3W, 18, 0xFF33CCFF);

        int r5Y = py + ph - 30;
        int closeW = 86;
        int launchW = innerW - closeW - 6;
        gg.renderOutline(lx, r5Y, launchW, 22, CRIMSON);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
