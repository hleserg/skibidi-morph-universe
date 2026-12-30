package com.skibidicraft.gmanmorph.client.gui;

import com.skibidicraft.gmanmorph.GManMorphMod;
import com.skibidicraft.gmanmorph.item.Figures;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** A large, non-interactive preview. The slot still receives the normal click and scroll events. */
@Mod.EventBusSubscriber(modid = GManMorphMod.MOD_ID, value = Dist.CLIENT)
public final class FigureTooltip {
    private static final int WIDTH = 124;
    private static final int HEIGHT = 130;
    private static final int GOLD = 0xFFF5B727;
    private static final int LIGHT = 0xFFEAF2FF;

    private FigureTooltip() {}

    @SubscribeEvent
    public static void onTooltip(RenderTooltipEvent.Pre event) {
        ItemStack stack = event.getItemStack();
        if (!Figures.isFigure(stack)) return;
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.screen instanceof AbstractContainerScreen<?> screen) || screen.getSlotUnderMouse() == null) return;

        int width = event.getScreenWidth(), height = event.getScreenHeight();
        if (height < HEIGHT + 8 || width < 2 * (WIDTH + 24)) return;
        // Dock beside the inventory. On a narrow GUI, leave the entire hovered slot exposed.
        int right = screen.getGuiLeft() + screen.getXSize() + 6;
        int left = screen.getGuiLeft() - WIDTH - 6;
        int x = right + WIDTH <= width - 4 ? right : left;
        int y = screen.getGuiTop() + (screen.getYSize() - HEIGHT) / 2;
        if (x < 4 || (event.getX() >= x - 18 && event.getX() < x + WIDTH + 18)) {
            x = event.getX() < width / 2 ? event.getX() + 20 : event.getX() - WIDTH - 20;
            y = event.getY() - HEIGHT / 2;
        }
        y = Mth.clamp(y, 4, height - HEIGHT - 4);

        event.setCanceled(true);
        GuiGraphics gg = event.getGraphics();
        Font font = event.getFont();
        var type = Figures.typeOf(stack);
        Component name = stack.hasCustomHoverName() || type == null ? stack.getHoverName() : type.getDescription();
        gg.pose().pushPose();
        try {
            gg.pose().translate(x, y, 400);
            gg.fill(2, 2, WIDTH + 2, HEIGHT + 2, 0x80000000);
            gg.fill(0, 0, WIDTH, HEIGHT, 0xFF0D1017);
            gg.fillGradient(2, 2, WIDTH - 2, 86, 0xFF15202E, 0xFF33435B);
            gg.renderOutline(0, 0, WIDTH, HEIGHT, GOLD);

            gg.pose().pushPose();
            try {
                gg.pose().translate((WIDTH - 80) / 2, 4, 0);
                gg.pose().scale(5, 5, 1);
                gg.renderItem(stack, 0, 0);
            } finally {
                gg.pose().popPose();
            }

            var lines = font.split(name, WIDTH - 10);
            int top = lines.size() == 1 ? 94 : 89;
            for (int i = 0; i < Math.min(2, lines.size()); i++) {
                gg.drawCenteredString(font, lines.get(i), WIDTH / 2, top + i * 10, LIGHT);
            }
            gg.fill(6, 110, WIDTH - 6, 111, 0xFF35465B);
            drawControls(gg, font, mc.options.keyDrop);
        } finally {
            gg.pose().popPose();
        }
    }

    private static void drawControls(GuiGraphics gg, Font font, KeyMapping drop) {
        String key = drop.getTranslatedKeyMessage().getString();
        if (drop.isDefault() && "Й".equalsIgnoreCase(key)) key = "Q/Й";
        Component action = Component.translatable("gui.gman_morph.figure_throw");
        int keyWidth = drop.isUnbound() || font.width(key) > 36 ? 0 : font.width(key) + 8;
        int x = (WIDTH - font.width(action) - 16 - (keyWidth == 0 ? 0 : keyWidth + 5)) / 2;
        if (keyWidth > 0) {
            gg.renderOutline(x, 114, keyWidth, 13, LIGHT);
            gg.drawCenteredString(font, key, x + keyWidth / 2, 117, LIGHT);
            x += keyWidth + 5;
        }

        // Highlight the right mouse button without requiring the player to read its name.
        gg.fill(x + 1, 114, x + 9, 127, LIGHT);
        gg.fill(x, 115, x + 10, 126, LIGHT);
        gg.fill(x + 1, 115, x + 9, 126, 0xFF344358);
        gg.fill(x + 5, 115, x + 9, 120, GOLD);
        gg.fill(x + 4, 116, x + 5, 119, 0xFF0D1017);
        gg.drawString(font, action, x + 16, 117, GOLD, false);
    }
}
