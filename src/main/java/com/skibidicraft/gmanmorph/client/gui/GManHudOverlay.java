package com.skibidicraft.gmanmorph.client.gui;

import com.skibidicraft.gmanmorph.item.SkillSlotItem;
import com.skibidicraft.gmanmorph.morph.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

public final class GManHudOverlay {
    private static final int GOLD = 0xFFF5B727;
    private static final int BG = 0xB80E1016;

    public static final IGuiOverlay HUD = (gui, gg, partialTick, screenW, screenH) -> {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.screen != null) return;
        MorphState state = MorphManager.get(mc.player);
        if (!state.isMorphed()) return;

        Font font = mc.font;
        CharacterDef def = state.def();

        int highlightedSlot = state.activeSlot;
        ItemStack held = mc.player.getMainHandItem();
        if (held.getItem() instanceof SkillSlotItem ssi) {
            highlightedSlot = ssi.getSlotIndex();
        }

        // Responsive safe-zone anchoring: NEVER overlap vanilla hotbar or offhand slot!
        int hotbarHalf = 91;
        int offhandW = 32;
        int leftClearance = (screenW / 2) - hotbarHalf - offhandW;
        int rightClearance = screenW - (screenW / 2 + hotbarHalf) - 10;

        CharacterDef nextEvo = state.evolutionMode ? EvolutionManager.nextEvolution(def) : null;
        int evoBarH = state.evolutionMode ? 13 : 0;

        int gap = 3;
        int tileW = (leftClearance >= 194 || rightClearance >= 194) ? 42 : 36;
        int tileH = 22;
        int totalW = tileW * 4 + gap * 3 + 8;
        int totalH = 58 + evoBarH;

        int x, y;
        if (totalW + 8 <= leftClearance) {
            x = 8;
            y = screenH - totalH - 6;
        } else if (totalW <= rightClearance) {
            x = screenW - totalW - 8;
            y = screenH - totalH - 6;
        } else {
            // Compact screen fallback: sit cleanly above vanilla hotbar/hearts
            x = 8;
            y = screenH - totalH - 52;
        }

        // Background card
        gg.fill(x, y, x + totalW, y + totalH, BG);
        gg.renderOutline(x, y, totalW, totalH, 0xFF000000 | def.accentColor);

        // Live Combat Status Pills strip cleanly right above the HUD card (never overflows!)
        drawStatusPills(gg, font, state, x, Math.max(3, y - 13), screenW - 8);

        // Top row: character name + size tag + optional mode dot
        String sizeTag = " [" + state.sizeTier.shortTag().getString() + "]";
        String title = def.displayName().getString();
        int maxTitleW = totalW - font.width(sizeTag) - (def.hasModeSwitch() ? 18 : 8);
        if (font.width(title) > maxTitleW) {
            title = font.plainSubstrByWidth(title, Math.max(20, maxTitleW - 6)) + "..";
        }
        gg.drawString(font, title + sizeTag, x + 4, y + 3, 0xFFFFE57F, true);

        if (def.hasModeSwitch()) {
            int dotColor = def.isTvScreenMode() ? state.activeTvScreenColor() : state.activeOrbType().rgb;
            int dotX = x + totalW - 11;
            int dotY = y + 4;
            gg.fill(dotX, dotY, dotX + 7, dotY + 7, 0xFF000000 | dotColor);
            gg.renderOutline(dotX, dotY, 7, 7, 0xFFFFFFFF);
        }

        // Second row: full name of currently selected/held skill + mode name
        SkillSpec activeSk = def.skill(highlightedSlot);
        String sub = activeSk != null ? ("[" + (highlightedSlot + 1) + "] " + activeSk.displayName().getString()) : "";
        if (def.hasModeSwitch()) {
            String modeStr = def.isTvScreenMode()
                    ? Component.translatable("screen.gman_morph." + (state.modeIndex % 3)).getString()
                    : state.activeOrbType().displayName().getString();
            sub = sub + " | " + modeStr;
        }
        int maxSubW = totalW - 8;
        if (font.width(sub) > maxSubW) {
            sub = font.plainSubstrByWidth(sub, maxSubW - 6) + "..";
        }
        gg.drawString(font, sub, x + 4, y + 13, 0xFFBFD4EE, false);

