package me.edoren.skin_changer.client.mixin;

import com.mojang.authlib.GameProfile;
import me.edoren.skin_changer.client.ClientSkinManager;
import me.edoren.skin_changer.common.models.PlayerModel;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * In 26.2 every player head (placed skull block, head worn on armor stands/mobs, head items)
 * gets its texture through PlayerSkinRenderCache$RenderInfo#renderType().
 * Replaces it with the custom skin, or asks the server for it if we don't have it yet.
 */
@Mixin(PlayerSkinRenderCache.RenderInfo.class)
public abstract class PlayerSkinRenderInfoMixin {
    @Inject(method = "renderType", at = @At("HEAD"), cancellable = true)
    private void skin_changer$customHeadSkin(CallbackInfoReturnable<RenderType> cir) {
        GameProfile profile = ((PlayerSkinRenderCache.RenderInfo) (Object) this).gameProfile();
        if (profile == null) return;

        PlayerModel model;
        try {
            model = new PlayerModel(profile);
        } catch (IllegalArgumentException e) {
            return; // no name and no id
        }

        ClientSkinManager manager = ClientSkinManager.GetInstance();
        ClientSkinManager.Loaded skin = manager.getSkin(model);
        if (skin != null) {
            cir.setReturnValue(SkullBlockRenderer.getPlayerSkinRenderType(skin.id()));
        } else {
            manager.requestPlayerSkin(model);
        }
    }
}
