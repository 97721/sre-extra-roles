package org.agmas.extraroles.mixin;

import io.wifi.starrailexpress.game.GameUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.agmas.extraroles.roulette.RouletteDevilRole;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 与 Ricord 原版一致：轮盘恶魔在非强制死亡路径上直接拒绝结算。 */
@Mixin(GameUtils.class)
public abstract class GameUtilsDevilMixin {
    @Inject(method = "killPlayer(Lnet/minecraft/world/entity/player/Player;Z"
            + "Lnet/minecraft/world/entity/player/Player;"
            + "Lnet/minecraft/resources/ResourceLocation;Z)V",
            at = @At("HEAD"), cancellable = true)
    private static void extra$protectDevil(Player victim, boolean spawnBody, Player killer,
            ResourceLocation deathReason, boolean forceDeath, CallbackInfo ci) {
        if (victim != null && !forceDeath && RouletteDevilRole.isDevil(victim)
                && !RouletteDevilRole.deathAllowed(victim)) {
            ci.cancel();
        }
    }
}
