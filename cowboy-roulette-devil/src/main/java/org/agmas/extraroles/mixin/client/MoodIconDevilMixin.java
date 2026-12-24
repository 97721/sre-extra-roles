package org.agmas.extraroles.mixin.client;

import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.client.gui.HudMoodRenderer;
import net.minecraft.resources.ResourceLocation;
import org.agmas.extraroles.ExtraRolesAddon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 轮盘恶魔使用专属的 14×17 心情旗帜（mood_roulette_devil.png）。 */
@Mixin(HudMoodRenderer.class)
public abstract class MoodIconDevilMixin {
    @Inject(method = "getMoodIconByTeam", at = @At("HEAD"), cancellable = true)
    private static void extra$devilMoodIcon(SRERole role, CallbackInfoReturnable<ResourceLocation> cir) {
        if (role != null && role.identifier().getPath().equals("roulette_devil")
                && role.identifier().getNamespace().equals(ExtraRolesAddon.MOD_ID)) {
            cir.setReturnValue(ExtraRolesAddon.id("hud/mood_roulette_devil"));
        }
    }
}
