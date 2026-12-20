package com.skibidicraft.gmanmorph.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import com.skibidicraft.gmanmorph.client.GManKeybinds;
import com.skibidicraft.gmanmorph.morph.*;
import com.skibidicraft.gmanmorph.network.C2SAbilityPacket;
import com.skibidicraft.gmanmorph.network.C2SMorphActionPacket;
import com.skibidicraft.gmanmorph.network.GManNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.lwjgl.glfw.GLFW;

public class RadialWheelScreen extends Screen {
    private static final int BG_CARD = 0xE0111520;
    private static final int BG_HOVER = 0xF2263048;
    private static final int GOLD = 0xFFF5B727;

    private final boolean openedByHold;
    private boolean holdConfirmed = false;
    private boolean tapMode = false;
    private int openTicks = 0;
    private int hoveredSlot = -1;
    private boolean hoveredCenter = false;

    private int cx, cy;
    private int cardW, cardH;
    private final int[] slotX = new int[4];
    private final int[] slotY = new int[4];
    private int centerX, centerY, centerW, centerH;

    private Button sizeBtn;
    private Button blocksBtn;
    private Button modeBtn;

    public RadialWheelScreen(boolean openedByHold) {
        super(Component.translatable("gui.gman_morph.wheel_title"));
        this.openedByHold = openedByHold;
        this.tapMode = !openedByHold;
    }

    @Override
    protected void init() {
        cx = this.width / 2;
        cy = this.height / 2 - 12;
        cardW = Math.min(156, Math.max(114, this.width / 4));
        cardH = 34;

        centerW = 92;
        centerH = 32;
        centerX = cx - centerW / 2;
        centerY = cy - centerH / 2;

        // 0 = Top, 1 = Right, 2 = Bottom, 3 = Left
        slotX[0] = cx - cardW / 2;
        slotY[0] = cy - centerH / 2 - cardH - 12;

        slotX[1] = cx + centerW / 2 + 12;
        slotY[1] = cy - cardH / 2;

        slotX[2] = cx - cardW / 2;
        slotY[2] = cy + centerH / 2 + 12;

        slotX[3] = cx - centerW / 2 - cardW - 12;
        slotY[3] = cy - cardH / 2;

        MorphState st = (minecraft != null && minecraft.player != null) ? MorphManager.get(minecraft.player) : null;
        boolean hasMode = st != null && st.isMorphed() && st.def().hasModeSwitch();

        int by = Math.min(this.height - 26, slotY[2] + cardH + 14);
        int gap = 4;
        int btnW = hasMode ? Math.min(96, (this.width - 28) / 4) : Math.min(108, (this.width - 24) / 3);
        int count = hasMode ? 4 : 3;
        int totalW = btnW * count + gap * (count - 1);
        int bx = cx - totalW / 2;

        sizeBtn = this.addRenderableWidget(Button.builder(Component.empty(), b ->
                GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(C2SMorphActionPacket.Action.CYCLE_SIZE))
        ).bounds(bx, by, btnW, 18).build());
        bx += btnW + gap;