        // 4 numbered skill tiles with crisp 1-word semantic tags (no brutal truncation!)
        int ty = y + 23;
        int tx = x + 4;
        for (int i = 0; i < 4; i++) {
            SkillSpec sk = def.skill(i);
            if (sk == null) continue;
            boolean isSelected = (i == highlightedSlot);
            boolean isActive = (state.holdSlot == i)
                    || (i == 3 && (state.ultBeamTicks > 0 || state.rageTicks > 0))
                    || (sk.type == AbilityType.HOLO_SHIELD && state.shieldTicks > 0);
            String tag = semanticTag(sk.type);
            if (font.width(tag) > tileW - 3) {
                tag = font.plainSubstrByWidth(tag, tileW - 3);
            }
            drawTile(gg, font, tx, ty, tileW, tileH, "[" + (i + 1) + "]", tag,
                    state.slotCooldown[i], state.slotCooldownMax[i],
                    isActive, isSelected, 0xFF000000 | sk.colorRgb);
            tx += tileW + gap;
        }

        // Optional Evolution Core Energy bar (10px tall, text dead-center vertically!)
        if (state.evolutionMode) {
            int barX = x + 4;
            int barY = y + 47;
            int barW = totalW - 8;
            int barH = 10;
            gg.fill(barX, barY, barX + barW, barY + barH, 0xCC182030);
            int fillW = (int) (barW * (Math.min(100, Math.max(0, state.coreEnergy)) / 100.0f));
            if (fillW > 0) {
                gg.fill(barX, barY, barX + fillW, barY + barH, nextEvo != null ? 0xFF1CB8E8 : 0xFFE5B420);
            }
            gg.renderOutline(barX, barY, barW, barH, 0xFF687894);
            String evoLbl = nextEvo != null
                    ? Component.translatable("hud.gman_morph.core_evo", state.coreEnergy, nextEvo.shortName().getString()).getString()
                    : Component.translatable("hud.gman_morph.core_max").getString();
            if (font.width(evoLbl) > barW - 4) evoLbl = font.plainSubstrByWidth(evoLbl, barW - 4);
            gg.drawCenteredString(font, evoLbl, barX + barW / 2, barY + 1, 0xFFFFFFFF);
        }

