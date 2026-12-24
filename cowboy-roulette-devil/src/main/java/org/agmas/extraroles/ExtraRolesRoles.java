package org.agmas.extraroles;

import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.api.TMMRoles;
import net.minecraft.resources.ResourceLocation;
import org.agmas.extraroles.cowboy.CowboyRole;
import org.agmas.extraroles.cowboy.CowboyRoleData;
import org.agmas.extraroles.roulette.RouletteDevilRole;

/**
 * 扩展职业定义。
 *
 * <p>职业 ID 使用扩展模组自己的命名空间，路径与本体版本保持一致，
 * 这样公告、目标、角色介绍等按 path 查询的翻译键可以原样复用。</p>
 */
public final class ExtraRolesRoles {

    public static final ResourceLocation COWBOY_ID = ExtraRolesAddon.id("niuzai_juedouba");
    public static final ResourceLocation ROULETTE_DEVIL_ID = ExtraRolesAddon.id("roulette_devil");

    public static SRERole COWBOY;
    public static SRERole ROULETTE_DEVIL;

    private ExtraRolesRoles() {
    }

    public static void init() {
        if (COWBOY != null) {
            return;
        }
        COWBOY = TMMRoles.registerRole(new CowboyRole(COWBOY_ID))
                .setRoleData(CowboyRoleData::new)
                .setVigilanteTeam(true)
                .setCanPickUpRevolver(true)
                .setCanAutoAddMoney(true);
        ROULETTE_DEVIL = TMMRoles.registerRole(new RouletteDevilRole(ROULETTE_DEVIL_ID))
                .setDefaultEnableChance(3000);
    }
}
