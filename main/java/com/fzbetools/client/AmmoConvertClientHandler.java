package com.fzbetools.client;

import com.fzbetools.client.screen.AmmoConfigScreen;
import com.fzbetools.network.PacketConvertAmmo;
import com.fzbetools.network.PacketHandler;
import com.fzbetools.util.AmmoNamespaceCycler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = "fzbetools", value = Dist.CLIENT)
public final class AmmoConvertClientHandler {
    private static int cooldownTicks = 0;
    private static final int COOLDOWN_TICKS = 5;
    private static final int CONFIG_HOLD_TICKS = 12;
    private static boolean convertKeyHeld = false;
    private static boolean configOpenedForHold = false;
    private static long keyPressedAt = 0L;

    /** Short press converts; holding the same key opens the ammo configuration. */
    @SubscribeEvent
    public static void onKey(InputEvent.Key event) {
        if (event.getKey() != KeyBindings.CONVERT_AMMO.getKey().getValue()) return;

        if (event.getAction() == GLFW.GLFW_PRESS) {
            if (!convertKeyHeld) {
                convertKeyHeld = true;
                configOpenedForHold = false;
                keyPressedAt = Minecraft.getInstance().player == null
                        ? 0L : Minecraft.getInstance().player.tickCount;
            }
        } else if (event.getAction() == GLFW.GLFW_RELEASE && convertKeyHeld) {
            convertKeyHeld = false;
            if (!configOpenedForHold) attemptConversion();
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (cooldownTicks > 0) cooldownTicks--;
        if (!convertKeyHeld || configOpenedForHold || mc.player == null) return;

        if (mc.player.tickCount - keyPressedAt >= CONFIG_HOLD_TICKS) {
            configOpenedForHold = true;
            mc.setScreen(new AmmoConfigScreen(mc.screen));
        }
    }

    private static boolean attemptConversion() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return false;

        if (cooldownTicks > 0) {
            player.displayClientMessage(Component.translatable("msg.fzbetools.ammo_convert.cooldown"), true);
            return true;
        }

        Target target = resolveTarget(mc);
        if (target == null) {
            player.displayClientMessage(Component.translatable("msg.fzbetools.ammo_convert.no_target"), true);
            return true;
        }

        ItemStack stack = target.stack;
        if (!AmmoNamespaceCycler.isAmmo(stack)) {
            player.displayClientMessage(Component.translatable("msg.fzbetools.ammo_convert.not_ammo"), true);
            return true;
        }

        ResourceLocation currentId = AmmoNamespaceCycler.getAmmoId(stack);
        ResourceLocation nextId = AmmoNamespaceCycler.getNextVariant(currentId);
        if (nextId == null) {
            player.displayClientMessage(Component.translatable("msg.fzbetools.ammo_convert.no_variants", currentId), true);
            return true;
        }

        PacketHandler.INSTANCE.sendToServer(new PacketConvertAmmo(
                target.kind, target.slotIndex, stack.getCount(), currentId, nextId));
        cooldownTicks = COOLDOWN_TICKS;
        return true;
    }

    private record Target(PacketConvertAmmo.Kind kind, int slotIndex, ItemStack stack) {}

    private static Target resolveTarget(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null) return null;

        if (mc.screen instanceof AbstractContainerScreen<?> containerScreen) {
            Slot slot = containerScreen.getSlotUnderMouse();
            if (slot != null && slot.hasItem()) {
                return new Target(PacketConvertAmmo.Kind.CONTAINER_SLOT, slot.index, slot.getItem());
            }
            return null;
        }

        ItemStack mainHand = player.getMainHandItem();
        if (!mainHand.isEmpty()) {
            return new Target(PacketConvertAmmo.Kind.HOTBAR_HAND, player.getInventory().selected, mainHand);
        }
        return null;
    }
}