        // Bottom ergonomic hint
        String hint = (tileW >= 42)
                ? Component.translatable("hud.gman_morph.hint").getString()
                : Component.translatable("hud.gman_morph.hint_compact").getString();
        if (font.width(hint) > totalW - 6) {
            hint = font.plainSubstrByWidth(hint, totalW - 6);
        }
        gg.drawString(font, hint, x + 4, y + totalH - 9, 0xFFB0B6C2, false);
    };

    private static String semanticTag(AbilityType type) {
        String key = switch (type) {
            case LASER_BEAM -> "tag.gman_morph.laser";
            case ACID_STREAM -> "tag.gman_morph.acid";
            case TV_SCREEN -> "tag.gman_morph.tv";
            case VACUUM_PULL -> "tag.gman_morph.vacuum";
            case ENERGY_ORB -> "tag.gman_morph.orb";
            case TRIPLE_ORB -> "tag.gman_morph.triple_orb";
            case EMP_CANNON -> "tag.gman_morph.emp";
            case ROCKET_VOLLEY -> "tag.gman_morph.rocket";
            case ENERGY_WHIP -> "tag.gman_morph.whip";
            case SONIC_WAVE -> "tag.gman_morph.sonic";
            case MELEE_SLAM -> "tag.gman_morph.slam";
            case BLADE_SLASH -> "tag.gman_morph.blade";
            case TELEPORT -> "tag.gman_morph.tp";
            case HOLO_SHIELD -> "tag.gman_morph.shield";
            case ASTRO_WARP -> "tag.gman_morph.warp";
            case RAM_DASH -> "tag.gman_morph.dash";
            case RAGE_BUFF -> "tag.gman_morph.rage";
            case HEAL_PULSE -> "tag.gman_morph.heal";
            case SUMMON_SQUAD -> "tag.gman_morph.summon";
            case CORE_GIGA_BEAM, ORBITAL_BEAM, ORB_BARRAGE, TITAN_SLAM, DUCHESS_WRATH -> "tag.gman_morph.ult";
        };
        return Component.translatable(key).getString();
    }

    private static void drawStatusPills(GuiGraphics gg, Font font, MorphState state, int startX, int pillY, int maxRightX) {
        int px = startX;
        int py = pillY;
        if (state.killStreak >= 2) {
            int col = state.killStreak >= 10 ? 0xFFFF3344 : (state.killStreak >= 5 ? 0xFFFFAA22 : 0xFFFFE555);
            px = drawPill(gg, font, px, py, Component.translatable("pill.gman_morph.combo", state.killStreak).getString(), col, maxRightX);
        }
        if (state.lassoTicks > 0) {
            px = drawPill(gg, font, px, py, Component.translatable("pill.gman_morph.lasso").getString(), 0xFFFF3355, maxRightX);
        }
        if (state.deflectTicks > 0) {
            px = drawPill(gg, font, px, py, Component.translatable("pill.gman_morph.deflect").getString(), 0xFFFFAA22, maxRightX);
        }
        if (state.shieldTicks > 0) {
            int sec = Math.max(1, (int) Math.ceil(state.shieldTicks / 20.0));
            px = drawPill(gg, font, px, py, Component.translatable("pill.gman_morph.shield", sec).getString(), 0xFF000000 | state.shieldColor, maxRightX);
        }
        if (state.tvDroneTicks > 0) {
            px = drawPill(gg, font, px, py, Component.translatable("pill.gman_morph.drone").getString(), 0xFFCC55FF, maxRightX);
        }
        if (state.rageTicks > 0) {
            drawPill(gg, font, px, py, Component.translatable("pill.gman_morph.rage").getString(), 0xFFFF6622, maxRightX);
        }
    }

    private static int drawPill(GuiGraphics gg, Font font, int x, int y, String text, int borderColor, int maxRightX) {
        int w = font.width(text) + 6;
        if (x + w > maxRightX) return x;
        gg.fill(x, y, x + w, y + 11, 0xD80D1119);
        gg.renderOutline(x, y, w, 11, borderColor);
        gg.drawString(font, text, x + 3, y + 2, borderColor, false);
        return x + w + 3;
    }

    private static void drawTile(GuiGraphics gg, Font font, int x, int y, int w, int h,
                                 String num, String label, int cd, int cdMax,
                                 boolean active, boolean selected, int accent) {
        gg.fill(x, y, x + w, y + h, active ? 0xCC3D2E05 : (selected ? 0xCC242D42 : 0xCC161A24));
        if (cd > 0 && cdMax > 0) {
            float frac = Math.min(1.0f, (float) cd / cdMax);
            int fillH = Math.max(1, (int) (h * frac));
            gg.fill(x, y + (h - fillH), x + w, y + h, 0x99000000);
        }
        int border = active ? 0xFFFFFFFF : (selected ? GOLD : (cd > 0 ? 0xFF4A4F5C : accent));
        gg.renderOutline(x, y, w, h, border);

        gg.drawCenteredString(font, num, x + w / 2, y + 2, selected ? 0xFFFFF088 : accent);
        if (cd > 0) {
            int secNum = (int) Math.ceil(cd / 20.0);
            String sec = Component.translatable("hud.gman_morph.sec_short", secNum).getString();
            gg.drawCenteredString(font, sec, x + w / 2, y + 12, 0xFFFF7777);
        } else {
            gg.drawCenteredString(font, label, x + w / 2, y + 12, 0xFFE6ECF8);
        }
    }

    private GManHudOverlay() {}
}
