package org.agmas.extraroles.mixin;

import io.wifi.starrailexpress.game.data.MapStatusBarType;
import net.minecraft.server.level.ServerPlayer;
import org.agmas.extraroles.roulette.RouletteDevilRole;
import org.agmas.noellesroles.scene.MapStatusBarRuntime;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 轮盘恶魔只可能通过正式赌局败局结算死亡。
 * 口渴/体温/饥饿状态栏会走 forceKill 绕过 allowDeath，所以直接不让恶魔进入这套状态栏。
 */
@Mixin(MapStatusBarRuntime.class)
public abstract class MapStatusDevilMixin {
    @Inject(method = "shouldTrack", at = @At("HEAD"), cancellable = true)
    private static void extra$devilNotTracked(ServerPlayer player, CallbackInfoReturnable<Boolean> cir) {
        if (RouletteDevilRole.isDevil(player)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "killByStatus", at = @At("HEAD"), cancellable = true)
    private static void extra$devilCannotDieFromStatus(ServerPlayer player, MapStatusBarType type,
            CallbackInfo ci) {
        if (RouletteDevilRole.isDevil(player) && !RouletteDevilRole.deathAllowed(player)) {
            ci.cancel();
        }
    }
}
