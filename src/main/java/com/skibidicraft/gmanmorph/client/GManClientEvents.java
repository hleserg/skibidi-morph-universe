package com.skibidicraft.gmanmorph.client;

import com.skibidicraft.gmanmorph.block.AlphaTvBlock;
import com.skibidicraft.gmanmorph.block.CityPortalBlock;
import com.skibidicraft.gmanmorph.block.CommandTerminalBlock;
import com.skibidicraft.gmanmorph.block.NukeConsoleBlock;
import com.skibidicraft.gmanmorph.client.gui.GManMorphScreen;
import com.skibidicraft.gmanmorph.client.gui.RadialWheelScreen;
import com.skibidicraft.gmanmorph.client.render.FirstPersonMorphRenderer;
import com.skibidicraft.gmanmorph.client.render.GManBeamAndShieldRenderer;
import com.skibidicraft.gmanmorph.client.render.GManMorphAnimatable;
import com.skibidicraft.gmanmorph.client.render.GManMorphRenderer;
import com.skibidicraft.gmanmorph.client.render.GManVisualEffects;
import com.skibidicraft.gmanmorph.item.SkillSlotItem;
import com.skibidicraft.gmanmorph.registry.ModItems;
import com.mojang.math.Axis;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemDisplayContext;
import com.skibidicraft.gmanmorph.morph.*;
import com.skibidicraft.gmanmorph.network.C2SAbilityPacket;
import com.skibidicraft.gmanmorph.network.C2SDirectorActionPacket;
import com.skibidicraft.gmanmorph.network.C2SMorphActionPacket;
import com.skibidicraft.gmanmorph.network.GManNetwork;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class GManClientEvents {
    private boolean setupKeyHeld;

    @SubscribeEvent
    public void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        MorphState state = MorphManager.get(player);
        if (!state.isMorphed()) return;

        CharacterDef def = state.def();
        if (!def.isAvailable()) return;

        event.setCanceled(true);
        float pt = event.getPartialTick();
        float headYaw = Mth.rotLerp(pt, player.yHeadRotO, player.yHeadRot);
        // Fixed guns turn with the pilot even while strafing.
        float bodyYaw = (def.isObliterator() || def.isBastion()) ? headYaw : Mth.rotLerp(pt, player.yBodyRotO, player.yBodyRot);
        float netHeadYaw = Mth.wrapDegrees(headYaw - bodyYaw);
        float headPitch = Mth.lerp(pt, player.xRotO, player.getXRot());
        boolean moving = player.getDeltaMovement().horizontalDistanceSqr() > 0.002;
        boolean flying = player.getAbilities().flying || !player.onGround();

        GManMorphAnimatable anim = GManClientState.getAnimatable(player.getUUID(), def);
        anim.updateFrom(state, moving, flying, player.onGround(), netHeadYaw, headPitch, false);

        float scale = GManClientState.isRenderingInventory()
                ? (1.85f / def.rawHeight)
                : def.renderScale(state.sizeTier);

        GManMorphRenderer renderer = GManClientState.getRenderer(def);
        renderer.renderForPlayer(event.getPoseStack(), anim, event.getMultiBufferSource(), bodyYaw, pt, event.getPackedLight(), scale);
        // A morph replaces the vanilla player render, including its head equipment layer.
        ItemStack crown = player.getItemBySlot(EquipmentSlot.HEAD);
        if (crown.is(ModItems.ROYAL_CROWN.get())) {
            var pose = event.getPoseStack();
            float height = def.rawHeight * scale;
            float width = height * 0.38f;
            pose.pushPose();
            pose.translate(0, height, 0);
            pose.mulPose(Axis.YP.rotationDegrees(-headYaw));
            pose.scale(width, width, width);
            Minecraft.getInstance().getItemRenderer().renderStatic(crown, ItemDisplayContext.NONE,
                    event.getPackedLight(), 0, pose, event.getMultiBufferSource(), player.level(), player.getId());
            pose.popPose();
        }
    }

    @SubscribeEvent
    public void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        MorphState state = MorphManager.get(mc.player);
        boolean isSkillOrEmpty = event.getItemStack().isEmpty() || event.getItemStack().getItem() instanceof SkillSlotItem;
        if (state.isMorphed() && isSkillOrEmpty && event.getHand() == InteractionHand.MAIN_HAND) {
            event.setCanceled(true);
            FirstPersonMorphRenderer.render(event.getPoseStack(), event.getMultiBufferSource(), event.getPartialTick(), state);
        } else if (state.isMorphed() && event.getItemStack().isEmpty()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        ScreenShakeManager.applyToCamera(event, (float) event.getPartialTick());
    }

    @SubscribeEvent
    public void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            GManBeamAndShieldRenderer.render(event.getPoseStack(), event.getPartialTick(), event.getCamera());
        }
    }

    @SubscribeEvent
    public void onMouseScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) return;
        if (!mc.player.isShiftKeyDown()) return;
        MorphState state = MorphManager.get(mc.player);
        if (!state.isMorphed()) return;

        double delta = event.getScrollDelta();
        if (delta == 0) return;

        int next = (state.activeSlot + (delta > 0 ? 3 : 1)) % 4;
        state.activeSlot = next;
        GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(C2SMorphActionPacket.Action.SET_ACTIVE_SLOT, String.valueOf(next)));
        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.2f));
        event.setCanceled(true);
    }

    private static boolean isInteractiveBlock(Minecraft mc, BlockHitResult bhr) {
        if (mc.level == null) return false;
        if (mc.level.getBlockEntity(bhr.getBlockPos()) != null) return true;
        BlockState bs = mc.level.getBlockState(bhr.getBlockPos());
        Block b = bs.getBlock();
        return b instanceof CommandTerminalBlock || b instanceof CityPortalBlock || b instanceof AlphaTvBlock
                || b instanceof NukeConsoleBlock
                || (b == Blocks.CRIMSON_STAIRS && mc.level.getBlockState(bhr.getBlockPos().north()).is(Blocks.RED_WOOL))
                || (b == Blocks.GOLD_BLOCK && mc.level.getBlockState(bhr.getBlockPos().south()).is(Blocks.WARPED_WALL_SIGN))
                || mc.level.getBlockState(bhr.getBlockPos().above()).is(Blocks.WARPED_SIGN)
                || b instanceof DoorBlock || b instanceof TrapDoorBlock || b instanceof FenceGateBlock
                || b instanceof ButtonBlock || b instanceof LeverBlock || b instanceof CraftingTableBlock
                || b instanceof BedBlock || b instanceof AnvilBlock || b instanceof EnchantmentTableBlock;
    }

    @SubscribeEvent
    public void onInteractionKey(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) return;
        MorphState state = MorphManager.get(mc.player);
        if (!state.isMorphed()) return;

        ItemStack held = mc.player.getMainHandItem();
        if (event.isAttack()) {
            if (held.isEmpty() || held.getItem() instanceof SkillSlotItem) {
                GManNetwork.CHANNEL.sendToServer(new C2SAbilityPacket(C2SAbilityPacket.Kind.MELEE_STRIKE, 0));
            }
            return;
        }

        // Empty-hand RMB works EVERYWHERE (aiming at sky, blocks, or mobs!) except interactive blocks & base NPCs
        if (event.isUseItem() && event.getHand() == InteractionHand.MAIN_HAND && held.isEmpty()) {
            if (mc.hitResult instanceof EntityHitResult ehr
                      && (ehr.getEntity() instanceof com.skibidicraft.gmanmorph.entity.BaseNpcEntity
                      || ehr.getEntity() instanceof net.minecraft.world.entity.decoration.ArmorStand stand
                      && stand.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.ROYAL_CROWN.get()))) {
                return;
            }
            if (mc.hitResult instanceof BlockHitResult bhr && bhr.getType() == HitResult.Type.BLOCK
                    && isInteractiveBlock(mc, bhr)) {
                return;
            }
            CharacterDef def = state.def();
            if (mc.player.isShiftKeyDown() && def.hasModeSwitch()) {
                GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(C2SMorphActionPacket.Action.CYCLE_MODE));
                event.setSwingHand(false);
                event.setCanceled(true);
                return;
            }
            SkillSpec sk = def.skill(state.activeSlot);
            if (sk != null && !sk.hold) {
                GManNetwork.CHANNEL.sendToServer(new C2SAbilityPacket(C2SAbilityPacket.Kind.USE_SLOT, state.activeSlot));
                event.setSwingHand(false);
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        GManVisualEffects.tick();
        ScreenShakeManager.tick();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        MorphState state = MorphManager.get(mc.player);

        // A held shortcut must not immediately pause the battle it just started.
        if (!GManKeybinds.MENU.isDown()) setupKeyHeld = false;
        while (GManKeybinds.MENU.consumeClick()) {
            if (setupKeyHeld) continue;
            if (mc.screen == null && Screen.hasShiftDown() && GManClientState.getSetupSide() != 0) {
                setupKeyHeld = true;
                GManNetwork.CHANNEL.sendToServer(new C2SDirectorActionPacket(GManClientState.isPlacing()
                        ? C2SDirectorActionPacket.Action.SETUP_START : C2SDirectorActionPacket.Action.SETUP_PAUSE));
            } else {
                mc.setScreen(new GManMorphScreen());
            }
        }

        // Open Radial Ability Wheel (Left Alt) — if human, open Character Menu instead
        while (GManKeybinds.WHEEL.consumeClick()) {
            if (state.isMorphed()) {
                mc.setScreen(new RadialWheelScreen(true));
            } else {
                mc.setScreen(new GManMorphScreen());
            }
        }

        // Optional unbound keybinds (if user explicitly binds them in Controls)
        while (GManKeybinds.SIZE.consumeClick()) {
            GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(C2SMorphActionPacket.Action.CYCLE_SIZE));
        }
        while (GManKeybinds.NEXT_FORM.consumeClick()) {
            GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(C2SMorphActionPacket.Action.NEXT_FORM));
        }
        while (GManKeybinds.PREV_FORM.consumeClick()) {
            GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(C2SMorphActionPacket.Action.PREV_FORM));
        }

        // Check continuous hold skills: either empty-hand RMB or optional bound SKILL_1..4 key
        int wantHoldSlot = -1;
        if (mc.screen == null && state.isMorphed()) {
            CharacterDef def = state.def();
            // Empty-hand RMB hold
            if (mc.options.keyUse.isDown() && mc.player.getMainHandItem().isEmpty() && !mc.player.isShiftKeyDown()) {
                SkillSpec sk = def.skill(state.activeSlot);
                if (sk != null && sk.hold) {
                    wantHoldSlot = state.activeSlot;
                }
            }
            // Optional bound skill keys
            KeyMapping[] optKeys = {GManKeybinds.SKILL_1, GManKeybinds.SKILL_2, GManKeybinds.SKILL_3, GManKeybinds.SKILL_4};
            for (int i = 0; i < 4; i++) {
                SkillSpec sk = def.skill(i);
                if (sk == null) continue;
                if (sk.hold) {
                    if (optKeys[i].isDown()) wantHoldSlot = i;
                } else {
                    while (optKeys[i].consumeClick()) {
                        if (i == 1 && mc.player.isShiftKeyDown() && def.hasModeSwitch()) {
                            GManNetwork.CHANNEL.sendToServer(new C2SMorphActionPacket(C2SMorphActionPacket.Action.CYCLE_MODE));
                        } else {
                            GManNetwork.CHANNEL.sendToServer(new C2SAbilityPacket(C2SAbilityPacket.Kind.USE_SLOT, i));
                        }
                    }
                }
            }
        }

        int prevHold = GManClientState.getHeldSlotClient();
        if (wantHoldSlot != prevHold) {
            if (prevHold >= 0) {
                GManNetwork.CHANNEL.sendToServer(new C2SAbilityPacket(C2SAbilityPacket.Kind.HOLD_STOP, prevHold));
            }
            if (wantHoldSlot >= 0) {
                GManNetwork.CHANNEL.sendToServer(new C2SAbilityPacket(C2SAbilityPacket.Kind.HOLD_START, wantHoldSlot));
            }
            GManClientState.setHeldSlotClient(wantHoldSlot);
            GManClientState.setWasHoldDown(wantHoldSlot >= 0);
        }
    }

    @SubscribeEvent
    public void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        setupKeyHeld = false;
        ScreenShakeManager.clear();
        GManClientState.clear();
    }
}
