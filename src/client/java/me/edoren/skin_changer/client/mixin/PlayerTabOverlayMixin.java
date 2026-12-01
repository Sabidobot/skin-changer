package me.edoren.skin_changer.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Vanilla only draws player faces in the tab list on online-mode servers
 * (26.2: {@code ClientPacketListener#onlineMode()} inside {@code extractRenderState}).
 * Offline-mode servers are exactly where this mod is used, so always show them.
 */
@Mixin(PlayerTabOverlay.class)
public abstract class PlayerTabOverlayMixin {
    @ModifyExpressionValue(
        method = "extractRenderState",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientPacketListener;onlineMode()Z")
    )
    private boolean skin_changer$alwaysShowHeads(boolean original) {
        return true;
    }
}
