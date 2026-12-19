package org.agmas.crimsoncount;

import io.wifi.starrailexpress.api.data.RoleData;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.client.SREClient;
import io.wifi.starrailexpress.client.gui.RoleAnnouncementTexts;
import io.wifi.starrailexpress.event.client.CommonInstinctEvents;
import io.wifi.starrailexpress.game.GameUtils;
import io.wifi.starrailexpress.util.TrueFalseAndCustomResult;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.agmas.noellesroles.client.NoellesrolesClient;

/**
 * 客户端入口：HUD、血月红色滤镜、血月状态接收、复用本体 G / Y 键，以及蜘蛛形态的爬墙物理。
 */
public class CrimsonCountClient implements ClientModInitializer {

    /** 爬墙速度。 */
    public static final double CLIMB_SPEED = 0.16D;

    /** 当前是否正由蜘蛛爬墙接管物理（由 {@code SpiderClimbMixin} 置位）。 */
    public static boolean CLIMBING = false;

    private static boolean prevG;
    private static boolean prevY;
    private static boolean prevBatFlight;

    @Override
    public void onInitializeClient() {
        CrimsonCountHud.register();
        CrimsonCountBloodMoonClientFx.register();
        registerBloodMoonInstinct();

        // 开局职业介绍卡片（职业名 / 目标 / 介绍）——不注册的话卡片文本显示不出来
        RoleAnnouncementTexts.registerRoleAnnouncementText(CrimsonCount.CRIMSON_COUNT_ID,
                new RoleAnnouncementTexts.RoleAnnouncementText(CrimsonCount.CRIMSON_COUNT_ID, 0xFF8B0000));
        RoleAnnouncementTexts.registerRoleAnnouncementText(CrimsonCount.VAMPIRE_HUNTER_ID,
                new RoleAnnouncementTexts.RoleAnnouncementText(CrimsonCount.VAMPIRE_HUNTER_ID, 0xFFC8C8D2));

        ClientPlayNetworking.registerGlobalReceiver(BloodMoonStateS2CPacket.ID, (payload, context) ->
                context.client().execute(() -> BloodMoonClientState.setActive(payload.active())));

        ClientTickEvents.END_CLIENT_TICK.register(CrimsonCountClient::tickKeys);
    }

    private static void tickKeys(Minecraft client) {
        if (client.player == null || client.level == null) {
            prevG = false;
            prevY = false;
            CLIMBING = false;
            return;
        }
        SREGameWorldComponent game = SREGameWorldComponent.KEY.get(client.level);
        boolean isVampire = CrimsonCount.CRIMSON_COUNT != null
                && game.isRole(client.player, CrimsonCount.CRIMSON_COUNT);
        boolean g = NoellesrolesClient.abilityBind.isDown();
        boolean y = NoellesrolesClient.nextAbilityBind.isDown();
        if (isVampire && g && !prevG) {
            ClientPlayNetworking.send(new CrimsonCountActivateC2SPacket());
        }
        if (isVampire && y && !prevY) {
            ClientPlayNetworking.send(new CrimsonCountCycleC2SPacket());
        }
        prevG = g;
        prevY = y;

        // 离开墙面 / 结束变身时恢复重力（避免爬墙后悬空）
        if (CLIMBING && !isSpiderClimbing(client.player)) {
            client.player.setNoGravity(false);
            CLIMBING = false;
        }

        // 蝙蝠飞行结束后恢复重力 / 关掉飞行状态（避免变回人后继续贴地飘）
        boolean batFlight = isBatControlledFlight(client.player);
        if (prevBatFlight && !batFlight) {
            client.player.setNoGravity(false);
            client.player.getAbilities().flying = false;
        }
        prevBatFlight = batFlight;
    }

