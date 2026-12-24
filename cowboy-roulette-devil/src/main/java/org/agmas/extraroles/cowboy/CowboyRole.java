package org.agmas.extraroles.cowboy;

import io.wifi.starrailexpress.api.NormalRole;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.util.ShopEntry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.agmas.noellesroles.init.ModItems;
import org.jetbrains.annotations.NotNull;

/**
 * 西部牛仔（警长阵营）。
 * - 初始武器：一把左轮手枪（死亡时掉落）。
 * - 用枪误杀平民时，牛仔自身死亡（由本体小脑惩罚处理）。
 * - 商店：雪茄（20 金币，抽一口获得 5 秒速度 I，30 秒冷却）。
 * - 背包界面中可选人发起决斗。
 */
public class CowboyRole extends NormalRole {

    public CowboyRole(ResourceLocation identifier) {
        super(identifier, 0x8B4513, true, false, SRERole.MoodType.REAL,
                io.wifi.starrailexpress.api.TMMRoles.CIVILIAN.getMaxSprintTime(), false);
    }

    @Override
    public List<ItemStack> getDefaultItems() {
        List<ItemStack> items = new ArrayList<>();
        items.add(io.wifi.starrailexpress.index.TMMItems.REVOLVER.getDefaultInstance());
        return items;
    }

    @Override
    public List<ShopEntry> getShopEntries() {
        ArrayList<ShopEntry> shop = new ArrayList<>();
        var cigar = CowboyDuelManager.cigarItem();
        if (cigar != null) {
            shop.add(new ShopEntry(cigar.getDefaultInstance(), 20, ShopEntry.Type.TOOL) {
                @Override
                public boolean canBuy(@NotNull net.minecraft.world.entity.player.Player player) {
                    // 背包里只能有一个雪茄：已经有了就不给买
                    return !CowboyDuelManager.hasCigar(player);
                }
            });
        }
        return shop;
    }

    @Override
    public void onInit(MinecraftServer server, ServerPlayer player) {
        super.onInit(server, player);
        CowboyRoleData data = CowboyRoleData.get(player);
        if (data != null) {
            data.reset();
        }
    }
}
