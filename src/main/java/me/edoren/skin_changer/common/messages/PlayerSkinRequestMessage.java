package me.edoren.skin_changer.common.messages;

import me.edoren.skin_changer.common.Constants;
import me.edoren.skin_changer.common.models.PlayerModel;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import org.apache.logging.log4j.LogManager;

/**
 * Client -> server: "please send me the skin of this player" (used by player heads / skulls).
 */
public class PlayerSkinRequestMessage implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PlayerSkinRequestMessage> TYPE =
        new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "player_skin_request_message"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PlayerSkinRequestMessage> CODEC =
        CustomPacketPayload.codec(PlayerSkinRequestMessage::encode, PlayerSkinRequestMessage::new);

    private final PlayerModel player;

    public PlayerSkinRequestMessage(PlayerModel player) {
        this.player = player;
    }

    public PlayerSkinRequestMessage(RegistryFriendlyByteBuf buf) {
        PlayerModel player;
        try {
            String name = buf.readBoolean() ? buf.readUtf() : null;
            String uuid = buf.readBoolean() ? buf.readUtf() : null;
            player = new PlayerModel(name, uuid);
        } catch (RuntimeException e) {
            LogManager.getLogger().error("Exception while reading PlayerSkinRequestMessage", e);
            player = null;
        }
        this.player = player;
    }

    public PlayerModel getPlayer() {
        return player;
    }

    public boolean isMessageValid() {
        return this.player != null;
    }

    public void encode(FriendlyByteBuf buf) {
        writeNullableUtf(buf, player != null ? player.getName() : null);
        writeNullableUtf(buf, player != null ? player.getId() : null);
    }

    static void writeNullableUtf(FriendlyByteBuf buf, String value) {
        buf.writeBoolean(value != null);
        if (value != null) buf.writeUtf(value);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @Override
    public String toString() {
        return "PlayerSkinRequestMessage[" + player + "]";
    }
}
