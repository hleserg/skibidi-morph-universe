package com.skibidicraft.gmanmorph.client.gui;

import com.skibidicraft.gmanmorph.battle.TitanBattleManager;
import com.skibidicraft.gmanmorph.network.C2SDirectorActionPacket;
import com.skibidicraft.gmanmorph.network.C2SDirectorActionPacket.Action;
import com.skibidicraft.gmanmorph.network.GManNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class BattleDirectorScreen extends Screen {
    private static final int PANEL_BG = 0xEC0D1017;
    private static final int GOLD = 0xFFF5B727;

    private int px, py, pw, ph;

    public BattleDirectorScreen() {
        super(Component.translatable("gui.gman_morph.director_title"));
    }

    @Override
    protected void init() {
        pw = Math.min(this.width - 12, 460);
        ph = Math.min(this.height - 12, 232);
        px = (this.width - pw) / 2;
        py = (this.height - ph) / 2;

        // Top section: 5-Wave Astro Invasion
        int invY = py + 36;
        int gap = 4;
        int innerW = pw - 20;
        int ibW = (innerW - gap * 3) / 4;
        int ix = px + 10;

        this.addRenderableWidget(Button.builder(
                Component.literal("§b" + Component.translatable("gui.gman_morph.inv_alliance").getString()), b -> {
                    GManNetwork.CHANNEL.sendToServer(new C2SDirectorActionPacket(Action.START_INVASION, "alliance"));
                    this.onClose();
                }).bounds(ix, invY, ibW, 20)
                .tooltip(Tooltip.create(Component.translatable("gui.gman_morph.inv_alliance_tip"))).build());
        ix += ibW + gap;

        this.addRenderableWidget(Button.builder(
                Component.literal("§c" + Component.translatable("gui.gman_morph.inv_astro").getString()), b -> {
                    GManNetwork.CHANNEL.sendToServer(new C2SDirectorActionPacket(Action.START_INVASION, "astro"));
                    this.onClose();
                }).bounds(ix, invY, ibW, 20)
                .tooltip(Tooltip.create(Component.translatable("gui.gman_morph.inv_astro_tip"))).build());
        ix += ibW + gap;

        this.addRenderableWidget(Button.builder(
                Component.literal("§e" + Component.translatable("gui.gman_morph.inv_gman").getString()), b -> {
                    GManNetwork.CHANNEL.sendToServer(new C2SDirectorActionPacket(Action.START_INVASION, "gman"));
                    this.onClose();
                }).bounds(ix, invY, ibW, 20)
                .tooltip(Tooltip.create(Component.translatable("gui.gman_morph.inv_gman_tip"))).build());
        ix += ibW + gap;

        this.addRenderableWidget(Button.builder(
                Component.literal("§7" + Component.translatable("gui.gman_morph.inv_stop").getString()), b -> {
                    GManNetwork.CHANNEL.sendToServer(new C2SDirectorActionPacket(Action.STOP_INVASION));
                    this.onClose();
                }).bounds(ix, invY, innerW - (ibW + gap) * 3, 20).build());

        // Main grid: 6 Titan Showdown Presets (2 cols x 3 rows, cleanly centered with balanced spacing!)
        int gridY = invY + 42;
        int cardGapX = 6;
        int cardGapY = 8;
        int cardW = (innerW - cardGapX) / 2;
        int cardH = Math.max(24, Math.min(34, (py + ph - 34 - gridY - cardGapY * 2) / 3));

        for (int i = 0; i < TitanBattleManager.PRESETS.length; i++) {
            int col = i % 2;
            int row = i / 2;
            int cx = px + 10 + col * (cardW + cardGapX);
            int cy = gridY + row * (cardH + cardGapY);
            final int presetIdx = i;
            String label = Component.translatable(TitanBattleManager.PRESETS[i].nameKey()).getString();
            String tipKey = TitanBattleManager.PRESETS[i].nameKey() + "_tip";
            this.addRenderableWidget(Button.builder(Component.literal("⚔ " + label), b -> {
                GManNetwork.CHANNEL.sendToServer(new C2SDirectorActionPacket(Action.START_BATTLE, String.valueOf(presetIdx)));
                this.onClose();
            }).bounds(cx, cy, cardW, cardH)
                    .tooltip(Tooltip.create(Component.translatable(tipKey))).build());
        }

        // Bottom utility bar: Random Battle! | Clear | Build HQ | Back
        int by = py + ph - 26;
        int bw = (innerW - gap * 3) / 4;
        int bx = px + 10;

        this.addRenderableWidget(Button.builder(
                Component.literal("§d" + Component.translatable("gui.gman_morph.random_battle").getString()), b -> {
                    GManNetwork.CHANNEL.sendToServer(new C2SDirectorActionPacket(Action.RANDOM_BATTLE));
                    this.onClose();
                }).bounds(bx, by, bw, 18).build());
        bx += bw + gap;

        this.addRenderableWidget(Button.builder(
                Component.literal("§c" + Component.translatable("gui.gman_morph.clear_units").getString()), b -> {
                    GManNetwork.CHANNEL.sendToServer(new C2SDirectorActionPacket(Action.CLEAR_BATTLES));
                    this.onClose();
                }).bounds(bx, by, bw, 18).build());
        bx += bw + gap;

        this.addRenderableWidget(Button.builder(
                Component.literal("§b" + Component.translatable("gui.gman_morph.build_hq").getString()), b -> {
                    GManNetwork.CHANNEL.sendToServer(new C2SDirectorActionPacket(Action.BUILD_HQ));
                    this.onClose();
                }).bounds(bx, by, bw, 18).build());
        bx += bw + gap;

        this.addRenderableWidget(Button.builder(
                Component.translatable("gui.gman_morph.back_menu"), b -> {
                    if (minecraft != null) minecraft.setScreen(new GManMorphScreen());
                }).bounds(bx, by, innerW - (bw + gap) * 3, 18).build());
    }

    @Override
    public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(gg);
        gg.fill(px, py, px + pw, py + ph, PANEL_BG);
        gg.renderOutline(px, py, pw, ph, GOLD);

        gg.drawCenteredString(this.font, this.title, px + pw / 2, py + 8, 0xFFFFE57F);
        gg.drawString(this.font, Component.translatable("gui.gman_morph.inv_header"), px + 10, py + 25, 0xFFFF6677, true);
        gg.drawString(this.font, Component.translatable("gui.gman_morph.battles_header"), px + 10, py + 66, 0xFF66CCFF, true);

        super.render(gg, mouseX, mouseY, partialTick);

        // Crisp colored left accent stripe on each of the 6 Titan Showdown cards
        int innerW = pw - 20;
        int invY = py + 36;
        int gridY = invY + 42;
        int cardGapX = 6;
        int cardGapY = 8;
        int cardW = (innerW - cardGapX) / 2;
        int cardH = Math.max(24, Math.min(34, (py + ph - 34 - gridY - cardGapY * 2) / 3));
        for (int i = 0; i < TitanBattleManager.PRESETS.length; i++) {
            int col = i % 2;
            int row = i / 2;
            int cx = px + 10 + col * (cardW + cardGapX);
            int cy = gridY + row * (cardH + cardGapY);
            gg.fill(cx + 1, cy + 1, cx + 4, cy + cardH - 1, 0xFF000000 | TitanBattleManager.PRESETS[i].color());
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
