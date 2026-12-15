package com.fzbe.client;

import com.fzbe.item.AutoAmmoConverter;
import com.fzbe.network.AmmoConverterNetwork;
import com.mojang.blaze3d.platform.InputConstants;
import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.client.input.ReloadKey;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = "fzbe", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class AutoAmmoConverterClient {
    private static final KeyMapping TOGGLE_KEY = new KeyMapping(
        "key.fzbe.auto_ammo_converter.toggle",
        KeyConflictContext.IN_GAME,
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_N,
        "key.categories.misc"
    );
    private static boolean enabled = true;
    private static ResourceLocation pendingReloadGun;
    private static int pendingReloadTicks;

    private AutoAmmoConverterClient() {
    }

    @SubscribeEvent
    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(TOGGLE_KEY);
    }

    @Mod.EventBusSubscriber(modid = "fzbe", value = Dist.CLIENT)
    public static final class GameplayEvents {
        private GameplayEvents() {
        }

        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public static void onKeyInput(InputEvent.Key event) {
            handleInput(
                InputConstants.getKey(event.getKey(), event.getScanCode()),
                event.getAction()
            );
        }

        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public static void onMouseButton(InputEvent.MouseButton.Pre event) {
            handleInput(InputConstants.Type.MOUSE.getOrCreate(event.getButton()), event.getAction());
        }

        private static void handleInput(InputConstants.Key key, int action) {
            Minecraft minecraft = Minecraft.getInstance();
            LocalPlayer player = minecraft.player;
            if (player == null) {
                return;
            }

            while (TOGGLE_KEY.consumeClick()) {
                enabled = !enabled;
                player.displayClientMessage(
                    Component.literal("Auto ammo converter: " + (enabled ? "ON" : "OFF")), true);
                if (!enabled) {
                    pendingReloadGun = null;
                }
            }

            if (!enabled || minecraft.screen != null || action != GLFW.GLFW_PRESS
                || !ReloadKey.RELOAD_KEY.isActiveAndMatches(key)) {
                return;
            }

            if (player.getMainHandItem().getItem() instanceof AbstractGunItem
                && AutoAmmoConverter.needsConversion(player.getMainHandItem(), player.getInventory())) {
                AmmoConverterNetwork.requestConversion();
            }
        }

        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END || pendingReloadGun == null) {
                return;
            }

            Minecraft minecraft = Minecraft.getInstance();
            LocalPlayer player = minecraft.player;
            if (!enabled || player == null || minecraft.screen != null) {
                pendingReloadGun = null;
                return;
            }

            pendingReloadTicks++;
            net.minecraft.world.item.ItemStack heldGun = player.getMainHandItem();
            IGun gun = IGun.getIGunOrNull(heldGun);
            if (gun == null || !pendingReloadGun.equals(gun.getGunId(heldGun))) {
                pendingReloadGun = null;
                return;
            }

            if (heldGun.getItem() instanceof AbstractGunItem gunItem && gunItem.canReload(player, heldGun)) {
                pendingReloadGun = null;
                IClientPlayerGunOperator.fromLocalPlayer(player).reload();
                return;
            }

            if (pendingReloadTicks > 40) {
                pendingReloadGun = null;
            }
        }
    }

    public static void onConversionComplete(ResourceLocation gunId) {
        if (enabled) {
            pendingReloadGun = gunId;
            pendingReloadTicks = 0;
        }
    }

}
