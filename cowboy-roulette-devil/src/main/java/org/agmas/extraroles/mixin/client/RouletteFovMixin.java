package org.agmas.extraroles.mixin.client;

import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.agmas.extraroles.client.roulette.RoulettePresentation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 轮盘赌局期间把第一人称 FOV 聚到赌桌，退出后恢复。 */
@Mixin(GameRenderer.class)
public abstract class RouletteFovMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void extra$rouletteFov(Camera camera, float partialTick, boolean bobbing,
            CallbackInfoReturnable<Double> cir) {
        double fov = cir.getReturnValue();
        double focused = RoulettePresentation.modifyFov(fov, partialTick);
        if (focused != fov) {
            cir.setReturnValue(focused);
        }
    }
}
