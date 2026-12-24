package org.agmas.extraroles.mixin;

import io.wifi.starrailexpress.cca.SREPlayerShopComponent;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.agmas.extraroles.cowboy.CowboyDuelManager;
import org.agmas.extraroles.roulette.RouletteDevilSessions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 决斗/赌局期间禁止商店购买：背包已被快照替换，买了也只会在退场时被覆盖。 */
@Mixin(SREPlayerShopComponent.class)
public abstract class ShopDuelMixin {
    @Inject(method = "tryBuy", at = @At("HEAD"), cancellable = true)
    private void extra$blockDuelPurchase(int index, CallbackInfo ci) {
        SREPlayerShopComponent shop = (SREPlayerShopComponent) (Object) this;
        var player = shop.getPlayer();
        if (!CowboyDuelManager.isInDuel(player.getUUID())
                && !RouletteDevilSessions.inDuel(player.getUUID())) {
            return;
        }
        player.displayClientMessage(
                Component.translatable("message.tip.purchase_failed_with_reason",
                        Component.translatable("message.tip.purchase_failed.duel_active"))
                        .withStyle(ChatFormatting.DARK_RED),
                true);
        ci.cancel();
    }
}
