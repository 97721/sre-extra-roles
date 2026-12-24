package org.agmas.extraroles.mixin;

import io.wifi.starrailexpress.cca.AreasWorldComponent;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import net.minecraft.server.level.ServerPlayer;
import org.agmas.noellesroles.init.ModEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 领域（如牛仔决斗场、轮盘恶魔黑室）位于列车游玩区域之外，
 * 不能按“越界 / 水域 / 岩浆”规则把参赛者强制处死。
 */
@Mixin(SREGameWorldComponent.class)
public abstract class DomainAreaMixin {
    @Inject(method = "playerEnvironmentDetection", at = @At("HEAD"), cancellable = true)
    private static void extra$skipDomainMembers(ServerPlayer player, AreasWorldComponent areas,
            SREGameWorldComponent game, CallbackInfo ci) {
        if (ModEffects.isInAnyDomain(player)) {
            ci.cancel();
        }
    }
}
