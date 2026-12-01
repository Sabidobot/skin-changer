package me.edoren.skin_changer.server;

import com.mojang.authlib.GameProfile;
import me.edoren.skin_changer.common.SharedPool;
import me.edoren.skin_changer.common.messages.PlayerSkinRequestMessage;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import org.apache.logging.log4j.LogManager;

public class ServerMessageHandler {

    /**
     * Called by Fabric on the server thread when a client asks for a player's skin.
     */
    public static void onMessageReceived(final PlayerSkinRequestMessage message, ServerPlayNetworking.Context ctx) {
        if (!message.isMessageValid()) {
            LogManager.getLogger().warn("PlayerSkinRequestMessage was invalid: {}", message);
            return;
        }

        final ServerPlayer sendingPlayer = ctx.player();
        if (sendingPlayer == null) {
            LogManager.getLogger().warn("Player was null when PlayerSkinRequestMessage was received");
            return;
        }

        processMessage(message, sendingPlayer);
    }

    static void processMessage(PlayerSkinRequestMessage message, ServerPlayer sendingPlayer) {
        SharedPool.execute(() -> {
            GameProfile profile = message.getPlayer().toGameProfile();
            LogManager.getLogger().debug("Requested skin for player {}[{}]", profile.name(), profile.id());
            if (!SkinProviderController.GetInstance().getPlayerSkin(profile, sendingPlayer)) {
                String name = message.getPlayer().getName();
                if (name != null && !name.isBlank()) {
                    SkinProviderController.GetInstance().setPlayerSkinByName(profile, name, false);
                }
            }
        });
    }
}
