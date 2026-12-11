package com.fzbetools.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class PacketHandler {
    private static final String PROTOCOL_VERSION = "1.0";

    public static final SimpleChannel INSTANCE = NetworkRegistry.newSimpleChannel(
            new ResourceLocation("fzbetools", "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    // Отправка пакета конкретному игроку (стандартный способ Forge 1.20.1)
    public static void sendToPlayer(Object msg, ServerPlayer player) {
        INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), msg);
    }

    public static void register() {
        int id = 0;

        INSTANCE.registerMessage(id++, PacketFzbeToolsStat.class, PacketFzbeToolsStat::toBytes, PacketFzbeToolsStat::new, PacketFzbeToolsStat::handle);
        INSTANCE.registerMessage(id++, PacketSyncStats.class, PacketSyncStats::toBytes, PacketSyncStats::new, PacketSyncStats::handle);
        INSTANCE.registerMessage(id++, PacketConvertAmmo.class, PacketConvertAmmo::toBytes, PacketConvertAmmo::new, PacketConvertAmmo::handle);
    }
}