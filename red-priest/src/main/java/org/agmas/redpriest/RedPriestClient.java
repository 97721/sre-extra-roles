package org.agmas.redpriest;

import io.wifi.starrailexpress.api.data.RoleData;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.client.gui.screen.ingame.LimitedInventoryScreen;
import io.wifi.starrailexpress.game.GameUtils;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.agmas.noellesroles.client.NoellesrolesClient;

/**
 * 红祭司客户端：注册背包头像扩展、G/Y 技能键、幻视状态与战栗粒子。
 */
public class RedPriestClient implements ClientModInitializer {

    private static boolean prevG;
    private static boolean prevY;
    private static boolean prevE;
    private static boolean localSecondSkill = false;
    private static long hallucinationUntil = 0;

    /** 本地客户端是否处于幻视（只有被标记的可怜者会收到这个状态）。 */
    public static boolean isHallucinating() {
        return System.currentTimeMillis() < hallucinationUntil;
    }

    public static void setHallucinating(int durationTicks) {
        long until = System.currentTimeMillis() + durationTicks * 50L;
        hallucinationUntil = Math.max(hallucinationUntil, until);
    }

    @Override
    public void onInitializeClient() {
        RedPriestAddon.RED_PRIEST.setInventoryScreenExtensionFactory(RedPriestRoleScreenExtension::new);
        io.wifi.starrailexpress.client.gui.RoleAnnouncementTexts.registerRoleAnnouncementText(
                RedPriestAddon.RED_PRIEST_ID,
                new io.wifi.starrailexpress.client.gui.RoleAnnouncementTexts.RoleAnnouncementText(
                        RedPriestAddon.RED_PRIEST_ID, 0xFFB00020));
        ClientPlayNetworking.registerGlobalReceiver(RedPriestHallucinationS2CPacket.ID, (payload, context) ->
                context.client().execute(() -> setHallucinating(payload.durationTicks())));
        RedPriestHud.register();
        ClientTickEvents.END_CLIENT_TICK.register(RedPriestClient::tick);
    }

    private static void tick(Minecraft client) {
        if (client.player == null || client.level == null) {
            prevG = false;
            prevY = false;
            prevE = false;
            localSecondSkill = false;
            return;
        }
        // 战栗粒子：只在可怜者自己的客户端显示
        if (isHallucinating() && client.level.getGameTime() % 4 == 0) {
            var p = client.player;
            client.level.addParticle(net.minecraft.core.particles.ParticleTypes.ANGRY_VILLAGER,
                    p.getX() + (p.getRandom().nextDouble() - 0.5) * 0.6,
                    p.getY() + 1.0 + p.getRandom().nextDouble() * 0.6,
                    p.getZ() + (p.getRandom().nextDouble() - 0.5) * 0.6,
                    0.0, 0.02, 0.0);
        }
        SREGameWorldComponent game = SREGameWorldComponent.KEY.get(client.level);
        boolean isPriest = RedPriestAddon.RED_PRIEST != null
                && game.isRole(client.player, RedPriestAddon.RED_PRIEST);
        if (!isPriest) {
            prevG = false;
            prevY = false;
            prevE = false;
            localSecondSkill = false;
            return;
        }
        // 死亡或对局结束后不再发送技能包（服务端同样会校验）
        if (!game.isRunning() || !GameUtils.isPlayerAliveAndSurvival(client.player)) {
            prevG = false;
            prevY = false;
            prevE = false;
            return;
        }
        RedPriestRoleData data = RoleData.getNullable(RedPriestRoleData.class, client.player);
        boolean g = NoellesrolesClient.abilityBind.isDown();
        boolean y = NoellesrolesClient.nextAbilityBind.isDown();
        if (y && !prevY) {
            localSecondSkill = !localSecondSkill;
            ClientPlayNetworking.send(new RedPriestSkillC2SPacket(0));
            RedPriestAddon.LOGGER.info("[sre_red_priest] Y pressed, localSecond={}, roleData={}",
                    localSecondSkill, data != null);
        }
        if (g && !prevG) {
            boolean second = localSecondSkill;
            RedPriestAddon.LOGGER.info("[sre_red_priest] G pressed, second={}, roleData={}", second, data != null);
            if (second) {
                // 终极战争已改用 E 打开玩家 UI
                client.player.displayClientMessage(Component
                        .translatable("message.noellesroles.red_priest.use_e")
                        .withStyle(ChatFormatting.DARK_RED), true);
            } else {
                ClientPlayNetworking.send(new RedPriestSkillC2SPacket(1));
            }
        }
        // 终极战争：按 E 打开玩家 UI（即使原版在会议期间拦截背包键，这里也能打开）
        boolean e = client.options.keyInventory.isDown();
        if (localSecondSkill && e && !prevE && client.screen == null) {
            client.setScreen(new LimitedInventoryScreen(client.player));
        }
        prevE = e;
        prevG = g;
        prevY = y;
    }
}