        blocksBtn = this.addRenderableWidget(Button.builder(Component.empty(), b ->
                GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(C2SMorphActionPacket.Action.TOGGLE_BREAK_BLOCKS))
        ).bounds(bx, by, btnW, 18).build());
        bx += btnW + gap;

        if (hasMode) {
            modeBtn = this.addRenderableWidget(Button.builder(Component.empty(), b ->
                    GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(C2SMorphActionPacket.Action.CYCLE_MODE))
            ).bounds(bx, by, btnW, 18).build());
            bx += btnW + gap;
        } else {
            modeBtn = null;
        }

        this.addRenderableWidget(Button.builder(Component.translatable("gui.gman_morph.unmorph"), b -> {
            GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(C2SMorphActionPacket.Action.SET_FORM, "human"));
            this.onClose();
        }).bounds(bx, by, btnW, 18).build());

        updatePillLabels();
    }

    private void updatePillLabels() {
        if (minecraft == null || minecraft.player == null) return;
        MorphState st = MorphManager.get(minecraft.player);
        if (sizeBtn != null) {
            sizeBtn.setMessage(Component.translatable("gui.gman_morph.size", st.sizeTier.displayName()));
        }
        if (blocksBtn != null) {
            blocksBtn.setMessage(Component.translatable(st.breakBlocks ? "gui.gman_morph.blocks_on" : "gui.gman_morph.blocks_off"));
        }
        if (modeBtn != null && st.isMorphed() && st.def().hasModeSwitch()) {
            String modeKey = st.def().isTvScreenMode()
                    ? switch (st.modeIndex % 3) {
                        case 1 -> "mode.gman_morph.tv_1";
                        case 2 -> "mode.gman_morph.tv_2";
                        default -> "mode.gman_morph.tv_0";
                    }
                    : switch (st.activeOrbType()) {
                        case GREEN -> "mode.gman_morph.orb_green";
                        case PURPLE -> "mode.gman_morph.orb_purple";
                        default -> "mode.gman_morph.orb_yellow";
                    };
            modeBtn.setMessage(Component.translatable("gui.gman_morph.mode_btn", Component.translatable(modeKey)));
        }
    }

    @Override
    public void tick() {
        super.tick();
        openTicks++;
        updatePillLabels();

        if (minecraft == null || minecraft.player == null) {
            this.onClose();
            return;
        }
        MorphState st = MorphManager.get(minecraft.player);
        if (!st.isMorphed()) {
            this.onClose();
            return;
        }

        // Fixed tap-vs-hold detection:
        // - If player releases Alt BEFORE tick 6 -> quick tap! Switch to tapMode (stays open for clicking/1-4).
        // - If player is STILL holding Alt at tick 6 -> holdConfirmed = true; releasing triggers hovered sector!
        if (openedByHold && !tapMode) {
            long win = minecraft.getWindow().getWindow();
            int keyCode = GManKeybinds.WHEEL.getKey().getValue();
            boolean altDown = keyCode != InputConstants.UNKNOWN.getValue()
                    && GLFW.glfwGetKey(win, keyCode) == GLFW.GLFW_PRESS;
            if (!holdConfirmed) {
                if (!altDown) {
                    tapMode = true;
                } else if (openTicks >= 6) {
                    holdConfirmed = true;
                }
            } else if (!altDown) {
                if (hoveredSlot >= 0) {
                    activateSlot(hoveredSlot);
                } else if (hoveredCenter) {
                    minecraft.setScreen(new GManMorphScreen());
                } else {
                    this.onClose();
                }
            }
        }
    }

    private void activateSlot(int slot) {
        if (minecraft == null || minecraft.player == null) return;
        MorphState st = MorphManager.get(minecraft.player);
        if (!st.isMorphed()) return;
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.15f));
        GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(C2SMorphActionPacket.Action.SET_ACTIVE_SLOT, String.valueOf(slot)));
        // Triggers instant skill OR crisp 1-second timed burst for hold skills (never sticks!)
        GManNetwork.CHANNEL.sendToServer(new C2SAbilityPacket(C2SAbilityPacket.Kind.USE_SLOT, slot));
        this.onClose();
    }

    @Override
    public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        if (minecraft == null || minecraft.player == null) return;
        MorphState st = MorphManager.get(minecraft.player);
        CharacterDef def = st.def();

        gg.fill(0, 0, this.width, this.height, 0x6E060810);

        // Header + dynamic subtitle depending on hold vs tap mode
        gg.drawCenteredString(this.font, def.displayName(), cx, Math.max(8, slotY[0] - 26), 0xFFFFE57F);
        Component subtitle = Component.translatable(holdConfirmed ? "gui.gman_morph.wheel_hold" : "gui.gman_morph.wheel_tap");
        gg.drawCenteredString(this.font, subtitle, cx, Math.max(19, slotY[0] - 14), 0xFFBFD4EE);

        // Radial connector bars linking center button to the 4 skill cards
        int connCol = (0x88 << 24) | (def.accentColor & 0x00FFFFFF);
        gg.fill(cx - 2, slotY[0] + cardH, cx + 2, centerY, connCol);            // top
        gg.fill(cx - 2, centerY + centerH, cx + 2, slotY[2], connCol);          // bottom
        gg.fill(centerX + centerW, cy - 2, slotX[1], cy + 2, connCol);          // right
        gg.fill(slotX[3] + cardW, cy - 2, centerX, cy + 2, connCol);            // left

        // Detect hover
        hoveredSlot = -1;
        hoveredCenter = mouseX >= centerX && mouseX <= centerX + centerW && mouseY >= centerY && mouseY <= centerY + centerH;
        for (int i = 0; i < 4; i++) {
            if (mouseX >= slotX[i] && mouseX <= slotX[i] + cardW && mouseY >= slotY[i] && mouseY <= slotY[i] + cardH) {
                hoveredSlot = i;
            }
        }

        // Draw 4 skill cards
        for (int i = 0; i < 4; i++) {
            SkillSpec sk = def.skill(i);
            if (sk == null) continue;
            int x = slotX[i];
            int y = slotY[i];
            boolean hov = (hoveredSlot == i);
            boolean active = (st.activeSlot == i);
            int cd = st.slotCooldown[i];
            int accent = 0xFF000000 | sk.colorRgb;

            gg.fill(x, y, x + cardW, y + cardH, hov ? BG_HOVER : BG_CARD);
            gg.fill(x, y, x + 4, y + cardH, accent);
            int border = hov ? 0xFFFFFFFF : (active ? GOLD : accent);
            gg.renderOutline(x, y, cardW, cardH, border);

            String tagKey = sk.hold ? "gui.gman_morph.hold_tag" : "gui.gman_morph.tap_tag";
            String header = "[" + (i + 1) + "] " + Component.translatable(tagKey).getString();
            gg.drawString(this.font, header, x + 8, y + 5, hov ? 0xFFFFFFFF : accent, true);

            if (cd > 0) {
                String num = String.format(java.util.Locale.ROOT, "%.1f", cd / 20.0f);
                String sec = Component.translatable("hud.gman_morph.sec_dec", num).getString();
                gg.drawString(this.font, sec, x + cardW - this.font.width(sec) - 6, y + 5, 0xFFFF6666, false);
            }

            String name = sk.displayName().getString();
            int maxW = cardW - 14;
            if (this.font.width(name) > maxW) {
                name = this.font.plainSubstrByWidth(name, maxW - 6) + "...";
            }
            gg.drawString(this.font, name, x + 8, y + 19, 0xFFF0F4FF, false);
        }

        // Center button: Open Characters (G)
        gg.fill(centerX, centerY, centerX + centerW, centerY + centerH, hoveredCenter ? 0xF02B354D : 0xE0151924);
        gg.renderOutline(centerX, centerY, centerW, centerH, hoveredCenter ? 0xFFFFFFFF : GOLD);
        gg.drawCenteredString(this.font, Component.translatable("gui.gman_morph.wheel_menu"),
                cx, centerY + 12, hoveredCenter ? 0xFFFFFFFF : 0xFFFFE57F);

        super.render(gg, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 || button == 1) {
            for (int i = 0; i < 4; i++) {
                if (mouseX >= slotX[i] && mouseX <= slotX[i] + cardW && mouseY >= slotY[i] && mouseY <= slotY[i] + cardH) {
                    activateSlot(i);
                    return true;
                }
            }
            if (mouseX >= centerX && mouseX <= centerX + centerW && mouseY >= centerY && mouseY <= centerY + centerH) {
                if (minecraft != null) {
                    minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
                    minecraft.setScreen(new GManMorphScreen());
                }
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_1) { activateSlot(0); return true; }
        if (keyCode == GLFW.GLFW_KEY_2) { activateSlot(1); return true; }
        if (keyCode == GLFW.GLFW_KEY_3) { activateSlot(2); return true; }
        if (keyCode == GLFW.GLFW_KEY_4) { activateSlot(3); return true; }
        if (keyCode == GManKeybinds.MENU.getKey().getValue()) {
            if (minecraft != null) minecraft.setScreen(new GManMorphScreen());
            return true;
        }
        if (openTicks > 3 && keyCode == GManKeybinds.WHEEL.getKey().getValue()) {
            this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
