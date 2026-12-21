package com.skibidicraft.gmanmorph.client.gui;

import com.skibidicraft.gmanmorph.battle.TitanBattleManager;
import com.skibidicraft.gmanmorph.client.GManClientState;
import com.skibidicraft.gmanmorph.network.C2SDirectorActionPacket;
import com.skibidicraft.gmanmorph.network.C2SDirectorActionPacket.Action;
import com.skibidicraft.gmanmorph.network.GManNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

public class BattleDirectorScreen extends Screen {
    private static final int PANEL_BG = 0xEC0D1017;
    private static final int GOLD = 0xFFF5B727;

    private static int selectedTab = 0; // 0 = World Siege Mode, 1 = Classic Titan Battles & 5-Wave Invasion

    private int px, py, pw, ph;
    private Button wildSpawnBtn;
    private Button playerModeBtn;
    private Button breakWorldBtn;
    private Button reinforceBtn;
    private Button restoreBtn;

    public BattleDirectorScreen() {
        super(Component.translatable("gui.gman_morph.director_title"));
    }

    private void playClick(float pitch) {
        if (minecraft != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, pitch));
        }
    }

    @Override
    protected void init() {
        GManNetwork.CHANNEL.sendToServer(new C2SDirectorActionPacket(Action.SIEGE_SYNC));
        pw = Math.min(this.width - 12, 460);
        ph = Math.min(this.height - 10, 232);
        px = (this.width - pw) / 2;
        py = (this.height - ph) / 2;

        int lx = px + 10;
        int innerW = pw - 20;
        int gap = 4;

        // Top 2-tab bar
        int tw = (innerW - gap) / 2;
        String[] tabKeys = {"gui.gman_morph.dir_tab_siege", "gui.gman_morph.dir_tab_battles"};
        for (int t = 0; t < 2; t++) {
            final int tabIdx = t;
            int bx = lx + t * (tw + gap);
            int curW = (t == 0) ? tw : (innerW - tw - gap);
            String prefix = (selectedTab == t) ? "§e" : "§7";
            this.addRenderableWidget(Button.builder(
                    Component.literal(prefix + Component.translatable(tabKeys[t]).getString()), b -> {
                        selectedTab = tabIdx;
                        playClick(1.1f);
                        this.rebuildWidgets();
                    }).bounds(bx, py + 17, curW, 16).build());
        }

        if (selectedTab == 0) {
            initSiegeTab(lx, innerW, gap);
        } else {
            initBattlesTab(lx, innerW, gap);
        }
    }

    private void initSiegeTab(int lx, int innerW, int gap) {
        // Row 1: Launch Faction World Sieges (Astro | Alliance | Skibidi | 3-Way Total War)
        int r1Y = py + 64;
        int fw = (innerW - gap * 3) / 4;
        String[] ids = {"astro", "alliance", "skibidi", "total"};
        String[] labels = {
                "§6★ " + Component.translatable("gui.gman_morph.siege_btn_astro").getString(),
                "§b★ " + Component.translatable("gui.gman_morph.siege_btn_alliance").getString(),
                "§a★ " + Component.translatable("gui.gman_morph.siege_btn_skibidi").getString(),
                "§c⚔ " + Component.translatable("gui.gman_morph.siege_btn_total").getString()
        };
        String[] tips = {
                "gui.gman_morph.siege_tip_astro",
                "gui.gman_morph.siege_tip_alliance",
                "gui.gman_morph.siege_tip_skibidi",
                "gui.gman_morph.siege_tip_total"
        };
        for (int i = 0; i < 4; i++) {
            final String id = ids[i];
            int bx = lx + i * (fw + gap);
            int curW = (i < 3) ? fw : (innerW - (fw + gap) * 3);
            this.addRenderableWidget(Button.builder(Component.literal(labels[i]), b -> {
                if ("total".equals(id)) {
                    GManNetwork.CHANNEL.sendToServer(new C2SDirectorActionPacket(Action.SIEGE_TOTAL_WAR));
                } else {
                    GManNetwork.CHANNEL.sendToServer(new C2SDirectorActionPacket(Action.SIEGE_START, id));
                }
                playClick(0.95f);
                this.onClose();
            }).bounds(bx, r1Y, curW, 24)
                    .tooltip(Tooltip.create(Component.translatable(tips[i]))).build());
        }

        // Row 2: Live-synced toggle rules (Player protection | Break world | Sky reinforcements)
        int r2Y = py + 103;
        int rw = (innerW - gap * 2) / 3;
        playerModeBtn = this.addRenderableWidget(Button.builder(Component.empty(), b -> {
            GManNetwork.CHANNEL.sendToServer(new C2SDirectorActionPacket(Action.SIEGE_TOGGLE_PLAYER));
            playClick(1.15f);
        }).bounds(lx, r2Y, rw, 18)
                .tooltip(Tooltip.create(Component.translatable("gui.gman_morph.siege_player_tip"))).build());

        breakWorldBtn = this.addRenderableWidget(Button.builder(Component.empty(), b -> {
            GManNetwork.CHANNEL.sendToServer(new C2SDirectorActionPacket(Action.SIEGE_TOGGLE_BLOCKS));
            playClick(1.05f);
        }).bounds(lx + rw + gap, r2Y, rw, 18)
                .tooltip(Tooltip.create(Component.translatable("gui.gman_morph.siege_blocks_tip"))).build());

        reinforceBtn = this.addRenderableWidget(Button.builder(Component.empty(), b -> {
            GManNetwork.CHANNEL.sendToServer(new C2SDirectorActionPacket(Action.SIEGE_TOGGLE_REINFORCE));
            playClick(1.1f);
        }).bounds(lx + (rw + gap) * 2, r2Y, innerW - (rw + gap) * 2, 18)
                .tooltip(Tooltip.create(Component.translatable("gui.gman_morph.siege_reinforce_tip"))).build());

        // Row 3: Tactical Controls (Bombardment strike | Move combat zone forward)
        int r3Y = py + 131;
        int hw = (innerW - gap) / 2;
        this.addRenderableWidget(Button.builder(
                Component.literal("§e⚡ " + Component.translatable("gui.gman_morph.siege_bombard").getString()), b -> {
                    GManNetwork.CHANNEL.sendToServer(new C2SDirectorActionPacket(Action.SIEGE_BOMBARD));
                    playClick(0.85f);
                    this.onClose();
                }).bounds(lx, r3Y, hw, 18)
                .tooltip(Tooltip.create(Component.translatable("gui.gman_morph.siege_bombard_tip"))).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("§b✦ " + Component.translatable("gui.gman_morph.siege_move_anchor").getString()), b -> {
                    GManNetwork.CHANNEL.sendToServer(new C2SDirectorActionPacket(Action.SIEGE_MOVE_ANCHOR));
                    playClick(1.2f);
                    this.onClose();
                }).bounds(lx + hw + gap, r3Y, innerW - hw - gap, 18)
                .tooltip(Tooltip.create(Component.translatable("gui.gman_morph.siege_move_anchor_tip"))).build());

        // Row 4: HERO CLEANUP & WORLD RESTORE BUTTONS (keep screen open so user can click both!)
        int r4Y = py + 157;
        this.addRenderableWidget(Button.builder(
                Component.literal("§c⚔ " + Component.translatable("gui.gman_morph.siege_clear_btn").getString()), b -> {
                    GManNetwork.CHANNEL.sendToServer(new C2SDirectorActionPacket(Action.SIEGE_CLEAR));
                    playClick(0.95f);
                }).bounds(lx, r4Y, hw, 24)
                .tooltip(Tooltip.create(Component.translatable("gui.gman_morph.siege_clear_tip"))).build());

        restoreBtn = this.addRenderableWidget(Button.builder(Component.empty(), b -> {
            GManNetwork.CHANNEL.sendToServer(new C2SDirectorActionPacket(Action.SIEGE_RESTORE));
            playClick(1.25f);
        }).bounds(lx + hw + gap, r4Y, innerW - hw - gap, 24)
                .tooltip(Tooltip.create(Component.translatable("gui.gman_morph.siege_restore_tip"))).build());

        // Bottom bar: Anti-lag wild mobs + Back
        int by = py + ph - 24;
        int bw = (innerW - gap * 2) / 3;
        this.addRenderableWidget(Button.builder(
                Component.literal("§c" + Component.translatable("gui.gman_morph.clear_wild_short").getString()), b -> {
                    GManNetwork.CHANNEL.sendToServer(new C2SDirectorActionPacket(Action.CLEAR_WILD_MOBS));
                    playClick(1.0f);
                }).bounds(lx, by, bw, 18)
                .tooltip(Tooltip.create(Component.translatable("gui.gman_morph.clear_wild_tip"))).build());

        wildSpawnBtn = this.addRenderableWidget(Button.builder(Component.empty(), b -> {
            GManNetwork.CHANNEL.sendToServer(new C2SDirectorActionPacket(Action.TOGGLE_WILD_SPAWNS));
            playClick(1.15f);
        }).bounds(lx + bw + gap, by, bw, 18)
                .tooltip(Tooltip.create(Component.translatable("gui.gman_morph.wild_spawns_tip"))).build());

        this.addRenderableWidget(Button.builder(
                Component.translatable("gui.gman_morph.back_menu"), b -> {
                    if (minecraft != null) minecraft.setScreen(new GManMorphScreen());
                }).bounds(lx + (bw + gap) * 2, by, innerW - (bw + gap) * 2, 18).build());

        updateDynamicLabels();
    }

    private void initBattlesTab(int lx, int innerW, int gap) {
        // Classic 5-Wave Invasion row
        int invY = py + 47;
        int ibW = (innerW - gap * 3) / 4;
        int ix = lx;

        this.addRenderableWidget(Button.builder(
                Component.literal("§b" + Component.translatable("gui.gman_morph.inv_alliance").getString()), b -> {
                    GManNetwork.CHANNEL.sendToServer(new C2SDirectorActionPacket(Action.START_INVASION, "alliance"));
                    this.onClose();
                }).bounds(ix, invY, ibW, 18)
                .tooltip(Tooltip.create(Component.translatable("gui.gman_morph.inv_alliance_tip"))).build());
        ix += ibW + gap;

        this.addRenderableWidget(Button.builder(
                Component.literal("§c" + Component.translatable("gui.gman_morph.inv_astro").getString()), b -> {
                    GManNetwork.CHANNEL.sendToServer(new C2SDirectorActionPacket(Action.START_INVASION, "astro"));
                    this.onClose();
                }).bounds(ix, invY, ibW, 18)
                .tooltip(Tooltip.create(Component.translatable("gui.gman_morph.inv_astro_tip"))).build());
        ix += ibW + gap;

        this.addRenderableWidget(Button.builder(
                Component.literal("§e" + Component.translatable("gui.gman_morph.inv_gman").getString()), b -> {
                    GManNetwork.CHANNEL.sendToServer(new C2SDirectorActionPacket(Action.START_INVASION, "gman"));
                    this.onClose();
                }).bounds(ix, invY, ibW, 18)
                .tooltip(Tooltip.create(Component.translatable("gui.gman_morph.inv_gman_tip"))).build());
        ix += ibW + gap;

        this.addRenderableWidget(Button.builder(
                Component.literal("§7" + Component.translatable("gui.gman_morph.inv_stop").getString()), b -> {
                    GManNetwork.CHANNEL.sendToServer(new C2SDirectorActionPacket(Action.STOP_INVASION));
                    this.onClose();
                }).bounds(ix, invY, innerW - (ibW + gap) * 3, 18).build());

        // Main grid: 6 Titan Showdown Presets (2 cols x 3 rows)
        int by = py + ph - 24;
        int antiLagY = by - 22;
        int gridY = py + 80;
        int cardGapX = 6;
        int cardGapY = 5;
        int cardW = (innerW - cardGapX) / 2;
        int cardH = Math.max(22, Math.min(29, (antiLagY - 6 - gridY - cardGapY * 2) / 3));

        for (int i = 0; i < TitanBattleManager.PRESETS.length; i++) {
            int col = i % 2;
            int row = i / 2;
            int cx = lx + col * (cardW + cardGapX);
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

        // Anti-Lag Wild Mob Control row
        int alW = (innerW - gap) / 2;
        this.addRenderableWidget(Button.builder(
                Component.literal("§c" + Component.translatable("gui.gman_morph.clear_wild").getString()), b -> {
                    GManNetwork.CHANNEL.sendToServer(new C2SDirectorActionPacket(Action.CLEAR_WILD_MOBS));
                    playClick(1.0f);
                }).bounds(lx, antiLagY, alW, 18)
                .tooltip(Tooltip.create(Component.translatable("gui.gman_morph.clear_wild_tip"))).build());

        wildSpawnBtn = this.addRenderableWidget(Button.builder(Component.empty(), b -> {
            GManNetwork.CHANNEL.sendToServer(new C2SDirectorActionPacket(Action.TOGGLE_WILD_SPAWNS));
            playClick(1.15f);
        }).bounds(lx + alW + gap, antiLagY, innerW - alW - gap, 18)
                .tooltip(Tooltip.create(Component.translatable("gui.gman_morph.wild_spawns_tip"))).build());

        // Bottom utility bar: Random Battle! | Clear | Build HQ | Back
        int bw = (innerW - gap * 3) / 4;
        int bx = lx;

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

        updateDynamicLabels();
    }

    private void updateDynamicLabels() {
        if (wildSpawnBtn != null) {
            boolean off = GManClientState.isWildSpawnsDisabled();
            wildSpawnBtn.setMessage(Component.translatable(
                    selectedTab == 0
                            ? (off ? "gui.gman_morph.wild_spawns_short_off" : "gui.gman_morph.wild_spawns_short_on")
                            : (off ? "gui.gman_morph.wild_spawns_off" : "gui.gman_morph.wild_spawns_on")));
        }
        if (playerModeBtn != null) {
            playerModeBtn.setMessage(Component.translatable(
                    GManClientState.isSiegeIgnorePlayer()
                            ? "gui.gman_morph.siege_player_safe"
                            : "gui.gman_morph.siege_player_faction"));
        }
        if (breakWorldBtn != null) {
            breakWorldBtn.setMessage(Component.translatable(
                    GManClientState.isSiegeBreakWorld()
                            ? "gui.gman_morph.siege_blocks_on"
                            : "gui.gman_morph.siege_blocks_off"));
        }
        if (reinforceBtn != null) {
            reinforceBtn.setMessage(Component.translatable(
                    GManClientState.isSiegeReinforcements()
                            ? "gui.gman_morph.siege_reinforce_on"
                            : "gui.gman_morph.siege_reinforce_off"));
        }
        if (restoreBtn != null) {
            int saved = GManClientState.getSiegeSavedBlocks();
            String base = Component.translatable("gui.gman_morph.siege_restore_btn").getString();
            restoreBtn.setMessage(Component.literal((saved > 0 ? "§a⟲ " : "§7⟲ ") + base + " (" + saved + ")"));
            restoreBtn.active = true;
        }
    }

    @Override
    public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        updateDynamicLabels();
        this.renderBackground(gg);
        gg.fill(px, py, px + pw, py + ph, PANEL_BG);
        gg.renderOutline(px, py, pw, ph, GOLD);

        gg.drawCenteredString(this.font, this.title, px + pw / 2, py + 5, 0xFFFFE57F);

        int lx = px + 10;
        int innerW = pw - 20;
        int gap = 4;

        if (selectedTab == 0) {
            // Live World Siege telemetry readout bar
            gg.fill(lx, py + 36, lx + innerW, py + 50, 0xD0131B26);
            gg.renderOutline(lx, py + 36, innerW, 14, 0xFF3E556B);
            int a = GManClientState.getSiegeAstroCount();
            int al = GManClientState.getSiegeAllianceCount();
            int sk = GManClientState.getSiegeSkibidiCount();
            int saved = GManClientState.getSiegeSavedBlocks();
            String status = (a + al + sk == 0 && saved == 0)
                    ? Component.translatable("gui.gman_morph.siege_status_idle").getString()
                    : Component.translatable("gui.gman_morph.siege_status_live", a, al, sk, saved).getString();
            if (this.font.width(status) > innerW - 10) {
                status = this.font.plainSubstrByWidth(status, innerW - 14) + "..";
            }
            gg.drawCenteredString(this.font, status, px + pw / 2, py + 39, 0xFFE6ECF8);

            gg.drawString(this.font, Component.translatable("gui.gman_morph.siege_hdr_launch"), lx, py + 53, 0xFFFFB84D, false);
            gg.drawString(this.font, Component.translatable("gui.gman_morph.siege_hdr_rules"), lx, py + 92, 0xFF88EEAA, false);
            gg.drawString(this.font, Component.translatable("gui.gman_morph.siege_hdr_tactics"), lx, py + 122, 0xFF77CCFF, false);
        } else {
            gg.drawString(this.font, Component.translatable("gui.gman_morph.inv_header"), lx, py + 36, 0xFFFF6677, false);
            gg.drawString(this.font, Component.translatable("gui.gman_morph.battles_header"), lx, py + 69, 0xFF66CCFF, false);
        }

        super.render(gg, mouseX, mouseY, partialTick);

        // Highlight active tab
        int tw = (innerW - gap) / 2;
        int activeBx = lx + selectedTab * (tw + gap);
        int activeW = (selectedTab == 0) ? tw : (innerW - tw - gap);
        gg.renderOutline(activeBx, py + 17, activeW, 16, GOLD);

        if (selectedTab == 0) {
            // Left color accent stripes on the 4 faction launch buttons + hero outlines
            int r1Y = py + 64;
            int fw = (innerW - gap * 3) / 4;
            int[] fCols = {0xFFFF5522, 0xFF33CCFF, 0xFF77FF44, 0xFFFF2244};
            for (int i = 0; i < 4; i++) {
                int bx = lx + i * (fw + gap);
                gg.fill(bx + 1, r1Y + 1, bx + 4, r1Y + 23, fCols[i]);
            }
            int hw = (innerW - gap) / 2;
            gg.renderOutline(lx, py + 157, hw, 24, 0xFFD93838);
            if (GManClientState.getSiegeSavedBlocks() > 0) {
                gg.renderOutline(lx + hw + gap, py + 157, innerW - hw - gap, 24, 0xFF44FF88);
            }
        } else {
            int by = py + ph - 24;
            int antiLagY = by - 22;
            int gridY = py + 80;
            int cardGapX = 6;
            int cardGapY = 5;
            int cardW = (innerW - cardGapX) / 2;
            int cardH = Math.max(22, Math.min(29, (antiLagY - 6 - gridY - cardGapY * 2) / 3));
            for (int i = 0; i < TitanBattleManager.PRESETS.length; i++) {
                int col = i % 2;
                int row = i / 2;
                int cx = lx + col * (cardW + cardGapX);
                int cy = gridY + row * (cardH + cardGapY);
                gg.fill(cx + 1, cy + 1, cx + 4, cy + cardH - 1, 0xFF000000 | TitanBattleManager.PRESETS[i].color());
            }
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
