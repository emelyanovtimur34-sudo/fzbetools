package com.fzbe;

import com.fzbe.advancement.AnyGunTrigger;
import com.fzbe.advancement.ChargedParticleTrigger;
import com.fzbe.advancement.GunObtainedTrigger;
import com.fzbe.advancement.SawingTrigger;
import com.fzbe.advancement.UpgradeTrigger;
import com.fzbe.command.ResetStaminaCommand;
import com.fzbe.network.PacketHandler;
import com.fzbe.network.AmmoConverterNetwork;
import com.fzbe.registry.ModBlocks;
import com.fzbe.registry.ModCreativeTabs;
import com.fzbe.registry.ModItems;
import com.fzbe.registry.ModMenus;
import com.fzbe.sawing.SawingRecipeManager;
import com.fzbe.upgrade.UpgradeRecipeManager;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(FzbeMod.MOD_ID)
public class FzbeMod {
    public static final String MOD_ID = "fzbe";

    public static final ChargedParticleTrigger CHARGED_PARTICLE_PICKUP = new ChargedParticleTrigger();
    public static final AnyGunTrigger ANY_GUN_OBTAINED = new AnyGunTrigger();
    public static final GunObtainedTrigger GUN_OBTAINED = new GunObtainedTrigger();
    public static final SawingTrigger SAWING_TRIGGER = new SawingTrigger();
    public static final UpgradeTrigger UPGRADE_APPLIED = new UpgradeTrigger();

    public FzbeMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        // Регистрация экземпляра нужна для onAddReloadListeners / onRegisterCommands.
        // Обработчик AttachmentPropertyEvent здесь БОЛЬШЕ НЕ объявлен —
        // он единственный и живёт в com.fzbe.event.GunStatEventHandler
        // (@Mod.EventBusSubscriber регистрирует его автоматически на обе стороны).
        MinecraftForge.EVENT_BUS.register(this);

        CriteriaTriggers.register(CHARGED_PARTICLE_PICKUP);
        CriteriaTriggers.register(ANY_GUN_OBTAINED);
        CriteriaTriggers.register(GUN_OBTAINED);
        CriteriaTriggers.register(SAWING_TRIGGER);
        CriteriaTriggers.register(UPGRADE_APPLIED);
        PacketHandler.register();
        AmmoConverterNetwork.register();

        ModBlocks.register(modEventBus);
        ModItems.register(modEventBus);
        ModMenus.register(modEventBus);
        ModCreativeTabs.register(modEventBus);
    }

    @SubscribeEvent
    public void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new UpgradeRecipeManager());
        event.addListener(new SawingRecipeManager());
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        ResetStaminaCommand.register(event.getDispatcher());
    }
}