package me.edoren.skin_changer.common;

import me.edoren.skin_changer.common.messages.PlayerSkinRequestMessage;
import me.edoren.skin_changer.common.messages.PlayerSkinUpdateMessage;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

public class NetworkContext {
    /** Skin/cape PNGs for several players can exceed the vanilla 1 MiB payload limit, so allow larger packets. */
    private static final int MAX_UPDATE_PACKET_SIZE = 16 * 1024 * 1024;

    private static NetworkContext singleInstance = null;
    private boolean registered = false;

    private NetworkContext() {
    }

    public static NetworkContext GetInstance() {
        if (singleInstance == null)
            singleInstance = new NetworkContext();

        return singleInstance;
    }

    public void registerPayloadTypes() {
        if (registered) return;
        registered = true;
        PayloadTypeRegistry.serverboundPlay().register(PlayerSkinRequestMessage.TYPE, PlayerSkinRequestMessage.CODEC);
        PayloadTypeRegistry.clientboundPlay().registerLarge(PlayerSkinUpdateMessage.TYPE, PlayerSkinUpdateMessage.CODEC, MAX_UPDATE_PACKET_SIZE);
    }

    public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        if (player == null || player.hasDisconnected()) return;
        if (ServerPlayNetworking.canSend(player, payload.type())) {
            ServerPlayNetworking.send(player, payload);
        }
    }

    public void sendToPlayers(Iterable<ServerPlayer> players, CustomPacketPayload payload) {
        for (ServerPlayer player : players) {
            sendToPlayer(player, payload);
        }
    }
}
