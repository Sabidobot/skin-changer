package me.edoren.skin_changer.common.messages;

import me.edoren.skin_changer.common.Constants;
import me.edoren.skin_changer.common.models.PlayerModel;
import me.edoren.skin_changer.common.models.PlayerSkinModel;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import org.apache.logging.log4j.LogManager;

import java.util.Vector;

/**
 * Server -> client: skin/cape PNG data for one or more players.
 * An empty list means "forget everything" (sent on join before the full sync).
 */
public class PlayerSkinUpdateMessage implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PlayerSkinUpdateMessage> TYPE =
        new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "player_skin_update_message"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PlayerSkinUpdateMessage> CODEC =
        CustomPacketPayload.codec(PlayerSkinUpdateMessage::encode, PlayerSkinUpdateMessage::new);

    private static final int MAX_IMAGE_BYTES = 4 * 1024 * 1024;

    private final Vector<PlayerSkinModel> playerSkinData;

    public PlayerSkinUpdateMessage(Vector<PlayerSkinModel> playerSkinData) {
        this.playerSkinData = playerSkinData;
    }

    public PlayerSkinUpdateMessage(RegistryFriendlyByteBuf buf) {
        Vector<PlayerSkinModel> playerSkinData = new Vector<>();
        try {
            int size = buf.readVarInt();
            playerSkinData.ensureCapacity(Math.min(size, 1024));
            for (int i = 0; i != size; i++) {
                String name = buf.readBoolean() ? buf.readUtf() : null;
                String uuid = buf.readBoolean() ? buf.readUtf() : null;
                byte[] skin = readNullableBytes(buf);
                byte[] cape = readNullableBytes(buf);
                playerSkinData.add(new PlayerSkinModel(new PlayerModel(name, uuid), skin, cape));
            }
        } catch (RuntimeException e) {
            LogManager.getLogger().warn("Exception while reading PlayerSkinUpdateMessage", e);
            playerSkinData = null;
        }
        this.playerSkinData = playerSkinData;
    }

    private static byte[] readNullableBytes(RegistryFriendlyByteBuf buf) {
        int len = buf.readVarInt();
        if (len <= 0) return null;
        if (len > MAX_IMAGE_BYTES) throw new IllegalArgumentException("Image too large: " + len);
        byte[] data = new byte[len];
        buf.readBytes(data);
        return data;
    }

    private static void writeNullableBytes(RegistryFriendlyByteBuf buf, byte[] data) {
        int len = data != null ? data.length : 0;
        buf.writeVarInt(len);
        if (len > 0) buf.writeBytes(data);
    }

    public Vector<PlayerSkinModel> getAllSkinData() {
        return this.playerSkinData;
    }

    public boolean isMessageValid() {
        return this.playerSkinData != null;
    }

    public void encode(RegistryFriendlyByteBuf buf) {
        Vector<PlayerSkinModel> data = this.playerSkinData != null ? this.playerSkinData : new Vector<>();
        buf.writeVarInt(data.size());
        for (PlayerSkinModel player : data) {
            PlayerSkinRequestMessage.writeNullableUtf(buf, player.getPlayer().getName());
            PlayerSkinRequestMessage.writeNullableUtf(buf, player.getPlayer().getId());
            writeNullableBytes(buf, player.getSkin());
            writeNullableBytes(buf, player.getCape());
        }
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @Override
    public String toString() {
        return "PlayerSkinUpdateMessage[" + (playerSkinData != null ? playerSkinData.size() : "invalid") + " entries]";
    }
}
