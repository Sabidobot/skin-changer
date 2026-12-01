package me.edoren.skin_changer.client;

import com.mojang.blaze3d.platform.NativeImage;
import me.edoren.skin_changer.common.Constants;
import me.edoren.skin_changer.common.messages.PlayerSkinRequestMessage;
import me.edoren.skin_changer.common.messages.PlayerSkinUpdateMessage;
import me.edoren.skin_changer.common.models.PlayerModel;
import me.edoren.skin_changer.common.models.PlayerSkinModel;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import org.apache.logging.log4j.LogManager;

import java.io.ByteArrayInputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Holds the custom skins/capes received from the server as GPU textures.
 * All texture operations happen on the render thread.
 */
public final class ClientSkinManager {
    private static final long REQUEST_COOLDOWN_MS = 30_000;
    private static ClientSkinManager singleInstance = null;

    /** A registered texture plus (for skins) its arm model. */
    public record Loaded(Identifier id, ClientAsset.ResourceTexture asset, PlayerModelType model) {
    }

    private final Map<PlayerModel, Loaded> skins = new HashMap<>();
    private final Map<PlayerModel, Loaded> capes = new HashMap<>();
    private final Map<PlayerModel, Long> skinRequests = new ConcurrentHashMap<>();

    private ClientSkinManager() {
    }

    public static ClientSkinManager GetInstance() {
        if (singleInstance == null)
            singleInstance = new ClientSkinManager();
        return singleInstance;
    }

    // ------------------------------------------------------------------ queries (render thread)

    public Loaded getSkin(PlayerModel model) {
        if (model == null || model.getId() == null) return null;
        return skins.get(model);
    }

    public Loaded getCape(PlayerModel model) {
        if (model == null || model.getId() == null) return null;
        return capes.get(model);
    }

    // ------------------------------------------------------------------ updates (render thread)

    public void apply(PlayerSkinUpdateMessage message) {
        if (message.getAllSkinData().isEmpty()) {
            clear();
            return;
        }
        for (PlayerSkinModel data : message.getAllSkinData()) {
            PlayerModel player = data.getPlayer();
            replace(skins, player, data.getSkin() != null ? createTexture(player, data.getSkin(), true) : null);
            replace(capes, player, data.getCape() != null ? createTexture(player, data.getCape(), false) : null);
            skinRequests.remove(player);
        }
    }

    public void clear() {
        TextureManager textureManager = Minecraft.getInstance().getTextureManager();
        for (Loaded loaded : skins.values()) textureManager.release(loaded.id());
        for (Loaded loaded : capes.values()) textureManager.release(loaded.id());
        skins.clear();
        capes.clear();
        skinRequests.clear();
    }

    private static void replace(Map<PlayerModel, Loaded> map, PlayerModel player, Loaded value) {
        Loaded old = value != null ? map.put(player, value) : map.remove(player);
        if (old != null) {
            Minecraft.getInstance().getTextureManager().release(old.id());
        }
    }

    private static Loaded createTexture(PlayerModel player, byte[] data, boolean isSkin) {
        NativeImage image;
        try {
            image = NativeImage.read(new ByteArrayInputStream(data));
        } catch (Exception e) {
            LogManager.getLogger().info("Error loading {} for player {}", isSkin ? "skin" : "cape", player);
            return null;
        }

        PlayerModelType model = null;
        if (isSkin) {
            model = ImageUtils.judgeSkinType(image);
            NativeImage converted = ImageUtils.legacyFilter(image);
            if (converted != image) {
                image.close();
                image = converted;
            }
        }

        String path = String.format("textures/generated/%s/%s", isSkin ? "skin" : "cape", UUID.randomUUID());
        Identifier id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, path);
        DynamicTexture texture = new DynamicTexture(id::toString, image);
        Minecraft.getInstance().getTextureManager().register(id, texture);
        LogManager.getLogger().info("Loaded {} for player {}", isSkin ? "skin" : "cape", player);
        return new Loaded(id, new ClientAsset.ResourceTexture(id, id), model);
    }

    // ------------------------------------------------------------------ skull support

    /** Ask the server (once in a while) for the skin of a player we don't know yet, e.g. for player heads. */
    public void requestPlayerSkin(PlayerModel model) {
        if (model == null || skins.containsKey(model)) return;
        long now = System.currentTimeMillis();
        Long last = skinRequests.get(model);
        if (last != null && now - last < REQUEST_COOLDOWN_MS) return;
        if (!ClientPlayNetworking.canSend(PlayerSkinRequestMessage.TYPE)) return;
        skinRequests.put(model, now);
        LogManager.getLogger().debug("Requesting skin for player {}", model);
        ClientPlayNetworking.send(new PlayerSkinRequestMessage(model));
    }
}
