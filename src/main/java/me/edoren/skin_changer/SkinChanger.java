package me.edoren.skin_changer;

import me.edoren.skin_changer.common.NetworkContext;
import me.edoren.skin_changer.server.ServerController;
import me.edoren.skin_changer.server.ServerMessageHandler;
import me.edoren.skin_changer.server.SkinProviderController;
import me.edoren.skin_changer.server.SkinsCommand;
import me.edoren.skin_changer.common.messages.PlayerSkinRequestMessage;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

/**
 * Common (client + dedicated server) entrypoint.
 * Port to Minecraft 26.2 using pure Fabric API (Architectury is no longer required).
 */
public final class SkinChanger implements ModInitializer {
    @Override
    public void onInitialize() {
        // Payload types must be registered on both sides.
        NetworkContext.GetInstance().registerPayloadTypes();

        ServerPlayNetworking.registerGlobalReceiver(PlayerSkinRequestMessage.TYPE, ServerMessageHandler::onMessageReceived);

        ServerLifecycleEvents.SERVER_STARTED.register(server -> ServerController.GetInstance().initialize(server));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> ServerController.GetInstance().deinitialize(server));

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
            SkinProviderController.GetInstance().onPlayerLogin(handler.getPlayer()));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
            SkinProviderController.GetInstance().onPlayerLogout(handler.getPlayer()));

        CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> SkinsCommand.register(dispatcher));
    }
}
