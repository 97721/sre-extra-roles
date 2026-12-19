package org.agmas.redpriest;

import io.wifi.starrailexpress.api.InstinctType;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.api.TMMRoles;
import io.wifi.starrailexpress.api.data.RoleData;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.event.OnGameStarted;
import io.wifi.starrailexpress.game.GameUtils;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.agmas.noellesroles.commands.BroadcastCommand;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 红祭司（Red Priest）独立扩展模组。
 */
public final class RedPriestAddon implements ModInitializer {

    public static final String MOD_ID = "sre_red_priest";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static final ResourceLocation RED_PRIEST_ID = ResourceLocation.fromNamespaceAndPath(MOD_ID, "red_priest");
    public static SRERole RED_PRIEST;

    @Override
    public void onInitialize() {
        RED_PRIEST = TMMRoles.registerRole(new RedPriestRole(RED_PRIEST_ID, 0xFFB00020,
                SRERole.MoodType.FAKE, Integer.MAX_VALUE, true))
                .setRoleData(RedPriestRoleData::new)
                .setOccupiedRoleCount(2)
                .setDefaultMax(1)
                .setDefaultEnableChance(1000)
                .setDefaultEnableNeededPlayerCount(12)
                .setCanBeRandomedByOtherRoles(false)
                .setCanSpawnInMap((mapName, settings) -> settings != null && settings.meetingEnabled);
        // 红祭司看出去的透视：可怜者 = 蓝色，其他 = 默认
        InstinctType pitifulBlue = InstinctType.customWithFunction((self, target, selfRole, targetRole) -> {
            RedPriestRoleData data = RoleData.getNullable(RedPriestRoleData.class, self);
            if (data != null && target != null && data.isPitiful(target.getUUID())) {
                return InstinctType.custom(0xFF3366FF);
            }
            return InstinctType.DEFAULT;
        });
        RED_PRIEST.setInstinctType(pitifulBlue, pitifulBlue);
        // 只有杀手队友看红祭司时才是彩色透视；其他职业看不到红祭司的透视框
        InstinctType beSeen = InstinctType.customWithFunction((self, target, selfRole, targetRole) -> {
            if (selfRole == null || !selfRole.isKillerTeam()) {
                return InstinctType.NONE;
            }
            int hue = (int) ((System.currentTimeMillis() / 40) % 360);
            int rgb = java.awt.Color.HSBtoRGB(hue / 360f, 1f, 1f) & 0xFFFFFF;
            return InstinctType.custom(0xFF000000 | rgb);
        });
        RED_PRIEST.setBeSeenInstinctType(beSeen, beSeen);

        PayloadTypeRegistry.playC2S().register(RedPriestSkillC2SPacket.ID, RedPriestSkillC2SPacket.CODEC);
        PayloadTypeRegistry.playC2S().register(RedPriestSelectC2SPacket.ID, RedPriestSelectC2SPacket.CODEC);
        PayloadTypeRegistry.playS2C().register(RedPriestHallucinationS2CPacket.ID,
                RedPriestHallucinationS2CPacket.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(RedPriestSkillC2SPacket.ID, (payload, context) ->
                context.server().execute(() -> {
                    ServerPlayer player = context.player();
                    RedPriestRoleData data = RoleData.getNullable(RedPriestRoleData.class, player);
                    if (data == null) {
                        player.displayClientMessage(Component
                                .translatable("message.noellesroles.red_priest.not_priest")
                                .withStyle(ChatFormatting.DARK_RED), false);
                        return;
                    }
                    if (!canUseSkills(player)) {
                        return;
                    }
                    if (payload.action() == 0) {
                        data.toggleSkill();
                    } else {
                        data.useJudgment();
                    }
                }));
        ServerPlayNetworking.registerGlobalReceiver(RedPriestSelectC2SPacket.ID, (payload, context) ->
                context.server().execute(() -> {
                    ServerPlayer player = context.player();
                    RedPriestRoleData data = RoleData.getNullable(RedPriestRoleData.class, player);
                    if (data == null) {
                        player.displayClientMessage(Component
                                .translatable("message.noellesroles.red_priest.not_priest")
                                .withStyle(ChatFormatting.DARK_RED), false);
                        return;
                    }
                    if (!canUseSkills(player)) {
                        return;
                    }
                    ServerPlayer target = context.server().getPlayerList().getPlayer(payload.target());
                    if (target == null) {
                        return;
                    }
                    if (data.isSecondSkill()) {
                        data.useUltimate(target);
                    } else {
                        data.markPitiful(target);
                    }
                }));

        OnGameStarted.EVENT.register(RedPriestAddon::scheduleBroadcast);
        ServerTickEvents.END_SERVER_TICK.register(server -> tickBroadcast());
        LOGGER.info("[sre_red_priest] role registered: {}", RED_PRIEST.identifier());
    }

    /** 技能包必须由存活且处于进行中对局的红祭司发送。 */
    private static boolean canUseSkills(ServerPlayer player) {
        return SREGameWorldComponent.KEY.get(player.level()).isRunning()
                && GameUtils.isPlayerAliveAndSurvival(player);
    }

    private static ServerLevel pendingBroadcastLevel;
    private static int pendingBroadcastTicks = -1;

    /** 安全时间结束（默认 30 秒）后再播报「有人脸上洋溢着苍白的微笑」。 */
    private static void scheduleBroadcast(ServerLevel level) {
        if (RED_PRIEST == null) {
            return;
        }
        SREGameWorldComponent game = SREGameWorldComponent.KEY.get(level);
        boolean present = false;
        for (ServerPlayer p : level.players()) {
            if (game.isRole(p, RED_PRIEST)) {
                present = true;
                break;
            }
        }
        if (!present) {
            return;
        }
        pendingBroadcastLevel = level;
        pendingBroadcastTicks = 30 * 20;
    }

    private static void tickBroadcast() {
        if (pendingBroadcastTicks <= 0) {
            return;
        }
        pendingBroadcastTicks--;
        if (pendingBroadcastTicks == 0 && pendingBroadcastLevel != null) {
            broadcastAll(pendingBroadcastLevel);
            pendingBroadcastLevel = null;
        }
    }

    private static void broadcastAll(ServerLevel level) {
        for (ServerPlayer p : level.players()) {
            BroadcastCommand.BroadcastMessage(p, Component
                    .translatable("message.noellesroles.red_priest.entry").withStyle(ChatFormatting.DARK_RED));
        }
    }
}
