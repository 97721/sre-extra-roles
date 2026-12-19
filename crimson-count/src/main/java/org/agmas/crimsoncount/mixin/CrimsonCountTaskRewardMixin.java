package org.agmas.crimsoncount.mixin;

import io.wifi.starrailexpress.api.RoleMethodDispatcher;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.cca.SREPlayerShopComponent;
import net.minecraft.world.entity.player.Player;
import org.agmas.crimsoncount.CrimsonCount;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 4.4.0 本体会给中立职业发放默认任务金币，深红伯爵再在 onFinishQuest 里额外加 50 就会变成双份。
 * 这里只跳过本体的默认任务金币发放，让 CrimsonCountRole#onFinishQuest 的固定 50 金币成为唯一来源。
 */
@Mixin(RoleMethodDispatcher.class)
public class CrimsonCountTaskRewardMixin {

    @Redirect(
            method = "callOnFinishQuest(Lnet/minecraft/world/entity/player/Player;Ljava/lang/String;IZ)V",
            at = @At(value = "INVOKE", target = "Lio/wifi/starrailexpress/cca/SREPlayerShopComponent;addToBalance(I)V")
    )
    private static void crimsonCount$skipDefaultTaskReward(SREPlayerShopComponent shop, int amount) {
        Player player = shop.getPlayer();
        if (player != null
                && SREGameWorldComponent.KEY.get(player.level()).isRole(player, CrimsonCount.CRIMSON_COUNT)) {
            return;
        }
        shop.addToBalance(amount);
    }
}
