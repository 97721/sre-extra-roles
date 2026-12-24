package org.agmas.extraroles.mixin.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.agmas.extraroles.client.roulette.RoulettePresentation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 赌桌聚焦期间隐藏普通 HUD，只保留轮盘专用 HUD。 */
@Mixin(Gui.class)
public abstract class RouletteHudMixin {
    @Inject(method = "renderHotbarAndDecorations", at = @At("HEAD"), cancellable = true)
    private void extra$hideHotbar(GuiGraphics graphics, DeltaTracker tracker, CallbackInfo ci) {
        if (RoulettePresentation.active()) {
            ci.cancel();
        }
    }

    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void extra$hideCrosshair(GuiGraphics graphics, DeltaTracker tracker, CallbackInfo ci) {
        if (RoulettePresentation.active()) {
            ci.cancel();
        }
    }
}
