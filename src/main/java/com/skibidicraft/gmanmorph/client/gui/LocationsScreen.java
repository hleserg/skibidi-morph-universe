package com.skibidicraft.gmanmorph.client.gui;

import com.skibidicraft.gmanmorph.client.GManClientState;
import com.skibidicraft.gmanmorph.network.C2SMorphActionPacket;
import com.skibidicraft.gmanmorph.network.C2SMorphActionPacket.Action;
import com.skibidicraft.gmanmorph.network.GManNetwork;
import com.skibidicraft.gmanmorph.portal.CityPortalManager;
import com.skibidicraft.gmanmorph.portal.LandmarkKind;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.Level;

public class LocationsScreen extends Screen {
    private static final int PANEL_BG = 0xEC0D1017;
    private static final int GOLD = 0xFFF5B727;
    private static final int CARDS_TOP = 37;
    private static final int CARD_H = 27;
    private static final int CARD_GAP = 3;
    private static final int CARD_H_MAIN = 24;
    private static final int CARD_GAP_MAIN = 2;
    private static final int RESET_W = 72;
    private static final int RESET_GAP = 4;
    private static final int MYBASE_BTN_W = 68;

    private static int selectedTab = 0; // 0 = Main, 1 = Faction Bases, 2 = Memes & Secrets, 3 = Worlds

    private int px, py, pw, ph;
    private Button navBtn;
    private Button wildSpawnBtn;

    private static final LandmarkKind[] FACTION_KINDS = {
            LandmarkKind.CAMERA_BASE, LandmarkKind.TV_BASE,
            LandmarkKind.SPEAKER_BASE, LandmarkKind.ASTRO_CITADEL
    };
    private static final LandmarkKind[] WORLDS = {
            LandmarkKind.PALACE, LandmarkKind.RED_CANYON, LandmarkKind.SKY_CITY,
            LandmarkKind.FIRE_CRATER, LandmarkKind.TITAN_VALLEY
    };
    private static final LandmarkKind[] MEME_KINDS = {
            LandmarkKind.SOVIET_SILO, LandmarkKind.SKIBIDI_CATHEDRAL, LandmarkKind.EP1_BATHROOM
    };

    public LocationsScreen() {
        super(Component.translatable("gui.gman_morph.locations_title"));
    }

    private int rowHeight() { return selectedTab == 3 ? 22 : CARD_H; }
    private int rowStep() { return rowHeight() + (selectedTab == 3 ? 1 : CARD_GAP); }

