package org.agmas.crimsoncount.mixin;

import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.cca.SREPlayerPoisonComponent;
import io.wifi.starrailexpress.game.GameUtils;
import net.minecraft.world.entity.player.Player;
import org.agmas.crimsoncount.CrimsonCount;
import org.agmas.crimsoncount.CrimsonCountRoleData;
import org.agmas.noellesroles.content.item.ToxinItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.UUID;

/**
 * 毒师的毒针命中深红伯爵时不再走 30 秒毒发，而是直接以毒针专属死因结算一次致命伤害。
 *
 * <p>只有 {@link ToxinItem} 的命中路径会替换这次 setPoisonTicks 调用；其他人被毒针命中仍保持
 * 原本的 30 秒毒发和小脑惩罚。毒针命中伯爵时仍走 {@link GameUtils#killPlayer} 的普通死亡链，
 * 所以伯爵的护盾与血月前/后免伤规则都会正常参与结算。</p>
 */
@Mixin(ToxinItem.class)
public class ToxinItemMixin {

    @Redirect(
            method = "releaseUsing",
            at = @At(value = "INVOKE", target = "Lio/wifi/starrailexpress/cca/SREPlayerPoisonComponent;setPoisonTicks(ILjava/util/UUID;)V")
    )
    private void crimsonCount$instantKillCount(SREPlayerPoisonComponent poison, int poisonTicks, UUID poisoner) {
        Player target = poison.getPlayer();
        if (target != null && target.level() != null
                && SREGameWorldComponent.KEY.get(target.level()).isRole(target, CrimsonCount.CRIMSON_COUNT)) {
            Player attacker = poisoner == null ? null : target.level().getPlayerByUUID(poisoner);
            GameUtils.killPlayer(target, true, attacker, CrimsonCountRoleData.POISON_NEEDLE_KILL);
            return;
        }
        poison.setPoisonTicks(poisonTicks, poisoner);
    }
}
