package org.agmas.extraroles;

import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.ResourceLocation;
import org.agmas.extraroles.cowboy.CowboyDuelManager;
import org.agmas.extraroles.roulette.RouletteDevilRole;
import org.agmas.extraroles.roulette.RouletteDevilSessions;
import org.agmas.extraroles.roulette.minigame.RouletteSupply;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 西部牛仔（Cowboy）与轮盘恶魔（Roulette Devil）独立扩展模组入口。
 *
 * <p>本模组只把这两个职业及其配套内容从 RicordRailExpress 移植到
 * StarRailExpress 4.5.0 平台，不修改本体模组。</p>
 */
public final class ExtraRolesAddon implements ModInitializer {

    public static final String MOD_ID = "sre_cowboy_roulette_devil";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ExtraRolesEffects.init();
        ExtraRolesItems.init();
        ExtraRolesBlocks.init();
        ExtraRolesRoles.init();

        ExtraRolesNetworking.register();
        RouletteSupply.register();

        RouletteDevilRole.register();
        RouletteDevilSessions.registerNetworking();
        CowboyDuelManager.register();

        LOGGER.info("[sre_cowboy_roulette_devil] roles registered: cowboy={}, roulette_devil={}",
                ExtraRolesRoles.COWBOY == null ? "<missing>" : ExtraRolesRoles.COWBOY.identifier(),
                ExtraRolesRoles.ROULETTE_DEVIL == null ? "<missing>" : ExtraRolesRoles.ROULETTE_DEVIL.identifier());
    }
}