    /**
     * 血月期间给伯爵本人加上仅自己可见的全场透视。
     * 这里不检查 isInstinctEnabled，因此不需要先开启本能；普通的视野与隐身保护仍由本体更早的事件决定。
     */
    private static void registerBloodMoonInstinct() {
        CommonInstinctEvents.ALIVE_COMMON_BEFORE_EVENT.register((self, target, hasInstinct) -> {
            if (!(target instanceof Player targetPlayer) || targetPlayer == self
                    || self == null || SREClient.gameComponent == null
                    || !SREClient.gameComponent.isRole(self, CrimsonCount.CRIMSON_COUNT)
                    || !GameUtils.isPlayerAliveAndSurvival(self)
                    || !GameUtils.isPlayerAliveAndSurvival(targetPlayer)) {
                return TrueFalseAndCustomResult.pass();
            }
            CrimsonCountRoleData data = RoleData.getNullable(CrimsonCountRoleData.class, self);
            if (data == null || !data.bloodMoon) {
                return TrueFalseAndCustomResult.pass();
            }
            return TrueFalseAndCustomResult.custom(0xFFFFFFFF);
        });
    }

    /** 本地玩家当前是否处于「蜘蛛形态且贴着墙」的可攀爬状态。 */
    public static boolean isSpiderClimbing(Player player) {
        if (player == null || player.level() == null || !player.level().isClientSide()) {
            return false;
        }
        var opt = RoleData.getOptional(CrimsonCountRoleData.class, player);
        if (opt.isEmpty()) {
            return false;
        }
        CrimsonCountRoleData data = opt.get();
        return data.isTransformed() && data.getActiveForm() == CrimsonCountRoleData.Form.SPIDER
                && player.horizontalCollision;
    }

    /** 禁跳图里的蝙蝠：用视线方向控制飞行（普通图仍用原版飞行）。 */
    public static boolean isBatControlledFlight(Player player) {
        if (player == null || player.level() == null || !player.level().isClientSide()) {
            return false;
        }
        var opt = RoleData.getOptional(CrimsonCountRoleData.class, player);
        if (opt.isEmpty()) {
            return false;
        }
        CrimsonCountRoleData d = opt.get();
        if (!d.isTransformed() || d.getActiveForm() != CrimsonCountRoleData.Form.BAT) {
            return false;
        }
        return !SREGameWorldComponent.KEY.get(player.level()).isJumpAvailable();
    }

    /** 飞行速度：朝视线方向飞（抬头+前进=向上）。 */
    public static Vec3 flightVelocity(Player player, Vec3 input) {
        double forward = input.z;
        double strafe = input.x;
        if (Math.abs(forward) < 1.0E-4D && Math.abs(strafe) < 1.0E-4D) {
            return Vec3.ZERO;
        }
        Vec3 look = player.getLookAngle();
        double yaw = Math.toRadians(player.getYRot());
        Vec3 left = new Vec3(Math.cos(yaw), 0.0D, Math.sin(yaw));
        Vec3 dir = look.scale(forward).add(left.scale(strafe));
        if (dir.lengthSqr() < 1.0E-8D) {
            return Vec3.ZERO;
        }
        return dir.normalize().scale(0.35D);
    }

    /** 爬墙速度：朝视线方向（抬头+前进=向上爬），无输入时悬挂不动。 */
    public static Vec3 climbVelocity(Player player, Vec3 input) {
        double forward = input.z;
        double strafe = input.x;
        if (Math.abs(forward) < 1.0E-4D && Math.abs(strafe) < 1.0E-4D) {
            return Vec3.ZERO;
        }
        Vec3 look = player.getLookAngle();
        double yaw = Math.toRadians(player.getYRot());
        Vec3 left = new Vec3(Math.cos(yaw), 0.0D, Math.sin(yaw));
        Vec3 dir = look.scale(forward).add(left.scale(strafe));
        if (dir.lengthSqr() < 1.0E-8D) {
            return Vec3.ZERO;
        }
        return dir.normalize().scale(CLIMB_SPEED);
    }
}
