package org.agmas.crimsoncount;

import io.wifi.starrailexpress.api.CustomWinnerRoleInterface;
import io.wifi.starrailexpress.api.NormalRole;
import io.wifi.starrailexpress.api.data.RoleData;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.cca.SREPlayerShopComponent;
import io.wifi.starrailexpress.game.GameUtils.WinStatus;
import io.wifi.starrailexpress.index.TMMItems;
import io.wifi.starrailexpress.util.ShopEntry;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/**
 * 深红伯爵（Crimson Count）—— 中立·独立胜利。
 *
 * <p>血月前只有毒针能杀死伯爵（环境伤害除外）；血月后任何武器都能击杀，但在与吸血鬼猎人决战前
 * 伯爵无视猎人的伤害。击杀猎人即完成独立胜利。</p>
 *
 * <p>注意：本类刻意用 {@link NormalRole} 的布尔构造器 + {@link CustomWinnerRoleInterface}，
 * 而不是 4.5.0 才有的 {@code CustomWinnerRole(RoleTeam,...)} 构造器，以兼容 StarRailExpress 4.4.0。</p>
 */
public class CrimsonCountRole extends NormalRole implements CustomWinnerRoleInterface {

    public CrimsonCountRole(ResourceLocation identifier, int color, boolean isInnocent, boolean canUseKiller,
            MoodType moodType, int maxSprintTime, boolean canSeeTime) {
        super(identifier, color, isInnocent, canUseKiller, moodType, maxSprintTime, canSeeTime);
    }

    @Override
    public boolean allowDeath(Player victim, @Nullable Player killer, ResourceLocation deathReason, boolean spawnBody) {
        if (!(victim instanceof ServerPlayer sp)) {
            return true;
        }
        CrimsonCountRoleData data = RoleData.getNullable(CrimsonCountRoleData.class, sp);
        if (data == null) {
            return true;
        }
        // 血月前：玩家伤害只有毒针能杀伯爵；环境伤害（无凶手）照样致死
        if (!data.bloodMoon) {
            return killer == null || CrimsonCountRoleData.POISON_NEEDLE_KILL.equals(deathReason);
        }
        // 血月后、决战前：无视吸血鬼猎人的伤害
        if (!data.finalDuel && killer != null) {
            SREGameWorldComponent game = SREGameWorldComponent.KEY.get(killer.level());
            if (game.isRole(killer, CrimsonCount.VAMPIRE_HUNTER)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void onDeath(Player victim, boolean spawnBody, @Nullable Player killer, ResourceLocation deathReason,
            boolean forceDeath) {
        if (victim instanceof ServerPlayer sp) {
            CrimsonCountRoleData data = RoleData.getNullable(CrimsonCountRoleData.class, sp);
            if (data != null && data.bloodMoon) {
                data.reviveBloodMoonDeaths(sp);
                // 伯爵在血月中死亡后，血月结束，通知所有客户端关掉红色滤镜
                data.endBloodMoon();
            }
        }
    }

    @Override
    public WinStatus checkWin(ServerPlayer player, WinStatus winStatus) {
        // 伯爵存活时锁普通胜负（KILLERS / PASSENGERS）；真正的胜负由 RoleData 在击杀猎人时触发
        if (winStatus == WinStatus.KILLERS || winStatus == WinStatus.PASSENGERS) {
            return WinStatus.NONE;
        }
        return WinStatus.NOT_MODIFY;
    }

    /** 变身期间左键：狼扑击 / 蝙蝠隐身 / 蜘蛛禁锢。 */
    @Override
    public InteractionResult leftClickEntity(Player player, Entity victim) {
        if (player instanceof ServerPlayer sp) {
            CrimsonCountRoleData data = RoleData.getNullable(CrimsonCountRoleData.class, sp);
            if (data != null && data.isTransformed()) {
                data.onLeftClick(victim);
                return InteractionResult.CONSUME;
            }
        }
        return InteractionResult.PASS;
    }

    /** 商店（E 键）：只卖撬棍。 */
    @Override
    public List<ShopEntry> getShopEntries() {
        return List.of(new ShopEntry(TMMItems.CROWBAR.getDefaultInstance(), 35, ShopEntry.Type.TOOL));
    }

    /** 中立职业无法自动获得金币，完成任务获得 50 金币。 */
    @Override
    public void onFinishQuest(Player player, String quest) {
        super.onFinishQuest(player, quest);
        if (player instanceof ServerPlayer sp) {
            SREPlayerShopComponent.KEY.get(sp).addToBalance(50);
            sp.displayClientMessage(net.minecraft.network.chat.Component
                    .translatable("message.noellesroles.crimson_count.task_coin")
                    .withStyle(net.minecraft.ChatFormatting.GOLD), true);
        }
    }
}
