package com.fzbetools.event;

import com.fzbetools.util.GunStatHelper;
import com.tacz.guns.api.item.IGun;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = "fzbetools", value = Dist.CLIENT)
public class FzbeToolsTooltipHandler {

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        if (!(event.getItemStack().getItem() instanceof IGun)) return;
        if (!GunStatHelper.hasAnyUpgrade(event.getItemStack())) return;

        List<Component> upgradeLines = GunStatHelper.buildUpgradeTooltipLines(event.getItemStack());
        event.getToolTip().addAll(upgradeLines);
    }
}