package org.agmas.crimsoncount;

import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.api.TMMRoles;
import io.wifi.starrailexpress.api.data.RoleData;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.event.AllowGameEnd;
import io.wifi.starrailexpress.event.AllowPlayerPunching;
import io.wifi.starrailexpress.event.OnGameStarted;
import io.wifi.starrailexpress.event.OnPlayerDeath;
import io.wifi.starrailexpress.game.GameUtils;
import io.wifi.starrailexpress.game.ShopContent;
import io.wifi.starrailexpress.index.TMMItems;
import io.wifi.starrailexpress.util.ShopEntry;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.agmas.harpymodloader.Harpymodloader;
import org.agmas.harpymodloader.events.OnGamePlayerRolesConfirm;
import org.agmas.noellesroles.commands.BroadcastCommand;
import org.agmas.noellesroles.init.ModItems;
import org.agmas.noellesroles.utils.RoleUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 深红伯爵（Crimson Count）独立扩展模组：只含「深红伯爵 + 绑定的吸血鬼猎人」。
 *
 * <p>本模组通过公开 API 注册职业、物品与网络包，<b>不修改</b> StarRailExpress 本体。
 * 运行期需要本体模组存在（依赖 id {@code starrailexpress}）。</p>
 */
public final class CrimsonCount {

    public static final String MOD_ID = "sre_crimson_count";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static final ResourceLocation CRIMSON_COUNT_ID = ResourceLocation.fromNamespaceAndPath(MOD_ID, "crimson_count");
    public static final ResourceLocation VAMPIRE_HUNTER_ID = ResourceLocation.fromNamespaceAndPath(MOD_ID, "vampire_hunter");
    public static SRERole CRIMSON_COUNT;
    public static SRERole VAMPIRE_HUNTER;
    public static Item GARLIC;

    private CrimsonCount() {
    }

