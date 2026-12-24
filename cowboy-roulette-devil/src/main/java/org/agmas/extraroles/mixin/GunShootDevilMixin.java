package org.agmas.extraroles.mixin;

import io.wifi.starrailexpress.network.original.GunShootPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.agmas.extraroles.roulette.RouletteDevilRole;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 服务端复核：任何枪向轮盘恶魔实体 ID 发包都会被忽略，不能靠伪造目标绕过瞄准过滤。 */
@Mixin(GunShootPayload.Receiver.class)
public abstract class GunShootDevilMixin {
    @Inject(method = "receive", at = @At("HEAD"), cancellable = true)
    private void extra$ignoreDevilTarget(GunShootPayload payload, ServerPlayNetworking.Context context,
            CallbackInfo ci) {
        ServerPlayer player = context.player();
        Entity target = player.serverLevel().getEntity(payload.target());
        if (target != null && !RouletteDevilRole.canTarget(target)) {
            ci.cancel();
        }
    }
}
