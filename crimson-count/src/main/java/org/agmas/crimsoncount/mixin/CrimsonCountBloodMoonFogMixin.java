package org.agmas.crimsoncount.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import org.agmas.crimsoncount.BloodMoonClientState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 血月时刻把清屏色与世界雾色染成暗红，让远处的方块也透出血色（方块红色渲染）。
 */
@Mixin(value = FogRenderer.class, priority = 1200)
public abstract class CrimsonCountBloodMoonFogMixin {

    private static final float RED = 0.32F;
    private static final float GREEN = 0.02F;
    private static final float BLUE = 0.02F;

    @Inject(method = "setupColor", at = @At("TAIL"))
    private static void crimson$redClearColor(Camera camera, float partialTick, ClientLevel level,
            int renderDistance, float darkenWorldAmount, CallbackInfo ci) {
        if (BloodMoonClientState.isActive()) {
            RenderSystem.clearColor(RED, GREEN, BLUE, 0.0F);
        }
    }

    @Inject(method = "levelFogColor", at = @At("TAIL"))
    private static void crimson$redFogColor(CallbackInfo ci) {
        if (BloodMoonClientState.isActive()) {
            RenderSystem.setShaderFogColor(RED, GREEN, BLUE);
        }
    }
}
