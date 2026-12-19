package org.agmas.redpriest;

import io.wifi.starrailexpress.api.NormalRole;
import io.wifi.starrailexpress.game.ShopContent;
import io.wifi.starrailexpress.util.ShopEntry;
import net.minecraft.resources.ResourceLocation;
import org.agmas.noellesroles.init.ModItems;

import java.util.ArrayList;
import java.util.List;

/**
 * 绾㈢キ鍙革紙Red Priest锛夆€斺€?鏉€鎵嬮樀钀ワ紝褰╄泲瑙掕壊銆? *
 * <p>鍗犵敤涓や釜鏉€鎵嬩綅锛屽彧鑳藉湪浼氳鍥惧埛鏂帮紝鎷ユ湁鏉€鎵嬬殑涓€鍒囩壒鎬э紙鍋囦换鍔?蹇冩儏绛夛級銆? * 鎷ユ湁鏅€氭潃鎵嬪晢搴楋紝骞堕澶栦笂鏋朵竴鎶婇湴寮规灙銆?/p>
 */
public class RedPriestRole extends NormalRole {

    public RedPriestRole(ResourceLocation identifier, int color, MoodType moodType, int maxSprintTime,
            boolean canSeeTime) {
        super(identifier, color, false, true, moodType, maxSprintTime, canSeeTime);
    }

    @Override
    public List<ShopEntry> getShopEntries() {
        // 普通杀手商店（不再额外上架霰弹枪）
        return new ArrayList<>(ShopContent.getDefaultKnifeEntries());
    }
}
