package me.edoren.skin_changer.client;

import me.edoren.skin_changer.common.messages.PlayerSkinUpdateMessage;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import org.apache.logging.log4j.LogManager;

public final class SkinChangerClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // Called on the render thread by Fabric API.
        ClientPlayNetworking.registerGlobalReceiver(PlayerSkinUpdateMessage.TYPE, (message, context) -> {
            if (!message.isMessageValid()) {
                LogManager.getLogger().warn("PlayerSkinUpdateMessage was invalid: {}", message);
                return;
            }
            ClientSkinManager.GetInstance().apply(message);
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
            client.execute(() -> ClientSkinManager.GetInstance().clear()));

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> ClientSkinManager.GetInstance().clear());
    }
}
