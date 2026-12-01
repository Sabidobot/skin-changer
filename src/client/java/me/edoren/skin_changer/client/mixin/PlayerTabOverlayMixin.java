package me.edoren.skin_changer.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Vanilla only draws player heads in the tab list when the connection is encrypted (online-mode server)
 * or the server is local. Offline-mode servers are exactly where this mod is used, so always show heads.
 */
@Mixin(PlayerTabOverlay.class)
public abstract class PlayerTabOverlayMixin {
    @ModifyExpressionValue(
        method = "*",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/network/Connection;isEncrypted()Z"),
        require = 0
    )
    private boolean skin_changer$alwaysShowHeads(boolean original) {
        return true;
    }
}
