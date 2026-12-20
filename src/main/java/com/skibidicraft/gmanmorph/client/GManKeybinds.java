package com.skibidicraft.gmanmorph.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

public final class GManKeybinds {
    public static final String CATEGORY = "key.categories.gman_morph";

    // ONLY 2 ergonomic keys bound by default! Everything else works via Hotbar 1-4 + RMB, Empty Hand RMB/LMB, Shift+Scroll, and Radial Wheel!
    public static final KeyMapping MENU = create("key.gman_morph.menu", GLFW.GLFW_KEY_G);
    public static final KeyMapping WHEEL = create("key.gman_morph.wheel", GLFW.GLFW_KEY_LEFT_ALT);

    // Optional unbound keys for power users who want custom bindings in Controls
    public static final KeyMapping SIZE = createUnbound("key.gman_morph.size");
    public static final KeyMapping SKILL_1 = createUnbound("key.gman_morph.skill_1");
    public static final KeyMapping SKILL_2 = createUnbound("key.gman_morph.skill_2");
    public static final KeyMapping SKILL_3 = createUnbound("key.gman_morph.skill_3");
    public static final KeyMapping SKILL_4 = createUnbound("key.gman_morph.skill_4");
    public static final KeyMapping NEXT_FORM = createUnbound("key.gman_morph.next_form");
    public static final KeyMapping PREV_FORM = createUnbound("key.gman_morph.prev_form");

    private GManKeybinds() {}

    private static KeyMapping create(String name, int key) {
        return new KeyMapping(name, KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, key, CATEGORY);
    }

    private static KeyMapping createUnbound(String name) {
        return new KeyMapping(name, KeyConflictContext.IN_GAME, InputConstants.UNKNOWN, CATEGORY);
    }

    public static void register(RegisterKeyMappingsEvent event) {
        event.register(MENU);
        event.register(WHEEL);
        event.register(SIZE);
        event.register(SKILL_1);
        event.register(SKILL_2);
        event.register(SKILL_3);
        event.register(SKILL_4);
        event.register(NEXT_FORM);
        event.register(PREV_FORM);
    }
}