    public static void init() {
        // ---- 物品 ----
        GARLIC = Registry.register(BuiltInRegistries.ITEM,
                ResourceLocation.fromNamespaceAndPath(MOD_ID, "garlic"),
                new GarlicItem(new Item.Properties().stacksTo(16)));

        // ---- 职业 ----
        CRIMSON_COUNT = TMMRoles.registerRole(new CrimsonCountRole(CRIMSON_COUNT_ID, 0xFF8B0000,
                false, false, SRERole.MoodType.FAKE, Integer.MAX_VALUE, true))
                .setRoleData(CrimsonCountRoleData::new)
                .setCanSeeCoin(true)
                .setCanAutoAddMoney(false)
                .setPassiveIncome(false)
                .setNeutrals(true)
                .setCanSeeTeammateKillerRole(false)
                .setCanUseInstinctAndNightVision(false)
                .setDefaultMax(1)
                .setDefaultEnableChance(2000)
                .setDefaultEnableNeededPlayerCount(8);

        VAMPIRE_HUNTER = TMMRoles.registerRole(new VampireHunterRole(VAMPIRE_HUNTER_ID, 0xFFC8C8D2,
                true, false, SRERole.MoodType.REAL, Integer.MAX_VALUE, true))
                .setDefaultMax(0);

        // 与吸血鬼猎人互相绑定生成（参考收割者/特警：双向 occupationRole + 写入前必定补齐配对）
        Harpymodloader.addOccupationRole(CRIMSON_COUNT, VAMPIRE_HUNTER);
        Harpymodloader.addOccupationRole(VAMPIRE_HUNTER, CRIMSON_COUNT);
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            Harpymodloader.addOccupationRole(CRIMSON_COUNT, VAMPIRE_HUNTER);
            Harpymodloader.addOccupationRole(VAMPIRE_HUNTER, CRIMSON_COUNT);
            // 在服务器启动时才挂接，确保排在卡牌系统等同样修改身份表的监听器之后
            if (!roleConfirmHookRegistered) {
                OnGamePlayerRolesConfirm.EVENT.register(CrimsonCount::onRolesConfirm);
                roleConfirmHookRegistered = true;
            }
            LOGGER.info("[sre_crimson_count] occupation binding {} <-> {}",
                    CRIMSON_COUNT.identifier(), VAMPIRE_HUNTER.identifier());
        });

        // 商店（E 键）：中立职业默认没有商品，这里只上架撬棍
        ShopContent.customEntries.put(CRIMSON_COUNT_ID, java.util.List.of(
                new ShopEntry(TMMItems.CROWBAR.getDefaultInstance(), 35, ShopEntry.Type.TOOL)));

        // ---- 网络包 ----
        PayloadTypeRegistry.playC2S().register(CrimsonCountCycleC2SPacket.ID, CrimsonCountCycleC2SPacket.CODEC);
        PayloadTypeRegistry.playC2S().register(CrimsonCountActivateC2SPacket.ID, CrimsonCountActivateC2SPacket.CODEC);
        PayloadTypeRegistry.playS2C().register(BloodMoonStateS2CPacket.ID, BloodMoonStateS2CPacket.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(CrimsonCountCycleC2SPacket.ID, (payload, context) ->
                context.server().execute(() -> {
                    CrimsonCountRoleData data = RoleData.getNullable(CrimsonCountRoleData.class, context.player());
                    if (data != null) {
                        data.cycleForm();
                    }
                }));
        ServerPlayNetworking.registerGlobalReceiver(CrimsonCountActivateC2SPacket.ID, (payload, context) ->
                context.server().execute(() -> {
                    CrimsonCountRoleData data = RoleData.getNullable(CrimsonCountRoleData.class, context.player());
                    if (data != null) {
                        data.useAbility();
                    }
                }));

        // ---- 事件 ----
        CrimsonCountRoleData.registerEvents();
        OnPlayerDeath.EVENT.register(CrimsonCount::onHunterDeath);
        // 变身后的伯爵要用左键放形态技能：放行「可击打」，否则本体 attack 不会调 leftClickEntity
        AllowPlayerPunching.EVENT.register(player -> {
            CrimsonCountRoleData data = RoleData.getNullable(CrimsonCountRoleData.class, player);
            return data != null && data.isTransformed();
        });
        // 伯爵存活时锁普通胜负（像纵火犯）：KILLERS / PASSENGERS 不结算，TIME 等其它照常
        AllowGameEnd.EVENT_END.register((level, winStatus, looseEnds) -> {
            if (looseEnds) {
                return GameUtils.WinStatus.NOT_MODIFY;
            }
            if (winStatus != GameUtils.WinStatus.KILLERS && winStatus != GameUtils.WinStatus.PASSENGERS) {
                return GameUtils.WinStatus.NOT_MODIFY;
            }
            if (CRIMSON_COUNT == null) {
                return GameUtils.WinStatus.NOT_MODIFY;
            }
            SREGameWorldComponent game = SREGameWorldComponent.KEY.get(level);
            for (ServerPlayer p : level.players()) {
                if (game.isRole(p, CRIMSON_COUNT) && GameUtils.isPlayerAliveAndSurvival(p)) {
                    LOGGER.info("[sre_crimson_count] locked game end: winStatus={}, crimson count alive",
                            winStatus);
                    return GameUtils.WinStatus.NONE;
                }
            }
            LOGGER.info("[sre_crimson_count] AllowGameEnd: winStatus={}, no alive crimson count", winStatus);
            return GameUtils.WinStatus.NOT_MODIFY;
        });
        // 阳光灼烧不致命：火焰伤害不能把伯爵打到 1 血以下
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayer victim
                    && source.is(net.minecraft.world.damagesource.DamageTypes.ON_FIRE)) {
                CrimsonCountRoleData data = RoleData.getNullable(CrimsonCountRoleData.class, victim);
                if (data != null && data.sunBurning) {
                    return victim.getHealth() - amount > 1.0F;
                }
            }
            return true;
        });
        OnGameStarted.EVENT.register(CrimsonCount::scheduleBroadcast);
        ServerTickEvents.END_SERVER_TICK.register(server -> tickBroadcast());
        // 中途加入的玩家也要收到当前血月滤镜状态
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer joining = handler.getPlayer();
            if (!(joining.level() instanceof ServerLevel level)) {
                return;
            }
            SREGameWorldComponent game = SREGameWorldComponent.KEY.get(level);
            if (!game.isRunning()) {
                return;
            }
            for (ServerPlayer p : level.players()) {
                if (!game.isRole(p, CRIMSON_COUNT) || !GameUtils.isPlayerAliveAndSurvival(p)) {
                    continue;
                }
                CrimsonCountRoleData data = RoleData.getNullable(CrimsonCountRoleData.class, p);
                if (data != null && data.bloodMoon) {
                    ServerPlayNetworking.send(joining, new BloodMoonStateS2CPacket(true));
                    return;
                }
            }
        });

        LOGGER.info("[sre_crimson_count] roles registered: {}", CRIMSON_COUNT.identifier());
    }

    /**
     * 在身份表写入前补齐配对：如果分配结果里只有一方，直接把一名原本会是平民的玩家
     * 改成另一方，让他以该职业身份开局；不做局内转职。
     */
    private static void onRolesConfirm(ServerLevel level, Map<Player, SRERole> roleAssignments) {
        if (CRIMSON_COUNT == null || VAMPIRE_HUNTER == null
                || roleAssignments == null || roleAssignments.isEmpty()) {
            return;
        }
        Player countPlayer = null;
        Player hunterPlayer = null;
        for (Map.Entry<Player, SRERole> entry : roleAssignments.entrySet()) {
            SRERole role = entry.getValue();
            if (role != null && RoleUtils.compareRole(role, CRIMSON_COUNT)) {
                countPlayer = entry.getKey();
            } else if (role != null && RoleUtils.compareRole(role, VAMPIRE_HUNTER)) {
                hunterPlayer = entry.getKey();
            }
        }
        boolean hasCount = countPlayer != null;
        boolean hasHunter = hunterPlayer != null;
        if (hasCount == hasHunter) {
            return;
        }
        Player exclude = hasCount ? countPlayer : hunterPlayer;
        Player target = pickReplaceable(roleAssignments, exclude);
        if (target == null) {
            LOGGER.warn("[sre_crimson_count] pairing failed before assignment: no replaceable civilian for {}",
                    hasCount ? "vampire_hunter" : "crimson_count");
            return;
        }
        SRERole missing = hasCount ? VAMPIRE_HUNTER : CRIMSON_COUNT;
        roleAssignments.put(target, missing);
        LOGGER.info("[sre_crimson_count] bound pair assigned before role write: {} -> {}",
                target.getName().getString(), missing.identifier());
    }

    private static Player pickReplaceable(Map<Player, SRERole> roleAssignments, Player exclude) {
        Player fallback = null;
        for (Map.Entry<Player, SRERole> entry : roleAssignments.entrySet()) {
            Player player = entry.getKey();
            if (player == exclude) {
                continue;
            }
            SRERole role = entry.getValue();
            if (role != null && (RoleUtils.compareRole(role, CRIMSON_COUNT)
                    || RoleUtils.compareRole(role, VAMPIRE_HUNTER))) {
                continue;
            }
            if (isDefaultCivilian(role)) {
                return player;
            }
            if (fallback == null && role != null && role.isInnocent() && !role.isVigilanteTeam()) {
                fallback = player;
            }
        }
        return fallback;
    }

    private static boolean isDefaultCivilian(SRERole role) {
        if (role == null) {
            return true;
        }
        if (role == TMMRoles.CIVILIAN) {
            return true;
        }
        ResourceLocation id = role.identifier();
        ResourceLocation civilianId = TMMRoles.CIVILIAN == null ? null : TMMRoles.CIVILIAN.identifier();
        return id != null && id.equals(civilianId);
    }

    /**
     * 吸血鬼猎人死亡时，把身上的毒针和洋葱交给一名随机存活的平民（与医生道具继承同一套规则：
     * 从原背包取出，避免掉落复制；只交给存活平民）。
     */
    private static void onHunterDeath(Player victim, ResourceLocation deathReason) {
        if (!(victim instanceof ServerPlayer sp)) {
            return;
        }
        SREGameWorldComponent game = SREGameWorldComponent.KEY.get(sp.level());
        if (!game.isRole(sp, VAMPIRE_HUNTER)) {
            return;
        }

        List<ItemStack> inherited = new ArrayList<>();
        for (int i = 0; i < sp.getInventory().getContainerSize(); i++) {
            ItemStack stack = sp.getInventory().getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.is(ModItems.TOXIN) || stack.is(GARLIC)) {
                inherited.add(stack.copy());
                sp.getInventory().setItem(i, ItemStack.EMPTY);
            }
        }
        if (inherited.isEmpty()) {
            return;
        }

        List<ServerPlayer> candidates = new ArrayList<>();
        for (ServerPlayer p : sp.serverLevel().players()) {
            if (p == sp || !GameUtils.isPlayerAliveAndSurvival(p)) {
                continue;
            }
            SRERole role = game.getRole(p);
            if (role != null && role.isInnocent()) {
                candidates.add(p);
            }
        }
        if (candidates.isEmpty()) {
            return;
        }
        ServerPlayer target = candidates.get(sp.getRandom().nextInt(candidates.size()));
        for (ItemStack item : inherited) {
            target.addItem(item);
        }
        target.displayClientMessage(Component
                .translatable("message.noellesroles.vampire_hunter.items_inherited", sp.getName().getString())
                .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD), true);
    }

    private static boolean roleConfirmHookRegistered = false;
    private static ServerLevel pendingBroadcastLevel;
    private static int pendingBroadcastTicks = -1;

    /** 安全时间结束（默认 30 秒）后再播报「蝙蝠预示着今夜有血月降临」。 */
    private static void scheduleBroadcast(ServerLevel level) {
        if (CRIMSON_COUNT == null) {
            return;
        }
        SREGameWorldComponent game = SREGameWorldComponent.KEY.get(level);
        boolean present = false;
        for (ServerPlayer p : level.players()) {
            if (game.isRole(p, CRIMSON_COUNT)) {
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
                    .translatable("message.noellesroles.crimson_count.entry").withStyle(ChatFormatting.DARK_RED));
        }
    }

    /** 广播血月滤镜开关；伯爵死亡或角色被移除时用 false 让客户端清掉红色滤镜。 */
    public static void sendBloodMoonState(ServerLevel level, boolean active) {
        for (ServerPlayer p : level.players()) {
            ServerPlayNetworking.send(p, new BloodMoonStateS2CPacket(active));
        }
    }
}
