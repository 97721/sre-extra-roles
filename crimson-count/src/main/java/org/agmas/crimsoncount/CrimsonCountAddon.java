package org.agmas.crimsoncount;

import net.fabricmc.api.ModInitializer;

/**
 * 深红伯爵独立扩展模组入口。
 */
public class CrimsonCountAddon implements ModInitializer {

    @Override
    public void onInitialize() {
        CrimsonCount.init();
        CrimsonCount.LOGGER.info("[sre_crimson_count] addon initialized");
    }
}
