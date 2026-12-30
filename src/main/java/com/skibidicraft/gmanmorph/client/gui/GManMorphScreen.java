package com.skibidicraft.gmanmorph.client.gui;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.skibidicraft.gmanmorph.client.GManClientState;
import com.skibidicraft.gmanmorph.client.GManKeybinds;
import com.skibidicraft.gmanmorph.client.render.GManMorphAnimatable;
import com.skibidicraft.gmanmorph.client.render.GManMorphRenderer;
import com.skibidicraft.gmanmorph.morph.*;
import com.skibidicraft.gmanmorph.network.C2SMorphActionPacket;
import com.skibidicraft.gmanmorph.network.GManNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class GManMorphScreen extends Screen {
    private static final int GOLD = 0xFFF5B727;
    private static final int PANEL_BG = 0xEC0D1017;
    private static final int CARD_BG = 0xCC161B26;
    private static final int ROW_H = 18;
    private static final int ROW_GAP = 2;

    private enum Tab {
        FAV("faction.gman_morph.fav", null, 0xFFFFD93D),
        ASTRO("faction.gman_morph.astro", Faction.ASTRO, 0xFFFF3355),
        GMAN("faction.gman_morph.gman", Faction.GMAN, 0xFFFFD93D),
        TITANS("faction.gman_morph.titans", Faction.TITANS, 0xFF44BBFF),
        SCIENTISTS("faction.gman_morph.scientists", Faction.SCIENTISTS, 0xFF66FF44),
        AGENTS("faction.gman_morph.agents", Faction.AGENTS, 0xFFAA66FF),
        ZOO("faction.gman_morph.zoo", Faction.SKIBIDI_ZOO, 0xFFFF9922),
        ALL("faction.gman_morph.all", null, 0xFFCCCCCC);

        final String labelKey;
        final Faction faction;
        final int color;

        Tab(String labelKey, Faction faction, int color) {
            this.labelKey = labelKey;
            this.faction = faction;
            this.color = color;
        }
    }

    private Tab activeTab = Tab.ASTRO;
    private final List<CharacterDef> filtered = new ArrayList<>();
    private CharacterDef selected = CharacterRegistry.byId("astro_bastion");
    private int scrollOffset = 0;
    private float spinYaw = 25.0f;
    private CharacterDef lastPreview;
    private boolean draggingPreview = false;
    private boolean previewAttackPose = false;
    private long lastClickMs = 0;
    private String lastClickId = "";

    private int px, py, pw, ph;
    private int tabY, tabH = 16;
    private final int[] tabX = new int[Tab.values().length];
    private final int[] tabW = new int[Tab.values().length];
    private int listX, listY, listW, listH;
    private int prevX, prevY, prevW, prevH;

    private EditBox searchBox;
    private Button evoBtn;
    private Button poseBtn;
    private Button sizeBtn;
    private Button blocksBtn;
    private Button morphBtn;

    public GManMorphScreen() {
        super(Component.translatable("gui.gman_morph.title"));
    }

    @Override
    protected void init() {
        if (minecraft != null && minecraft.player != null) {
            CharacterDef cur = MorphManager.get(minecraft.player).def();
            if (cur.isMorphed()) {
                selected = cur;
                for (Tab t : Tab.values()) {
                    if (t.faction == cur.faction) {
                        activeTab = t;
                        break;
                    }
                }
            }
        }

        pw = Math.min(this.width - 10, 496);
        ph = Math.min(this.height - 10, 276);
        px = (this.width - pw) / 2;
        py = (this.height - ph) / 2;

        // Compact top-right header pills: Evo | Battles | Locations
        int portalBtnW = 56;
        int battlesBtnW = 48;
        int evoBtnW = 68;
        int hx = px + pw - 8 - portalBtnW;
        this.addRenderableWidget(Button.builder(
                Component.literal("§b" + Component.translatable("gui.gman_morph.locations_btn").getString()),
                btn -> {
                    if (minecraft != null) minecraft.setScreen(new LocationsScreen());
                }).bounds(hx, py + 3, portalBtnW, 14).build());
        hx -= battlesBtnW + 3;
        this.addRenderableWidget(Button.builder(
                Component.literal("§6" + Component.translatable("gui.gman_morph.battles_btn").getString()),
                btn -> {
                    if (minecraft != null) minecraft.setScreen(new BattleDirectorScreen());
                }).bounds(hx, py + 3, battlesBtnW, 14).build());
        hx -= evoBtnW + 3;
        evoBtn = this.addRenderableWidget(Button.builder(Component.empty(),
                btn -> GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(C2SMorphActionPacket.Action.TOGGLE_EVOLUTION)))
                .bounds(hx, py + 3, evoBtnW, 14).build());

        // Top faction tabs
        tabY = py + 20;
        Tab[] tabs = Tab.values();
        int tabsTotalW = pw - 16;
        int tGap = 2;
        int curX = px + 8;
        int favW = 24;
        int restW = (tabsTotalW - favW - tGap * (tabs.length - 1)) / (tabs.length - 1);
        for (int i = 0; i < tabs.length; i++) {
            tabX[i] = curX;
            tabW[i] = (i == 0) ? favW : (i == tabs.length - 1 ? (px + pw - 8 - curX) : restW);
            curX += tabW[i] + tGap;
        }

        listX = px + 8;
        int searchY = tabY + tabH + 4;
        listW = Math.min(206, pw * 43 / 100);
        int searchH = 16;
        listY = searchY + searchH + 4;
        listH = (py + ph - 30) - listY;

        prevX = listX + listW + 8;
        prevY = searchY;
        prevW = (px + pw - 8) - prevX;
        prevH = Math.max(72, ph - 146);

        // Toggleable Attack / Idle 3D preview pose pill inside preview box top-right
        poseBtn = this.addRenderableWidget(Button.builder(Component.empty(), btn -> {
            previewAttackPose = !previewAttackPose;
            updatePoseBtn();
            if (minecraft != null) {
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, previewAttackPose ? 1.25f : 0.95f));
            }
        }).bounds(prevX + prevW - 48, prevY + 3, 45, 13).build());
        updatePoseBtn();

        // Search box + playful Random character button right beside it!
        String prevQuery = searchBox != null ? searchBox.getValue() : "";
        int randBtnW = 18;
        searchBox = new EditBox(this.font, listX, searchY, listW - randBtnW - 2, searchH, Component.translatable("gui.gman_morph.search"));
        searchBox.setHint(Component.translatable("gui.gman_morph.search"));
        searchBox.setMaxLength(40);
        searchBox.setValue(prevQuery);
        searchBox.setResponder(s -> {
            scrollOffset = 0;
            rebuildFiltered();
        });
        this.addRenderableWidget(searchBox);

        this.addRenderableWidget(Button.builder(Component.literal("§e§l?"), btn -> {
            CharacterDef rnd = CharacterRegistry.randomAvailable(new java.util.Random());
            if (rnd != null && rnd.isMorphed()) {
                activeTab = Tab.ALL;
                if (searchBox != null && !searchBox.getValue().isEmpty()) searchBox.setValue("");
                rebuildFiltered();
                selected = rnd;
                ensureSelectedVisible();
                updateBottomButtons();
                if (minecraft != null) {
                    minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.3f));
                }
            }
        }).bounds(listX + listW - randBtnW, searchY, randBtnW, searchH)
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("gui.gman_morph.random_tip")))
                .build());

        // Bottom bar buttons: Size | Blocks | Навыки 1-4 | В человека | Превратиться!
        int by = py + ph - 24;
        int gap = 3;
        int innerW = pw - 16;
        int b1 = innerW * 21 / 100;
        int b2 = innerW * 19 / 100;
        int b3 = innerW * 18 / 100;
        int b4 = innerW * 18 / 100;
        int b5 = innerW - b1 - b2 - b3 - b4 - gap * 4;
        int bx = px + 8;

        sizeBtn = this.addRenderableWidget(Button.builder(Component.empty(), btn ->
                GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(C2SMorphActionPacket.Action.CYCLE_SIZE))
        ).bounds(bx, by, b1, 18).build());
        bx += b1 + gap;

        blocksBtn = this.addRenderableWidget(Button.builder(Component.empty(), btn ->
                GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(C2SMorphActionPacket.Action.TOGGLE_BREAK_BLOCKS))
        ).bounds(bx, by, b2, 18).build());
        bx += b2 + gap;

        this.addRenderableWidget(Button.builder(
                Component.literal("§b" + Component.translatable("gui.gman_morph.kit").getString()), btn -> {
                    GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(C2SMorphActionPacket.Action.GIVE_KIT));
                    this.onClose();
                }).bounds(bx, by, b3, 18).build());
        bx += b3 + gap;

        this.addRenderableWidget(Button.builder(Component.translatable("gui.gman_morph.unmorph"), btn -> {
            GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(C2SMorphActionPacket.Action.SET_FORM, "human"));
            this.onClose();
        }).bounds(bx, by, b4, 18).build());
        bx += b4 + gap;

        morphBtn = this.addRenderableWidget(Button.builder(Component.empty(), btn -> applyMorph(selected))
                .bounds(bx, by, b5, 18).build());

        rebuildFiltered();
        updateBottomButtons();
    }

    private void rebuildFiltered() {
        filtered.clear();
        String q = searchBox != null ? searchBox.getValue().trim().toLowerCase(Locale.ROOT) : "";
        boolean searching = !q.isEmpty();

        List<CharacterDef> source = CharacterRegistry.available(false);
        for (CharacterDef d : source) {
            if (!searching) {
                if (activeTab == Tab.FAV && !GManClientState.isFavorite(d.id)) continue;
                if (activeTab.faction != null && d.faction != activeTab.faction) continue;
            } else {
                String ruName = d.displayName().getString().toLowerCase(Locale.ROOT);
                String idLow = d.id.toLowerCase(Locale.ROOT);
                String facLow = d.faction.displayName().getString().toLowerCase(Locale.ROOT);
                boolean fighter = d.isObliterator() && ("астро-истребитель".contains(q) || "astro fighter".contains(q));
                boolean bazookas = d.isBastion() && ("руки-базуки".contains(q) || "базука".contains(q) || "bazookas".contains(q));
                if (!fighter && !bazookas && !ruName.contains(q) && !idLow.contains(q) && !facLow.contains(q)) continue;
            }
            filtered.add(d);
        }

        if (!filtered.isEmpty() && !filtered.contains(selected)) {
            selected = filtered.get(0);
        }
        clampScroll();
    }

    private void ensureSelectedVisible() {
        int idx = filtered.indexOf(selected);
        if (idx < 0) return;
        int rowTop = idx * (ROW_H + ROW_GAP);
        int rowBot = rowTop + ROW_H;
        if (rowTop < scrollOffset) {
            scrollOffset = rowTop;
        } else if (rowBot > scrollOffset + listH - 4) {
            scrollOffset = rowBot - listH + 4;
        }
        clampScroll();
    }

    private int maxScroll() {
        int contentH = filtered.size() * (ROW_H + ROW_GAP);
        return Math.max(0, contentH - listH);
    }

    private void clampScroll() {
        scrollOffset = Math.max(0, Math.min(scrollOffset, maxScroll()));
    }

    private void applyMorph(CharacterDef d) {
        if (d == null) return;
        GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(C2SMorphActionPacket.Action.SET_FORM, d.id));
        this.onClose();
    }

    private void updatePoseBtn() {
        if (poseBtn != null) {
            poseBtn.setMessage(Component.literal(previewAttackPose
                    ? "§c" + Component.translatable("gui.gman_morph.pose_attack").getString()
                    : "§7" + Component.translatable("gui.gman_morph.pose_idle").getString()));
        }
    }

    private void updateBottomButtons() {
        if (minecraft == null || minecraft.player == null) return;
        MorphState st = MorphManager.get(minecraft.player);
        if (evoBtn != null) {
            evoBtn.setMessage(Component.literal(st.evolutionMode
                    ? "§a" + Component.translatable("gui.gman_morph.evo_on").getString()
                    : "§7" + Component.translatable("gui.gman_morph.evo_off").getString()));
        }
        sizeBtn.setMessage(Component.translatable("gui.gman_morph.size", st.sizeTier.displayName()));
        blocksBtn.setMessage(Component.translatable(st.breakBlocks ? "gui.gman_morph.blocks_on" : "gui.gman_morph.blocks_off"));
        if (selected != null && st.def() == selected) {
            morphBtn.setMessage(Component.literal("§a" + Component.translatable("gui.gman_morph.active").getString()));
        } else {
            morphBtn.setMessage(Component.literal("§e" + Component.translatable("gui.gman_morph.morph").getString()));
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (searchBox != null) searchBox.tick();
        if (!draggingPreview && selected != null && !fixedPreview(selected)) {
            spinYaw = (spinYaw + 1.1f) % 360.0f;
        }
        updateBottomButtons();
    }

    private static boolean fixedPreview(CharacterDef def) {
        return def.isBastion() || def.isWatchman() || def.id.equals("canyon_reaper") || def.isObliterator();
    }

    private String roleBadge(CharacterDef def) {
        if (def.id.contains("mothership") || def.id.contains("titan_astro_duchess")) {
            return Component.translatable("badge.gman_morph.boss").getString();
        }
        String key = switch (def.scaleClass) {
            case COLOSSAL -> "badge.gman_morph.colossal";
            case TITAN -> "badge.gman_morph.titan";
            case LARGE_UNIT -> "badge.gman_morph.large";
            case AGENT -> "badge.gman_morph.agent";
        };
        return Component.translatable(key).getString();
    }

    @Override
    public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(gg);

        // Main frame
        gg.fill(px, py, px + pw, py + ph, PANEL_BG);
        gg.renderOutline(px, py, pw, ph, GOLD);

        // Title + active filter count (clamped cleanly left of header pills!)
        String searchingCount = " (" + filtered.size() + "/" + CharacterRegistry.available(false).size() + ")";
        String titleStr = this.title.getString() + searchingCount;
        int maxTitleW = pw - 196;
        if (this.font.width(titleStr) > maxTitleW) {
            titleStr = this.font.plainSubstrByWidth(titleStr, maxTitleW);
        }
        gg.drawString(this.font, titleStr, px + 10, py + 6, 0xFFFFE57F, true);

        // Faction tabs
        Tab[] tabs = Tab.values();
        boolean searching = searchBox != null && !searchBox.getValue().trim().isEmpty();
        for (int i = 0; i < tabs.length; i++) {
            Tab t = tabs[i];
            int x = tabX[i], w = tabW[i];
            boolean sel = (t == activeTab) && !searching;
            boolean hov = mouseX >= x && mouseX <= x + w && mouseY >= tabY && mouseY <= tabY + tabH;
            gg.fill(x, tabY, x + w, tabY + tabH, sel ? 0xEE2B3144 : (hov ? 0xCC1E2434 : 0xAA131722));
            gg.renderOutline(x, tabY, w, tabH, sel ? t.color : 0xFF3E4455);
            String label = Component.translatable(t.labelKey).getString();
            if (t == Tab.FAV) {
                int fc = GManClientState.getFavorites().size();
                if (fc > 0) label = "★" + fc;
            }
            if (this.font.width(label) > w - 3) {
                label = this.font.plainSubstrByWidth(label, w - 3);
            }
            gg.drawCenteredString(this.font, label, x + w / 2, tabY + 4, sel ? t.color : 0xFFD0D6E4);
        }

        // Scrollable character list box
        gg.fill(listX, listY, listX + listW, listY + listH, 0xAA11151E);
        gg.renderOutline(listX, listY, listW, listH, 0xFF3A4154);

        CharacterDef equipped = (minecraft != null && minecraft.player != null)
                ? MorphManager.get(minecraft.player).def() : CharacterRegistry.HUMAN;

        gg.enableScissor(listX + 1, listY + 1, listX + listW - 1, listY + listH - 1);
        if (filtered.isEmpty()) {
            String emptyMsg = activeTab == Tab.FAV
                    ? Component.translatable("gui.gman_morph.empty_fav").getString()
                    : Component.translatable("gui.gman_morph.not_found").getString();
            gg.drawWordWrap(this.font, Component.literal(emptyMsg), listX + 6, listY + 10, listW - 12, 0xFF9AA3B5);
        } else {
            int starW = 18;
            for (int i = 0; i < filtered.size(); i++) {
                int ry = listY + 2 + i * (ROW_H + ROW_GAP) - scrollOffset;
                if (ry + ROW_H < listY || ry > listY + listH) continue;
                CharacterDef d = filtered.get(i);
                int rx = listX + 2;
                int rw = listW - 8;
                boolean isSel = (d == selected);
                boolean isEq = (d == equipped);
                boolean hov = mouseX >= rx && mouseX <= rx + rw && mouseY >= Math.max(ry, listY) && mouseY <= Math.min(ry + ROW_H, listY + listH);
                boolean hovStar = hov && mouseX >= rx + rw - starW;

                gg.fill(rx, ry, rx + rw, ry + ROW_H, isSel ? 0xDD2A334A : (hov ? 0xBB1E2536 : 0x99161B26));
                if (hovStar) {
                    gg.fill(rx + rw - starW, ry + 1, rx + rw - 1, ry + ROW_H - 1, 0x55FFD93D);
                }
                if (isSel) {
                    gg.renderOutline(rx, ry, rw, ROW_H, GOLD);
                } else if (isEq) {
                    gg.renderOutline(rx, ry, rw, ROW_H, 0xFF44FF88);
                }
                gg.fill(rx + 2, ry + 3, rx + 5, ry + ROW_H - 3, 0xFF000000 | d.accentColor);

                String name = d.displayName().getString();
                int maxNameW = rw - starW - 10;
                if (this.font.width(name) > maxNameW) {
                    name = this.font.plainSubstrByWidth(name, maxNameW - 6) + "..";
                }
                gg.drawString(this.font, name, rx + 8, ry + 5, isSel ? 0xFFFFF0A0 : 0xFFE6ECF8, false);

                boolean fav = GManClientState.isFavorite(d.id);
                gg.drawCenteredString(this.font, fav ? "★" : "☆", rx + rw - starW / 2, ry + 5, fav ? 0xFFFFD93D : 0xFF6A7285);
            }
        }
        gg.disableScissor();

        // Scrollbar
        int maxS = maxScroll();
        if (maxS > 0) {
            int sbX = listX + listW - 4;
            int thumbH = Math.max(18, listH * listH / (listH + maxS));
            int thumbY = listY + 1 + (int) ((listH - 2 - thumbH) * ((float) scrollOffset / maxS));
            gg.fill(sbX, listY + 1, sbX + 3, listY + listH - 1, 0x55222836);
            gg.fill(sbX, thumbY, sbX + 3, thumbY + thumbH, 0xCCF5B727);
        }

        // Right pane: 3D preview box
        gg.fill(prevX, prevY, prevX + prevW, prevY + prevH, CARD_BG);
        gg.renderOutline(prevX, prevY, prevW, prevH,
                (selected != null && selected.isMorphed()) ? (0xFF000000 | selected.accentColor) : 0xFF666B75);

        if (selected != null && selected.isMorphed()) {
            render3DPreview(gg, selected, partialTick);
            String dragHint = Component.translatable("gui.gman_morph.drag_hint").getString();
            int dragW = this.font.width(dragHint);
            gg.drawString(this.font, dragHint, prevX + prevW - dragW - 4, prevY + prevH - 10, 0x88FFFFFF, false);

            // Next Evolution indicator at bottom-left inside preview card (clamped cleanly left of drag hint!)
            CharacterDef nextEvo = EvolutionManager.nextEvolution(selected);
            if (nextEvo != null) {
                String evoTxt = Component.translatable("gui.gman_morph.evo_next", nextEvo.shortName().getString()).getString();
                int maxEvoW = prevW - dragW - 14;
                if (maxEvoW > 24) {
                    if (this.font.width(evoTxt) > maxEvoW) {
                        evoTxt = this.font.plainSubstrByWidth(evoTxt, maxEvoW - 6) + "..";
                    }
                    gg.drawString(this.font, evoTxt, prevX + 4, prevY + prevH - 10, 0xFF33EEFF, true);
                }
            }

            // Role badge top-left inside preview card
            gg.drawString(this.font, roleBadge(selected), prevX + 4, prevY + 4, 0xFFFFFFFF, true);

            // Info & 4 skills below preview with [Зажми] / [Клик] tags
            int infoY = prevY + prevH + 4;
            String titleName = selected.displayName().getString();
            if (this.font.width(titleName) > prevW - 4) {
                titleName = this.font.plainSubstrByWidth(titleName, prevW - 10) + "..";
            }
            gg.drawString(this.font, titleName, prevX + 2, infoY, 0xFFFFE57F, true);
            infoY += 10;

            Component fly = Component.translatable(selected.canFly ? "gui.gman_morph.fly_yes" : "gui.gman_morph.fly_no");
            gg.drawString(this.font, Component.translatable(selected.isWatchman() ? "gui.gman_morph.infected_stats" : "gui.gman_morph.stats",
                    (int) selected.maxHealth, (int) selected.armor, fly), prevX + 2, infoY, 0xFFB8E2FF, false);
            infoY += 11;

            for (int i = 0; i < 4; i++) {
                SkillSpec sk = selected.skill(i);
                if (sk == null) continue;
                String tag = Component.translatable(sk.hold ? "gui.gman_morph.hold_tag" : "gui.gman_morph.tap_tag").getString();
                int tagW = this.font.width(tag);
                int tagColor = sk.hold ? 0xFFFFB84D : 0xFF55DDFF;
                gg.drawString(this.font, tag, prevX + prevW - tagW - 2, infoY, tagColor, false);

                String line = "[" + (i + 1) + "] " + sk.displayName().getString();
                int maxLineW = prevW - tagW - 10;
                if (this.font.width(line) > maxLineW) {
                    line = this.font.plainSubstrByWidth(line, Math.max(20, maxLineW - 6)) + "..";
                }
                gg.drawString(this.font, line, prevX + 2, infoY, 0xFF000000 | sk.colorRgb, false);
                infoY += 10;
            }
        }

        super.render(gg, mouseX, mouseY, partialTick);
    }

    private void render3DPreview(GuiGraphics gg, CharacterDef def, float partialTick) {
        if (minecraft == null) return;
        if (lastPreview != def) {
            lastPreview = def;
            if (fixedPreview(def)) spinYaw = 168.0f;
        }
        GManMorphRenderer renderer = GManClientState.getRenderer(def);
        GManMorphAnimatable anim = GManClientState.getPreviewAnimatable(def);
        anim.updateFrom(null, false, def.canFly, !def.canFly, 0, 0, true);
        anim.attacking = previewAttackPose;

        gg.enableScissor(prevX + 1, prevY + 1, prevX + prevW - 1, prevY + prevH - 1);
        PoseStack pose = gg.pose();
        pose.pushPose();
        try {
            float centerX = prevX + prevW * 0.5f;
            float baseY = prevY + prevH * 0.88f;
            float targetPx = prevH * 0.72f;
            if (def.isObliterator()) {
                // Leave room for both wingtips at every angle when dragging the preview.
                float diameter = (float) Math.hypot(Obliterator.SPAN_RATIO, Obliterator.DEPTH_RATIO);
                targetPx = Math.min(prevH * 0.62f, prevW * 0.93f / diameter);
                baseY = prevY + (prevH + targetPx) * 0.5f;
            }
            float scale = targetPx / def.rawHeight;

            pose.translate(centerX, baseY, 200.0f);
            pose.scale(targetPx, targetPx, -targetPx);
            pose.mulPose(Axis.ZP.rotationDegrees(180.0f));
            pose.mulPose(Axis.XP.rotationDegrees(-10.0f));
            pose.scale(scale / targetPx, scale / targetPx, scale / targetPx);

            Lighting.setupForEntityInInventory();
            MultiBufferSource.BufferSource buf = Minecraft.getInstance().renderBuffers().bufferSource();
            renderer.renderForPlayer(pose, anim, buf, spinYaw, partialTick, LightTexture.FULL_BRIGHT, 1.0f);
            buf.endBatch();
            Lighting.setupFor3DItems();
        } finally {
            pose.popPose();
            gg.disableScissor();
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        boolean typing = searchBox != null && searchBox.isFocused();
        if (!typing && keyCode == GManKeybinds.MENU.getKey().getValue()) {
            this.onClose();
            return true;
        }
        if (!filtered.isEmpty() && (keyCode == GLFW.GLFW_KEY_DOWN || keyCode == GLFW.GLFW_KEY_UP)) {
            int idx = Math.max(0, filtered.indexOf(selected));
            if (keyCode == GLFW.GLFW_KEY_DOWN) idx = Math.min(filtered.size() - 1, idx + 1);
            else idx = Math.max(0, idx - 1);
            selected = filtered.get(idx);
            ensureSelectedVisible();
            updateBottomButtons();
            if (minecraft != null) {
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.1f));
            }
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            if (selected != null) {
                applyMorph(selected);
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            Tab[] tabs = Tab.values();
            for (int i = 0; i < tabs.length; i++) {
                if (mouseX >= tabX[i] && mouseX <= tabX[i] + tabW[i] && mouseY >= tabY && mouseY <= tabY + tabH) {
                    activeTab = tabs[i];
                    if (searchBox != null && !searchBox.getValue().isEmpty()) {
                        searchBox.setValue("");
                    }
                    scrollOffset = 0;
                    rebuildFiltered();
                    if (minecraft != null) {
                        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
                    }
                    return true;
                }
            }

            if (mouseX >= listX && mouseX <= listX + listW && mouseY >= listY && mouseY <= listY + listH) {
                int relY = (int) mouseY - listY - 2 + scrollOffset;
                int idx = relY / (ROW_H + ROW_GAP);
                if (idx >= 0 && idx < filtered.size()) {
                    CharacterDef clicked = filtered.get(idx);
                    int starW = 18;
                    int rw = listW - 8;
                    int starX = listX + 2 + rw - starW;
                    if (mouseX >= starX) {
                        GManClientState.toggleFavorite(clicked.id);
                        if (activeTab == Tab.FAV) rebuildFiltered();
                        if (minecraft != null) {
                            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.25f));
                        }
                        return true;
                    }
                    long now = System.currentTimeMillis();
                    if (clicked == selected && clicked.id.equals(lastClickId) && (now - lastClickMs) < 420) {
                        applyMorph(clicked);
                        return true;
                    }
                    selected = clicked;
                    lastClickId = clicked.id;
                    lastClickMs = now;
                    updateBottomButtons();
                    if (minecraft != null) {
                        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.05f));
                    }
                    return true;
                }
            }

            if (mouseX >= prevX && mouseX <= prevX + prevW && mouseY >= prevY && mouseY <= prevY + prevH) {
                draggingPreview = true;
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (mouseX >= listX && mouseX <= listX + listW && mouseY >= listY && mouseY <= listY + listH) {
            scrollOffset -= (int) (delta * (ROW_H + ROW_GAP) * 2);
            clampScroll();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        draggingPreview = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingPreview) {
            spinYaw = (spinYaw - (float) dragX * 1.6f) % 360.0f;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
