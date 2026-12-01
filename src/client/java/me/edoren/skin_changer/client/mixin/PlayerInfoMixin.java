package me.edoren.skin_changer.client.mixin;

import me.edoren.skin_changer.client.ClientSkinManager;
import me.edoren.skin_changer.common.models.PlayerModel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.ClientAsset;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Every place that renders a player (world, tab list, inventory, etc.) gets the skin from PlayerInfo#getSkin.
 */
@Mixin(PlayerInfo.class)
public abstract class PlayerInfoMixin {
    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void skin_changer$overrideSkin(CallbackInfoReturnable<PlayerSkin> cir) {
        PlayerInfo self = (PlayerInfo) (Object) this;
        PlayerModel playerModel = new PlayerModel(self.getProfile());
        ClientSkinManager manager = ClientSkinManager.GetInstance();
        ClientSkinManager.Loaded skin = manager.getSkin(playerModel);
        ClientSkinManager.Loaded cape = manager.getCape(playerModel);
        if (skin == null && cape == null) return;

        PlayerSkin result = cir.getReturnValue();
        ClientAsset.Texture body = skin != null ? skin.asset() : result.body();
        PlayerModelType model = skin != null && skin.model() != null ? skin.model() : result.model();
        ClientAsset.Texture capeTexture = cape != null ? cape.asset() : result.cape();
        // A custom cape also replaces the elytra texture, like vanilla does with real capes.
        ClientAsset.Texture elytra = cape != null ? cape.asset() : result.elytra();

        cir.setReturnValue(new PlayerSkin(body, capeTexture, elytra, model, false));
    }
}
