package com.fzbe.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public class PacketHandler {
    private static final String PROTOCOL_VERSION = "1.0";

    public static final SimpleChannel INSTANCE = NetworkRegistry.newSimpleChannel(
            new ResourceLocation("fzbe", "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    public static void sendToPlayer(Object msg, ServerPlayer player) {
        INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), msg);
    }

    public static void register() {
        int id = 0;

        // Существующие пакеты
        INSTANCE.registerMessage(id++, SyncHeatPacket.class, SyncHeatPacket::toBytes, SyncHeatPacket::new, SyncHeatPacket::handle);
        INSTANCE.registerMessage(id++, PacketSawGun.class, PacketSawGun::toBytes, PacketSawGun::new, PacketSawGun::handle);
        INSTANCE.registerMessage(id++, PacketApplyUpgrade.class, PacketApplyUpgrade::toBytes, PacketApplyUpgrade::new, PacketApplyUpgrade::handle);
        INSTANCE.registerMessage(id++, PacketSyncUpgrades.class, PacketSyncUpgrades::toBytes, PacketSyncUpgrades::new, PacketSyncUpgrades::handle);

        // Новый пакет (обрати внимание на Optional.of(NetworkDirection.PLAY_TO_SERVER))
        INSTANCE.registerMessage(id++, VariantPacket.class,
                VariantPacket::encode,
                VariantPacket::decode,
                VariantPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }
}