package org.agmas.crimsoncount;

import io.wifi.starrailexpress.api.NormalRole;
import io.wifi.starrailexpress.api.data.RoleData;
import io.wifi.starrailexpress.util.ShopEntry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.agmas.noellesroles.content.item.ToxinShopEntry;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * 吸血鬼猎人（Vampire Hunter）—— 平民阵营，与深红伯爵绑定生成。
 *
 * <p>可捡枪；开局空手，商店出售毒针（120 金币）与洋葱（100 金币）。
 * 毒针命中深红伯爵时立即以毒针死因结算；命中其他玩家仍按原本的 30 秒毒发处理，
 * 误杀平民会触发小脑惩罚。洋葱右键令附近 5 格的伯爵失明 4 秒，也可按 Q 投掷。
 * 猎人死亡时，身上的毒针和洋葱会交给随机一名存活平民。</p>
 */
public class VampireHunterRole extends NormalRole {

    public static final int TOXIN_PRICE = 120;
    public static final int GARLIC_PRICE = 100;

    public VampireHunterRole(ResourceLocation identifier, int color, boolean isInnocent, boolean canUseKiller,
            MoodType moodType, int maxSprintTime, boolean canSeeTime) {
        super(identifier, color, isInnocent, canUseKiller, moodType, maxSprintTime, canSeeTime);
    }

    @Override
    public boolean allowDeath(Player victim, @Nullable Player killer, ResourceLocation deathReason, boolean spawnBody) {
        // 决战前：伯爵对吸血鬼猎人造成不了伤害（无视伯爵的攻击）
        if (killer != null) {
            CrimsonCountRoleData countData = RoleData.getNullable(CrimsonCountRoleData.class, killer);
            if (countData != null && countData.bloodMoon && !countData.finalDuel) {
                return false;
            }
        }
        return super.allowDeath(victim, killer, deathReason, spawnBody);
    }

    /** Q 键（掉落键）投掷洋葱：命中视线内的伯爵。 */
    @Override
    public InteractionResult onDropItem(Player player, ItemStack stack) {
        if (player instanceof ServerPlayer sp) {
            if (stack.is(CrimsonCount.GARLIC)) {
                CrimsonCountRoleData.throwGarlic(sp);
                if (!sp.isCreative()) {
                    stack.shrink(1);
                }
                return InteractionResult.FAIL;
            }
        }
        return super.onDropItem(player, stack);
    }

    /** 取消开局物品。 */
    @Override
    public List<ItemStack> getDefaultItems() {
        return List.of();
    }

    @Override
    public List<ShopEntry> getShopEntries() {
        List<ShopEntry> shop = new ArrayList<>();
        shop.add(new ToxinShopEntry(TOXIN_PRICE));
        shop.add(new ShopEntry(CrimsonCount.GARLIC.getDefaultInstance(), GARLIC_PRICE, ShopEntry.Type.TOOL));
        return shop;
    }
}
