package com.fzbe.network;

import com.fzbe.client.AutoAmmoConverterClient;
import com.fzbe.item.AutoAmmoConverter;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.api.distmarker.Dist;

import java.util.Optional;
import java.util.function.Supplier;

public final class AmmoConverterNetwork {
    private static final String PROTOCOL_VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
        new ResourceLocation("fzbe", "ammo_converter"),
        () -> PROTOCOL_VERSION,
        PROTOCOL_VERSION::equals,
        PROTOCOL_VERSION::equals
    );

    private AmmoConverterNetwork() {
    }

    public static void register() {
        CHANNEL.registerMessage(0, ConvertAmmoRequest.class, ConvertAmmoRequest::encode, ConvertAmmoRequest::decode,
            ConvertAmmoRequest::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(1, ReloadReady.class, ReloadReady::encode, ReloadReady::decode,
            ReloadReady::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void requestConversion() {
        CHANNEL.sendToServer(new ConvertAmmoRequest());
    }

    private static final class ConvertAmmoRequest {
        private static ConvertAmmoRequest decode(FriendlyByteBuf buffer) {
            return new ConvertAmmoRequest();
        }

        private void encode(FriendlyByteBuf buffer) {
        }

        private void handle(Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            context.enqueueWork(() -> {
                ServerPlayer player = context.getSender();
                if (player == null) {
                    return;
                }

                ResourceLocation gunId = AutoAmmoConverter.convertForReload(player);
                if (gunId != null) {
                    CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ReloadReady(gunId));
                }
            });
            context.setPacketHandled(true);
        }
    }

    private static final class ReloadReady {
        private final ResourceLocation gunId;

        private ReloadReady(ResourceLocation gunId) {
            this.gunId = gunId;
        }

        private static ReloadReady decode(FriendlyByteBuf buffer) {
            return new ReloadReady(buffer.readResourceLocation());
        }

        private void encode(FriendlyByteBuf buffer) {
            buffer.writeResourceLocation(gunId);
        }

        private void handle(Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> AutoAmmoConverterClient.onConversionComplete(gunId)));
            context.setPacketHandled(true);
        }
    }
}