    @Override
    protected void init() {
        pw = Math.min(this.width - 12, 420);
        ph = Math.min(this.height - 6, 234);
        px = (this.width - pw) / 2;
        py = (this.height - ph) / 2;

        int innerW = pw - 20;
        int tpW = innerW - RESET_W - RESET_GAP;
        int lx = px + 10;
        int rx = lx + tpW + RESET_GAP;

        // Location tabs
        int tgap = 4;
        int tw = (innerW - tgap * 3) / 4;
        String[] tabKeys = {"gui.gman_morph.loc_tab_main", "gui.gman_morph.loc_tab_factions", "gui.gman_morph.loc_tab_memes", "gui.gman_morph.loc_tab_adventures"};
        for (int t = 0; t < tabKeys.length; t++) {
            final int tabIdx = t;
            int bx = lx + t * (tw + tgap);
            int curW = (t < 3) ? tw : (innerW - (tw + tgap) * 3);
            String prefix = (selectedTab == t) ? "§e" : "§7";
            this.addRenderableWidget(Button.builder(
                    Component.literal(prefix + Component.translatable(tabKeys[t]).getString()), b -> {
                        selectedTab = tabIdx;
                        if (minecraft != null) {
                            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.1f));
                            this.rebuildWidgets();
                        }
                    }).bounds(bx, py + 17, curW, 16).build());
        }

        String resetText = Component.translatable("gui.gman_morph.loc_reset").getString();
        boolean hasCity = GManClientState.hasLostCityDim();
        int y = py + CARDS_TOP;

        if (selectedTab == 0) {
            y = py + 36;
            // Hero Card 0: Personal Custom Base ("Моя база") with TP | Save | Restore!
            int cgap = 3;
            int myTpW = innerW - MYBASE_BTN_W * 2 - cgap * 2;
            this.addRenderableWidget(Button.builder(Component.empty(), b -> {
                GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(Action.TELEPORT_MY_BASE));
                this.onClose();
            }).bounds(lx, y, myTpW, CARD_H_MAIN).build());
            this.addRenderableWidget(Button.builder(
                    Component.literal("§e★ " + Component.translatable("gui.gman_morph.loc_mybase_save").getString()), b -> {
                        GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(Action.SAVE_MY_BASE));
                        if (minecraft != null) {
                            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.25f));
                        }
                    }).bounds(lx + myTpW + cgap, y, MYBASE_BTN_W, CARD_H_MAIN)
                    .tooltip(Tooltip.create(Component.translatable("gui.gman_morph.loc_mybase_save_tip"))).build());
            this.addRenderableWidget(Button.builder(
                    Component.literal("§a" + Component.translatable("gui.gman_morph.loc_mybase_restore").getString()), b -> {
                        GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(Action.RESTORE_MY_BASE));
                        this.onClose();
                    }).bounds(lx + myTpW + MYBASE_BTN_W + cgap * 2, y, MYBASE_BTN_W, CARD_H_MAIN)
                    .tooltip(Tooltip.create(Component.translatable("gui.gman_morph.loc_mybase_restore_tip"))).build());
            y += CARD_H_MAIN + CARD_GAP_MAIN;

            Action[] tpActions = {Action.TELEPORT_ALPHA, Action.TELEPORT_HQ, Action.TELEPORT_PORTAL, Action.TELEPORT_CITY};
            Action[] resetActions = {Action.RESET_ALPHA, Action.RESET_HQ, Action.RESET_PORTAL, Action.RESET_CITY};
            String[] resetColors = {"§a", "§e", "§b", hasCity ? "§2" : "§7"};
            for (int i = 0; i < 4; i++) {
                final Action tpAct = tpActions[i];
                final Action rsAct = resetActions[i];
                Button tpBtn = this.addRenderableWidget(Button.builder(Component.empty(), b -> {
                    GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(tpAct));
                    this.onClose();
                }).bounds(lx, y, tpW, CARD_H_MAIN).build());
                Button rsBtn = this.addRenderableWidget(Button.builder(
                        Component.literal(resetColors[i] + resetText), b -> {
                            GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(rsAct));
                            this.onClose();
                        }).bounds(rx, y, RESET_W, CARD_H_MAIN).build());
                if (i == 3) {
                    tpBtn.active = hasCity;
                    rsBtn.active = hasCity;
                }
                y += CARD_H_MAIN + CARD_GAP_MAIN;
            }
            int bgap = 4;
            int bw = (innerW - bgap * 2) / 3;
            this.addRenderableWidget(Button.builder(
                    Component.literal("§a" + Component.translatable("gui.gman_morph.loc_build_alpha").getString()), b -> {
                        GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(Action.BUILD_ALPHA));
                        this.onClose();
                    }).bounds(lx, py + 167, bw, 17).build());
            this.addRenderableWidget(Button.builder(
                    Component.literal("§6" + Component.translatable("gui.gman_morph.loc_build_hq").getString()), b -> {
                        GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(Action.BUILD_HQ));
                        this.onClose();
                    }).bounds(lx + bw + bgap, py + 167, bw, 17).build());
            this.addRenderableWidget(Button.builder(
                    Component.literal("§b" + Component.translatable("gui.gman_morph.loc_build_portal").getString()), b -> {
                        GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(Action.BUILD_PORTAL));
                        this.onClose();
                    }).bounds(lx + (bw + bgap) * 2, py + 167, innerW - (bw + bgap) * 2, 17).build());
        } else if (selectedTab == 1 || selectedTab == 3) {
            LandmarkKind[] kinds = selectedTab == 3 ? WORLDS : FACTION_KINDS;
            for (LandmarkKind k : kinds) {
                this.addRenderableWidget(Button.builder(Component.empty(), b -> {
                    GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(Action.TELEPORT_LANDMARK, k.id));
                    this.onClose();
                }).bounds(lx, y, tpW, rowHeight()).build());
                this.addRenderableWidget(Button.builder(
                        Component.literal(k.chatColor + resetText), b -> {
                            GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(Action.RESET_LANDMARK, k.id));
                            this.onClose();
                        }).bounds(rx, y, RESET_W, rowHeight()).build());
                y += rowStep();
            }
            int bgap = 3;
            int bw = (innerW - bgap * (kinds.length - 1)) / kinds.length;
            for (int i = 0; i < kinds.length; i++) {
                final LandmarkKind k = kinds[i];
                int bx = lx + i * (bw + bgap);
                int curW = i < kinds.length - 1 ? bw : lx + innerW - bx;
                String label = Component.translatable(k.langBase() + ".build").getString();
                if (k.isExpedition()) label = "+ " + label;
                this.addRenderableWidget(Button.builder(
                        Component.literal(k.chatColor + label), b -> {
                            GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(Action.BUILD_LANDMARK, k.id));
                            this.onClose();
                        }).bounds(bx, py + 167, curW, 17).build());
            }
        } else {
            for (LandmarkKind k : MEME_KINDS) {
                this.addRenderableWidget(Button.builder(Component.empty(), b -> {
                    GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(Action.TELEPORT_LANDMARK, k.id));
                    this.onClose();
                }).bounds(lx, y, tpW, CARD_H).build());
                this.addRenderableWidget(Button.builder(
                        Component.literal(k.chatColor + resetText), b -> {
                            GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(Action.RESET_LANDMARK, k.id));
                            this.onClose();
                        }).bounds(rx, y, RESET_W, CARD_H).build());
                y += CARD_H + CARD_GAP;
            }
            int bgap = 3;
            int bw = (innerW - bgap * 3) / 4;
            for (int i = 0; i < MEME_KINDS.length; i++) {
                final LandmarkKind k = MEME_KINDS[i];
                int bx = lx + i * (bw + bgap);
                this.addRenderableWidget(Button.builder(
                        Component.literal(k.chatColor + Component.translatable(k.langBase() + ".build").getString()), b -> {
                            GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(Action.BUILD_LANDMARK, k.id));
                            this.onClose();
                        }).bounds(bx, py + 167, bw, 17).build());
            }
            this.addRenderableWidget(Button.builder(
                    Component.literal("§6" + Component.translatable("gui.gman_morph.give_fun_kit_short").getString()), b -> {
                        GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(Action.GIVE_FUN_KIT));
                        if (minecraft != null) {
                            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.25f));
                        }
                    }).bounds(lx + (bw + bgap) * 3, py + 167, innerW - (bw + bgap) * 3, 17)
                    .tooltip(Tooltip.create(Component.translatable("gui.gman_morph.give_fun_kit_tip"))).build());
        }

        // Utility & Anti-Lag Control Bar: HUD Arrow | Kill Wild Mobs | Wild Spawns ON/OFF
        int ugap = 4;
        int uw = (innerW - ugap * 2) / 3;
        navBtn = this.addRenderableWidget(Button.builder(Component.empty(), b -> {
            boolean on = GManClientState.toggleNavigator();
            updateNavLabel();
            if (minecraft != null) {
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, on ? 1.25f : 0.9f));
            }
        }).bounds(lx, py + 187, uw, 17).build());
        updateNavLabel();

        this.addRenderableWidget(Button.builder(
                Component.literal("§c" + Component.translatable("gui.gman_morph.clear_wild_short").getString()), b -> {
                    GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(Action.CLEAR_WILD_MOBS));
                    if (minecraft != null) {
                        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
                    }
                }).bounds(lx + uw + ugap, py + 187, uw, 17)
                .tooltip(Tooltip.create(Component.translatable("gui.gman_morph.clear_wild_tip"))).build());

        wildSpawnBtn = this.addRenderableWidget(Button.builder(Component.empty(), b -> {
            GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(Action.TOGGLE_WILD_SPAWNS));
            if (minecraft != null) {
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.15f));
            }
        }).bounds(lx + (uw + ugap) * 2, py + 187, innerW - (uw + ugap) * 2, 17)
                .tooltip(Tooltip.create(Component.translatable("gui.gman_morph.wild_spawns_tip"))).build());
        updateWildSpawnLabel();

        // Bottom Back button
        this.addRenderableWidget(Button.builder(
                Component.translatable("gui.gman_morph.back_menu"), b -> {
                    if (minecraft != null) minecraft.setScreen(new GManMorphScreen());
                }).bounds(px + pw / 2 - 58, py + 208, 116, 18).build());
    }

    private void updateNavLabel() {
        if (navBtn != null) {
            boolean on = GManClientState.isNavigatorEnabled();
            navBtn.setMessage(Component.translatable(on ? "gui.gman_morph.nav_short_on" : "gui.gman_morph.nav_short_off"));
        }
    }

    private void updateWildSpawnLabel() {
        if (wildSpawnBtn != null) {
            boolean off = GManClientState.isWildSpawnsDisabled();
            wildSpawnBtn.setMessage(Component.translatable(off ? "gui.gman_morph.wild_spawns_short_off" : "gui.gman_morph.wild_spawns_short_on"));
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

    private void drawCardOverlay(GuiGraphics gg, int lx, int cy, int cardH, int cardCenterX, int maxW,
                                 int accentColor, String title, String sub) {
        gg.fill(lx + 1, cy + 1, lx + 4, cy + cardH - 1, accentColor);
        String ttl = this.font.width(title) > maxW ? this.font.plainSubstrByWidth(title, maxW - 4) + ".." : title;
        int ty = cy + (cardH - 18) / 2;
        int sy = ty + (cardH <= 24 ? 10 : 11);
        gg.drawCenteredString(this.font, ttl, cardCenterX, ty, 0xFFFFFFFF);
        String s = this.font.width(sub) > maxW ? this.font.plainSubstrByWidth(sub, maxW - 4) + ".." : sub;
        gg.drawCenteredString(this.font, s, cardCenterX, sy, 0xFFB0C4DE);
    }

    @Override
    public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        updateWildSpawnLabel();
        this.renderBackground(gg);
        gg.fill(px, py, px + pw, py + ph, PANEL_BG);
        gg.renderOutline(px, py, pw, ph, GOLD);

        gg.drawCenteredString(this.font, this.title, px + pw / 2, py + 5, 0xFFFFE57F);

        super.render(gg, mouseX, mouseY, partialTick);

        int innerW = pw - 20;
        int tpW = innerW - RESET_W - RESET_GAP;
        int lx = px + 10;
        int cardCenterX = lx + tpW / 2;
        int maxW = tpW - 14;

        if (selectedTab == 3) {
            gg.drawCenteredString(this.font, Component.translatable("gui.gman_morph.adventure_hint"),
                    px + pw / 2, py + 155, 0xFFA8BDDA);
        }

        // Gold highlight outline around active tab
        int tgap = 4;
        int tw = (innerW - tgap * 3) / 4;
        int activeBx = lx + selectedTab * (tw + tgap);
        int activeW = (selectedTab < 3) ? tw : (innerW - (tw + tgap) * 3);
        gg.renderOutline(activeBx, py + 17, activeW, 16, GOLD);

        boolean inCity = minecraft != null && minecraft.player != null
                && minecraft.player.level().dimension().equals(CityPortalManager.LOST_CITY_DIM);
        boolean inOw = minecraft != null && minecraft.player != null
                && minecraft.player.level().dimension().equals(Level.OVERWORLD);

        int y = py + CARDS_TOP;
        if (selectedTab == 0) {
            int myY = py + 36;
            int cgap = 3;
            int myTpW = innerW - MYBASE_BTN_W * 2 - cgap * 2;
            BlockPos myPos = GManClientState.getPlayerBasePos();
            boolean mySameDim = minecraft != null && minecraft.player != null
                    && minecraft.player.level().dimension().location().toString().equals(GManClientState.getPlayerBaseDim());
            String myTitle = "§6★ " + Component.translatable("gui.gman_morph.loc_mybase_title").getString();
            String mySub;
            if (myPos == null) {
                mySub = Component.translatable("gui.gman_morph.loc_mybase_sub_empty").getString();
            } else {
                String coords = coordHint(myPos, mySameDim, "gui.gman_morph.loc_mybase_sub_empty");
                mySub = GManClientState.isPlayerBaseAutoSave()
                        ? Component.translatable("gui.gman_morph.loc_mybase_sub_auto", coords).getString()
                        : coords;
            }
            gg.renderOutline(lx, myY, innerW, CARD_H_MAIN, GOLD);
            drawCardOverlay(gg, lx, myY, CARD_H_MAIN, lx + myTpW / 2, myTpW - 14, 0xFFFFCC33, myTitle, mySub);

            int rowY = myY + CARD_H_MAIN + CARD_GAP_MAIN;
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
                drawCardOverlay(gg, lx, rowY + i * (CARD_H_MAIN + CARD_GAP_MAIN), CARD_H_MAIN, cardCenterX, maxW, cols[i], titles[i], subs[i]);
            }
        } else if (selectedTab == 1 || selectedTab == 3) {
            LandmarkKind[] kinds = selectedTab == 3 ? WORLDS : FACTION_KINDS;
            for (int i = 0; i < kinds.length; i++) {
                LandmarkKind k = kinds[i];
                BlockPos pos = GManClientState.getLandmarkPos(k.id);
                boolean sameDim = GManClientState.isLandmarkInCity(k.id) ? inCity : inOw;
                String title = k.chatColor + "✦ " + Component.translatable(k.langBase()).getString();
                String sub = coordHint(pos, sameDim, k.langBase() + ".sub");
                drawCardOverlay(gg, lx, y + i * rowStep(), rowHeight(), cardCenterX, maxW, 0xFF000000 | k.colorRgb, title, sub);
            }
        } else {
            for (int i = 0; i < MEME_KINDS.length; i++) {
                LandmarkKind k = MEME_KINDS[i];
                BlockPos pos = GManClientState.getLandmarkPos(k.id);
                boolean sameDim = GManClientState.isLandmarkInCity(k.id) ? inCity : inOw;
                String title = k.chatColor + "✦ " + Component.translatable(k.langBase()).getString();
                String sub = coordHint(pos, sameDim, k.langBase() + ".sub");
                drawCardOverlay(gg, lx, y + i * (CARD_H + CARD_GAP), CARD_H, cardCenterX, maxW, 0xFF000000 | k.colorRgb, title, sub);
            }
            // Compact tip box cleanly below the 3 cards (above the build row at py+167!)
            int tipY = py + 131;
            int tipH = 31;
            gg.fill(lx, tipY, lx + innerW, tipY + tipH, 0xD0141A24);
            gg.renderOutline(lx, tipY, innerW, tipH, 0xFF5C3A3A);
            gg.drawCenteredString(this.font, Component.translatable("gui.gman_morph.meme_tips_title"), px + pw / 2, tipY + 4, 0xFFFFE57F);
            String tipLine = Component.translatable("gui.gman_morph.meme_tip_soviet").getString();
            if (this.font.width(tipLine) > innerW - 14) {
                tipLine = this.font.plainSubstrByWidth(tipLine, innerW - 18) + "..";
            }
            gg.drawCenteredString(this.font, tipLine, px + pw / 2, tipY + 14, 0xFFFFC5B0);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
