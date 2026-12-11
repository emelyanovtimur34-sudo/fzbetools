package com.fzbetools.client;

import com.fzbetools.client.screen.ComparisonScreen;
import com.mojang.brigadier.CommandDispatcher;
import com.tacz.guns.api.item.IGun;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "fzbetools", value = Dist.CLIENT)
public class ClientEvents {

    @SubscribeEvent
    public static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("fzbetools")
            .then(Commands.literal("gui")
                .executes(context -> {
                    Minecraft.getInstance().setScreen(new TestGuiScreen());
                    return 1;
                })
            )
        );
    }

    @SubscribeEvent
    public static void onKeyInput(InputEvent.Key event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        // Меню модификаций (K)
        if (KeyBindings.OPEN_MENU.consumeClick()) {
            ItemStack gun = mc.player.getMainHandItem();
            if (!gun.isEmpty() && gun.getItem() instanceof IGun) {
                mc.setScreen(new TestGuiScreen());
            } else {
                mc.player.displayClientMessage(Component.translatable("gui.fzbetools.mod_menu.no_gun"), true);
            }
        }

        // Меню сравнения характеристик (J)
        if (KeyBindings.COMPARE_MENU.consumeClick()) {
            mc.setScreen(new ComparisonScreen());
        }
    }

}