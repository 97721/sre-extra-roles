package org.agmas.extraroles.mixin;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import org.agmas.extraroles.roulette.RouletteDevilRole;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 轮盘恶魔不能拾取任何地面掉落物，包括会自动转成金币的谋杀金币。
 * 职业 onPickUpItem 的 FALSE 只覆盖普通拾取流程，而谋杀金币分支在它之前。
 */
@Mixin(ItemEntity.class)
public abstract class ItemEntityDevilMixin {
    @Inject(method = "playerTouch", at = @At("HEAD"), cancellable = true)
    private void extra$devilCannotPickUp(Player player, CallbackInfo ci) {
        if (RouletteDevilRole.isDevil(player)) {
            ci.cancel();
        }
    }
}
