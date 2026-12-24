package org.agmas.extraroles;

import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.game.GameUtils;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import org.agmas.extraroles.cowboy.CowboyDuelManager;
import org.agmas.extraroles.packet.CowboyDuelC2SPacket;
import org.agmas.extraroles.packet.RouletteDevilC2SPacket;
import org.agmas.extraroles.packet.RouletteDevilStateS2CPacket;
import org.agmas.extraroles.roulette.minigame.RouletteNetworking;
import org.agmas.noellesroles.init.ModEffects;

/** 扩展模组的网络包注册。 */
public final class ExtraRolesNetworking {

    private ExtraRolesNetworking() {
    }

    public static void register() {
        PayloadTypeRegistry.playC2S().register(CowboyDuelC2SPacket.ID, CowboyDuelC2SPacket.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(CowboyDuelC2SPacket.ID, (payload, context) -> {
            ServerPlayer player = context.player();
            SREGameWorldComponent gameWorld = SREGameWorldComponent.KEY.get(player.level());
            if (!gameWorld.isSkillAvailable) {
                return;
            }
            if (player.hasEffect(ModEffects.SAFE_TIME)) {
                return;
            }
            if (!gameWorld.isRole(player, ExtraRolesRoles.COWBOY)) {
                return;
            }
            if (!GameUtils.isPlayerAliveAndSurvival(player)) {
                return;
            }
            if (payload.target() == null) {
                return;
            }
            CowboyDuelManager.start(player,
                    player.serverLevel().getServer().getPlayerList().getPlayer(payload.target()));
        });

        PayloadTypeRegistry.playC2S().register(RouletteDevilC2SPacket.ID, RouletteDevilC2SPacket.CODEC);
        PayloadTypeRegistry.playS2C().register(RouletteDevilStateS2CPacket.ID,
                RouletteDevilStateS2CPacket.CODEC);

        RouletteNetworking.register();
    }
}
