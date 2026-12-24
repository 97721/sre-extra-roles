package org.agmas.extraroles;

import net.fabricmc.api.ClientModInitializer;
import org.agmas.extraroles.client.CowboyRoleScreenExtension;
import org.agmas.extraroles.client.RouletteDevilClient;
import org.agmas.extraroles.client.RouletteDevilRoleScreenExtension;
import org.agmas.extraroles.client.roulette.RouletteClient;

/** 客户端入口。 */
public final class ExtraRolesClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        if (ExtraRolesRoles.COWBOY != null) {
            ExtraRolesRoles.COWBOY.setInventoryScreenExtensionFactory(CowboyRoleScreenExtension::new);
        }
        if (ExtraRolesRoles.ROULETTE_DEVIL != null) {
            ExtraRolesRoles.ROULETTE_DEVIL.setInventoryScreenExtensionFactory(
                    RouletteDevilRoleScreenExtension::new);
        }
        RouletteDevilClient.register();
        RouletteClient.register();
    }
}
