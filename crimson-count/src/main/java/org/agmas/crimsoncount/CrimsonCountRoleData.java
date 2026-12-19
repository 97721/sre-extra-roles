package org.agmas.crimsoncount;

import io.wifi.starrailexpress.api.data.RoleDataContext;
import io.wifi.starrailexpress.api.impl.SimpleRoleData;
import io.wifi.starrailexpress.cca.SREArmorPlayerComponent;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.disguise.EntityDisguise;
import io.wifi.starrailexpress.game.GameUtils;
import io.wifi.starrailexpress.index.TMMItems;
import io.wifi.starrailexpress.util.SRENetworkMessageUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.agmas.noellesroles.init.ModEffects;
import org.agmas.noellesroles.utils.RoleUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;

/**
 * 深红伯爵（Crimson Count）的中立·独立胜利数据。
 *
 * <p>核心循环：
 * <ul>
 *   <li>血月前：按 G 靠近玩家吸取血液（20 秒冷却，同一玩家 30 秒），被吸者失明 2 秒并逐次叠加缓慢/虚弱，
 *       同一玩家被吸超过 4 次直接死亡；吸食总数达到在场人数的一半即触发血月。</li>
 *   <li>血月：开局清空护盾；获得速度 II 与一把无冷却、永久耐久的刀，并自身发光（全场玩家都能看到伯爵的轮廓），同时伯爵本人透视所有其他存活玩家；此时可被任何武器击杀；
 *       每亲手击杀 2 名玩家获得 1 层护盾（最多 3 层），需先击杀除吸血鬼猎人外的所有人，期间无视猎人伤害、也无法伤害猎人。</li>
 *   <li>决战：场上仅剩伯爵与猎人时，双方互相透视，猎人获得无耐久、无冷却的「雷忍的刀」与 3 层护盾；伯爵只保留击杀获得的护盾；击杀猎人即胜利。</li>
 *   <li>变身：按 Y 在「吸食 / 狼 / 蝙蝠 / 蜘蛛」间切换，按 G 使用；每次变身 1 分钟、冷却 90 秒，
 *       变身期间无法说话。</li>
 * </ul>
 */
public class CrimsonCountRoleData extends SimpleRoleData {

    /** 毒针命中伯爵时的专属死因（血月前只有它能结束伯爵，也用于毒针命中时的即时结算）。 */
    public static final ResourceLocation POISON_NEEDLE_KILL = ResourceLocation.fromNamespaceAndPath(CrimsonCount.MOD_ID, "poison_needle_kill");
    /** 吸食致死（同一玩家被吸超过 4 次）。 */
    public static final ResourceLocation BLOOD_DRAIN_KILL = ResourceLocation.fromNamespaceAndPath(CrimsonCount.MOD_ID, "blood_drain");

    public enum Form {
        ABSORB, WOLF, BAT, SPIDER;

        public Form next() {
            return values()[(ordinal() + 1) % values().length];
        }
    }

    /** 吸食半径（格）。 */
    public static final int ABSORB_RADIUS = 5;
    /** 被吸者失明时长（2 秒）。 */
    public static final int ABSORB_BLIND_TICKS = 40;
    /** 普通吸食冷却（20 秒）。 */
    public static final int ABSORB_COOLDOWN_TICKS = 20 * 20;
    /** 对同一玩家重复吸食的冷却（30 秒）。 */
    public static final int ABSORB_REPEAT_COOLDOWN_TICKS = 30 * 20;
    /** 同一玩家被吸超过该次数直接死亡（第 5 次）。 */
    public static final int ABSORB_DEATH_THRESHOLD = 4;
    /** 变身持续时长（1 分钟）。 */
    public static final int TRANSFORM_DURATION_TICKS = 60 * 20;
    /** 变身冷却（90 秒）。 */
    public static final int TRANSFORM_COOLDOWN_TICKS = 90 * 20;
    /** 变身期间左键技能冷却（20 秒）。 */
    public static final int FORM_ABILITY_COOLDOWN_TICKS = 20 * 20;
    /** 缺血清算窗口：安全时间结束后 60 秒内没有吸食就死亡。 */
    public static final int BLOOD_LOSS_WINDOW_TICKS = 60 * 20;
    /** 安全时间（默认 30 秒）：缺血清算从这里开始。 */
    public static final int SAFE_TIME_TICKS = 30 * 20;
    /** 血月时刻的死亡时限（90 秒内没杀完所有人就死）。 */
    public static final int BLOOD_MOON_DEATH_TICKS = 90 * 20;
    /** 每击杀多少名玩家获得 1 层血月护盾。 */
    public static final int BLOOD_MOON_KILLS_PER_SHIELD = 2;
    /** 血月期间最多保留的击杀护盾层数。 */
    public static final int MAX_BLOOD_MOON_SHIELDS = 3;

    /** 缺血致死的死因。 */
    public static final ResourceLocation BLOOD_LOSS_DEATH = ResourceLocation.fromNamespaceAndPath(CrimsonCount.MOD_ID,
            "blood_loss");
    /** 血月超时致死的死因。 */
    public static final ResourceLocation BLOOD_MOON_TIMEOUT = ResourceLocation.fromNamespaceAndPath(CrimsonCount.MOD_ID,
            "blood_moon_timeout");

    public Form selectedForm = Form.ABSORB;
    /** 累计吸食次数（用于血月进度条）。 */
    public int absorbCount = 0;
    /** 触发血月所需的吸食次数（在场人数的一半）。 */
    public int bloodMoonThreshold = 6;
    public boolean bloodMoon = false;
    public boolean finalDuel = false;
    /** 血月期间伯爵亲手击杀的数量（每 2 个获得 1 层护盾，最多 3 层）。 */
    public int bloodMoonKills = 0;

    private long nextAbsorbAt = 0;
    private final Map<UUID, Integer> playerAbsorbs = new HashMap<>();
    private final Map<UUID, Long> playerLastAbsorb = new HashMap<>();

    /** 冷却剩余 tick（同步给 HUD 显示）。 */
    public int absorbCooldownRemaining = 0;
    public int transformCooldownRemaining = 0;
    public int formAbilityCooldownRemaining = 0;
    private int cooldownSyncCounter = 0;

    /** 上次吸食时间（-1 = 尚未开始计时）。 */
    private long lastAbsorbAt = -1;
    /** 缺血清算剩余 tick（同步给左下角 HUD）。 */
    public int bloodLossRemaining = 0;
    /** 血月死亡时限（now() 超过即死亡；0 = 无）。 */
    private long bloodMoonDeathAt = 0;

    /** 是否正被阳光灼烧（用于「不致命」伤害过滤）。 */
    public boolean sunBurning = false;

    private boolean transformed = false;
    private long transformEndAt = 0;
    private long nextTransformAt = 0;
    private long nextFormAbilityAt = 0;
    /** 当前生效的变身形态（用于左键技能）。 */
    private Form activeForm = Form.ABSORB;

    public CrimsonCountRoleData(RoleDataContext context) {
        super(context);
    }

    @Override
    public boolean shouldSyncWith(ServerPlayer target) {
        return target == player;
    }

    // ===================== 每 tick =====================

    @Override
    public void serverTick() {
        if (!(player instanceof ServerPlayer sp)) {
            return;
        }
        SREGameWorldComponent game = SREGameWorldComponent.KEY.get(player.level());
        if (!game.isRole(player, CrimsonCount.CRIMSON_COUNT)) {
            if (transformed) {
                endTransform(false);
            }
            return;
        }
        if (!game.isRunning() || !GameUtils.isPlayerAliveAndSurvival(player)) {
            if (transformed) {
                endTransform(false);
            }
            return;
        }

        int totalPlayers = Math.max(1, game.getPlayerCount());
        bloodMoonThreshold = Math.max(1, (totalPlayers + 1) / 2);

        // 变身到期自动解除
        if (transformed && now() >= transformEndAt) {
            endTransform(true);
        }

        // 蝙蝠形态：不能跳跃的图不能飞；飞行高度不超过最高存活玩家的两倍身高
        if (transformed && activeForm == Form.BAT) {
            // 禁跳图也要能飞：确保飞行能力开启（禁跳图只锁跳跃键，飞行由客户端 travel 接管）
            if (!sp.getAbilities().mayfly) {
                sp.getAbilities().mayfly = true;
                sp.getAbilities().flying = true;
                sp.onUpdateAbilities();
            }
            double maxY = 0.0D;
            for (ServerPlayer p : sp.serverLevel().players()) {
                if (GameUtils.isPlayerAliveAndSurvival(p)) {
                    maxY = Math.max(maxY, p.getY());
                }
            }
            double cap = maxY + 3.6D;
            if (sp.getY() > cap) {
                sp.teleportTo(sp.serverLevel(), sp.getX(), cap, sp.getZ(), sp.getYRot(), sp.getXRot());
            }
        }

        // 白天晴天时碰到阳光会燃烧（不致命；血月时刻不受影响）
        sunBurning = !bloodMoon && sp.level().isDay() && !sp.level().isRaining() && !hasSunlightCover(sp);
        if (sunBurning && now() % 20 == 0) {
            sp.setRemainingFireTicks(Math.max(sp.getRemainingFireTicks(), 30));
        }

        // 缺血清算：安全时间结束后 60 秒内没吸食就死（血月期间不需要吸血）
        if (!bloodMoon) {
            if (lastAbsorbAt < 0 && now() >= SAFE_TIME_TICKS) {
                lastAbsorbAt = SAFE_TIME_TICKS;
            }
            if (lastAbsorbAt >= 0) {
                // 每吸食一人，缺血窗口 +15 秒（吸 1 人 -> 75s，吸 2 人 -> 90s ...）
                long window = BLOOD_LOSS_WINDOW_TICKS + 15L * 20L * absorbCount;
                bloodLossRemaining = (int) Math.max(0, lastAbsorbAt + window - now());
                if (now() - lastAbsorbAt >= window) {
                    GameUtils.forceKillPlayer(sp, true, null, BLOOD_LOSS_DEATH);
                    return;
                }
            }
        } else {
            bloodLossRemaining = 0;
            // 血月死亡时限：90 秒内没杀完所有人就死
            if (bloodMoonDeathAt > 0 && now() >= bloodMoonDeathAt) {
                bloodMoonDeathAt = 0;
                GameUtils.forceKillPlayer(sp, true, null, BLOOD_MOON_TIMEOUT);
                return;
            }
        }

        // 冷却剩余（同步给 HUD，冷却期间每秒同步一次）
        absorbCooldownRemaining = (int) Math.max(0, nextAbsorbAt - now());
        transformCooldownRemaining = (int) Math.max(0, nextTransformAt - now());
        formAbilityCooldownRemaining = (int) Math.max(0, nextFormAbilityAt - now());
        if (absorbCooldownRemaining > 0 || transformCooldownRemaining > 0 || formAbilityCooldownRemaining > 0
                || bloodLossRemaining > 0) {
            cooldownSyncCounter++;
            if (cooldownSyncCounter % 20 == 0) {
                sync();
            }
        }

        if (bloodMoon) {
            applyBloodMoonAura();
            checkFinalDuel(game);
            checkWinCondition(game);
        }
    }

    /** 头顶是否有遮挡（任意非空气方块都算，含透明方块；屏障不算）。 */
    private boolean hasSunlightCover(ServerPlayer sp) {
        net.minecraft.core.BlockPos.MutableBlockPos pos = net.minecraft.core.BlockPos
                .containing(sp.getX(), sp.getEyeY(), sp.getZ()).above().mutable();
        net.minecraft.world.level.Level level = sp.level();
        for (; pos.getY() < level.getMaxBuildHeight(); pos.move(0, 1, 0)) {
            var state = level.getBlockState(pos);
            if (!state.isAir() && !state.is(net.minecraft.world.level.block.Blocks.BARRIER)) {
                return true;
            }
        }
        return false;
    }

    private long now() {
        return GameUtils.getTicksFromGameStart(player.level());
    }

    // ===================== 切换 / 使用（Y / G） =====================

    /** Y 键：切换形态。 */
    public void cycleForm() {
        if (!(player instanceof ServerPlayer sp)) {
            return;
        }
        if (bloodMoon) {
            sp.displayClientMessage(Component.translatable("message.noellesroles.crimson_count.no_skill_in_blood_moon")
                    .withStyle(ChatFormatting.RED), true);
            return;
        }
        if (transformed) {
            return;
        }
        selectedForm = selectedForm.next();
        sp.displayClientMessage(Component.translatable("message.noellesroles.crimson_count.switch_form",
                Component.translatable("hud.noellesroles.crimson_count.form." + selectedForm.name().toLowerCase()))
                .withStyle(ChatFormatting.DARK_RED), true);
        sync();
    }

    /** G 键：使用当前形态。 */
    public boolean useAbility() {
        if (!(player instanceof ServerPlayer sp)) {
            return false;
        }
        if (bloodMoon) {
            sp.displayClientMessage(Component.translatable("message.noellesroles.crimson_count.no_skill_in_blood_moon")
                    .withStyle(ChatFormatting.RED), true);
            return false;
        }
        // 变身后再按一次 G：变回人形（进入冷却）
        if (transformed) {
            endTransform(true);
            return true;
        }
        SREGameWorldComponent game = SREGameWorldComponent.KEY.get(player.level());
        if (!game.isRunning() || !GameUtils.isPlayerAliveAndSurvival(player)) {
            return false;
        }
        if (selectedForm == Form.ABSORB) {
            return absorb(sp, game);
        }
        return startTransform(sp, selectedForm);
    }

    // ===================== 吸食 =====================

    private boolean absorb(ServerPlayer sp, SREGameWorldComponent game) {
        if (now() < nextAbsorbAt) {
            sp.displayClientMessage(Component.translatable("message.noellesroles.crimson_count.absorb_cooldown")
                    .withStyle(ChatFormatting.RED), true);
            return false;
        }
        ServerPlayer target = findAbsorbTarget(sp);
        if (target == null) {
            sp.displayClientMessage(Component.translatable("message.noellesroles.crimson_count.no_target")
                    .withStyle(ChatFormatting.RED), true);
            return false;
        }
        long t = now();
        Long last = playerLastAbsorb.get(target.getUUID());
        if (last != null && t < last + ABSORB_REPEAT_COOLDOWN_TICKS) {
            sp.displayClientMessage(Component.translatable("message.noellesroles.crimson_count.repeat_cooldown")
                    .withStyle(ChatFormatting.RED), true);
            return false;
        }

        // 被吸者：失明 2 秒 + 提示
        target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, ABSORB_BLIND_TICKS, 0, false, false, true));
        target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, ABSORB_BLIND_TICKS, 0, false, false, true));
        target.displayClientMessage(Component.translatable("message.noellesroles.crimson_count.blood_drain")
                .withStyle(ChatFormatting.DARK_RED), true);

        int drained = playerAbsorbs.merge(target.getUUID(), 1, Integer::sum);
        applyDrainDebuffs(target, drained);

        if (drained > ABSORB_DEATH_THRESHOLD) {
            GameUtils.forceKillPlayer(target, true, sp, BLOOD_DRAIN_KILL);
        }

        playerLastAbsorb.put(target.getUUID(), t);
        nextAbsorbAt = t + ABSORB_COOLDOWN_TICKS;
        lastAbsorbAt = t;
        absorbCount++;
        if (sp.level() instanceof ServerLevel level) {
            level.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.WITCH_DRINK, SoundSource.PLAYERS, 1.0F,
                    0.8F);
        }
        sp.displayClientMessage(Component.translatable("message.noellesroles.crimson_count.absorb_progress",
                String.valueOf(absorbCount), String.valueOf(bloodMoonThreshold)).withStyle(ChatFormatting.RED), true);
        sync();

        if (!bloodMoon && absorbCount >= bloodMoonThreshold) {
            triggerBloodMoon(sp);
        }
        return true;
    }

    /** 失明之后的缓慢/虚弱，层数随被吸次数增加。 */
    private void applyDrainDebuffs(Player target, int drained) {
        int amp = Math.min(3, Math.max(0, drained - 1));
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 60, amp, false, false, true));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20 * 60, amp, false, false, true));
    }

    @Nullable
    private ServerPlayer findAbsorbTarget(ServerPlayer self) {
        ServerPlayer best = null;
        double bestSq = (double) ABSORB_RADIUS * ABSORB_RADIUS;
        for (ServerPlayer p : self.serverLevel().players()) {
            if (p == self || !GameUtils.isPlayerAliveAndSurvival(p)) {
                continue;
            }
            double d = p.distanceToSqr(self);
            if (d <= bestSq) {
                bestSq = d;
                best = p;
            }
        }
        return best;
    }

    // ===================== 血月 =====================

    private void triggerBloodMoon(ServerPlayer sp) {
        bloodMoon = true;
        bloodMoonDeathAt = now() + BLOOD_MOON_DEATH_TICKS;
        // 血月只能刀人：结束当前变身，不能再用形态技能
        if (transformed) {
            endTransform(false);
        }
        // 全局通报（类似亡命徒的标题 + 副标题）
        if (sp.level() instanceof ServerLevel level) {
            for (ServerPlayer p : level.players()) {
                SRENetworkMessageUtils.sendTitleTime(p, 10, 80, 20);
                SRENetworkMessageUtils.sendTitle(p, Component
                        .translatable("title.noellesroles.crimson_count.blood_moon").withStyle(ChatFormatting.DARK_RED));
                SRENetworkMessageUtils.sendSubtitle(p, Component
                        .translatable("title.noellesroles.crimson_count.blood_moon.subtitle")
                        .withStyle(ChatFormatting.RED));
            }
            // 通知所有玩家进入血月时刻：红色滤镜 + 红色雾
            CrimsonCount.sendBloodMoonState(level, true);
            level.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 1.0F,
                    0.6F);
        }
        // 血月开局清空护盾；此后每击杀 2 人获得 1 层（最多 3 层）
        bloodMoonKills = 0;
        SREArmorPlayerComponent.KEY.get(sp).setArmor(0, true);
        // 一把无冷却、永久耐久的刀
        if (!hasUnbreakableKnife(sp)) {
            SpawnItems.giveUnbreakableKnife(sp);
        }
        applyBloodMoonAura();
        sync();
    }

    private boolean hasUnbreakableKnife(ServerPlayer sp) {
        for (ItemStack stack : sp.getInventory().items) {
            if (stack.is(TMMItems.KNIFE)) {
                return true;
            }
        }
        return false;
    }

    /** 血月常驻效果：速度 II、全场玩家可见（伯爵发光）等；伯爵本人的全场透视由客户端本能事件处理。 */
    private void applyBloodMoonAura() {
        if (!(player instanceof ServerPlayer sp)) {
            return;
        }
        sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 1, false, false, false));
        // 血月夜晚看清周围
        sp.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 40, 0, false, false, false));
        // 与亡命徒发光效果一致：伯爵自身发光，全场玩家都能看到伯爵的轮廓
        sp.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0, false, false, false));
        // 血月刀：无冷却
        if (sp.getCooldowns().isOnCooldown(TMMItems.KNIFE)) {
            sp.getCooldowns().removeCooldown(TMMItems.KNIFE);
        }
        // 终极决战中，猎人的刀也无冷却
        if (finalDuel) {
            SREGameWorldComponent game = SREGameWorldComponent.KEY.get(sp.level());
            for (ServerPlayer p : sp.serverLevel().players()) {
                if (p != sp && GameUtils.isPlayerAliveAndSurvival(p)
                        && game.isRole(p, CrimsonCount.VAMPIRE_HUNTER)
                        && p.getCooldowns().isOnCooldown(TMMItems.KNIFE)) {
                    p.getCooldowns().removeCooldown(TMMItems.KNIFE);
                }
            }
        }
    }

    /** 伯爵在血月期间击杀一名玩家：每累计 2 个击杀获得 1 层护盾，最多 3 层。 */
    public void recordBloodMoonKill() {
        if (!bloodMoon) {
            return;
        }
        bloodMoonKills++;
        if (bloodMoonKills % BLOOD_MOON_KILLS_PER_SHIELD == 0) {
            SREArmorPlayerComponent armor = SREArmorPlayerComponent.KEY.get(player);
            if (armor != null && armor.getArmor() < MAX_BLOOD_MOON_SHIELDS) {
                armor.addArmor(1);
            }
        }
        sync();
    }

    private void checkFinalDuel(SREGameWorldComponent game) {
        if (finalDuel || !bloodMoon || !(player instanceof ServerPlayer sp)) {
            return;
        }
        ServerPlayer hunter = null;
        int others = 0;
        for (ServerPlayer p : sp.serverLevel().players()) {
            if (!GameUtils.isPlayerAliveAndSurvival(p)) {
                continue;
            }
            if (game.isRole(p, CrimsonCount.VAMPIRE_HUNTER)) {
                hunter = p;
            } else if (p != sp) {
                others++;
            }
        }
        if (others == 0 && hunter != null) {
            finalDuel = true;
            // 双方互相透视
            hunter.addEffect(new MobEffectInstance(MobEffects.GLOWING, Integer.MAX_VALUE, 0, false, false, false));
            sp.addEffect(new MobEffectInstance(MobEffects.GLOWING, Integer.MAX_VALUE, 0, false, false, false));
            // 猎人：无耐久、无冷却的长刀 + 3 层护盾；伯爵只保留自己击杀获得的护盾
            SREArmorPlayerComponent.KEY.get(hunter).setArmor(3);
            // 4.4.0 没有武士刀，用本体刀（刀系）代替「雷忍的刀」
            ItemStack blade = TMMItems.KNIFE.getDefaultInstance();
            blade.set(net.minecraft.core.component.DataComponents.ITEM_NAME,
                    Component.translatable("item.noellesroles.raiden_blade"));
            blade.set(net.minecraft.core.component.DataComponents.UNBREAKABLE,
                    new net.minecraft.world.item.component.Unbreakable(false));
            hunter.getInventory().add(blade);
            hunter.displayClientMessage(Component.translatable("message.noellesroles.vampire_hunter.final_duel")
                    .withStyle(ChatFormatting.DARK_RED), true);
            sp.displayClientMessage(Component.translatable("message.noellesroles.crimson_count.final_duel")
                    .withStyle(ChatFormatting.DARK_RED), true);
            sync();
        }
    }

    private void checkWinCondition(SREGameWorldComponent game) {
        if (!(player instanceof ServerPlayer sp) || !GameUtils.isPlayerAliveAndSurvival(sp)) {
            return;
        }
        if (finalDuel) {
            ServerPlayer hunter = null;
            for (ServerPlayer p : sp.serverLevel().players()) {
                if (GameUtils.isPlayerAliveAndSurvival(p) && game.isRole(p, CrimsonCount.VAMPIRE_HUNTER)) {
                    hunter = p;
                }
            }
            if (hunter == null) {
                winNow(sp);
            }
            return;
        }
        // 保底：血月期间吸血鬼猎人已不在（血月前死亡或没刷出来），伯爵杀光其他所有存活玩家 → 直接胜利
        if (bloodMoon) {
            boolean hunterAlive = false;
            int others = 0;
            for (ServerPlayer p : sp.serverLevel().players()) {
                if (!GameUtils.isPlayerAliveAndSurvival(p)) {
                    continue;
                }
                if (game.isRole(p, CrimsonCount.VAMPIRE_HUNTER)) {
                    hunterAlive = true;
                } else if (p != sp) {
                    others++;
                }
            }
            if (!hunterAlive && others == 0) {
                winNow(sp);
            }
        }
    }

    private void winNow(ServerPlayer sp) {
        if (sp.level() instanceof ServerLevel level) {
            RoleUtils.customWinnerWin(level, GameUtils.WinStatus.CUSTOM, CrimsonCount.CRIMSON_COUNT_ID.getPath(),
                    OptionalInt.of(CrimsonCount.CRIMSON_COUNT.color()));
        }
    }

    // ===================== 变身 =====================

    private boolean startTransform(ServerPlayer sp, Form form) {
        if (transformed) {
            return false;
        }
        if (now() < nextTransformAt) {
            sp.displayClientMessage(Component.translatable("message.noellesroles.crimson_count.transform_cooldown")
                    .withStyle(ChatFormatting.RED), true);
            return false;
        }
        EntityType<?> type = switch (form) {
            case WOLF -> EntityType.WOLF;
            case BAT -> EntityType.BAT;
            case SPIDER -> EntityType.SPIDER;
            default -> null;
        };
        if (type == null || !EntityDisguise.disguise(sp, type, TRANSFORM_DURATION_TICKS)) {
            return false;
        }
        transformed = true;
        activeForm = form;
        transformEndAt = now() + TRANSFORM_DURATION_TICKS;
        sp.addEffect(new MobEffectInstance(ModEffects.VOICE_SILENCE, TRANSFORM_DURATION_TICKS, 0, false, false, false));
        sp.addEffect(new MobEffectInstance(ModEffects.CHAT_BAN, TRANSFORM_DURATION_TICKS, 0, false, false, false));
        if (form == Form.WOLF) {
            sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, TRANSFORM_DURATION_TICKS, 0, false, false,
                    false));
        } else if (form == Form.BAT) {
            grantFlight(sp);
        }
        sp.displayClientMessage(Component.translatable("message.noellesroles.crimson_count.transform_start",
                Component.translatable("hud.noellesroles.crimson_count.form." + form.name().toLowerCase()))
                .withStyle(ChatFormatting.DARK_RED), true);
        sync();
        return true;
    }

    /** 主动结束变身（按 G / 到期 / 职业变化）。 */
    public void endTransform(boolean cooldown) {
        if (!(player instanceof ServerPlayer sp)) {
            return;
        }
        EntityDisguise.clear(sp);
        sp.removeEffect(ModEffects.VOICE_SILENCE);
        sp.removeEffect(ModEffects.CHAT_BAN);
        sp.removeEffect(MobEffects.MOVEMENT_SPEED);
        GameUtils.releaseRoleFlight(sp);
        // 彻底关掉飞行，避免变回人后残留飞行 / 冒险模式能起飞
        sp.getAbilities().mayfly = false;
        sp.getAbilities().flying = false;
        sp.onUpdateAbilities();
        transformed = false;
        activeForm = Form.ABSORB;
        if (cooldown) {
            nextTransformAt = now() + TRANSFORM_COOLDOWN_TICKS;
        }
        sync();
    }

    public boolean isTransformed() {
        return transformed;
    }

    public Form getSelectedForm() {
        return selectedForm;
    }

    public Form getActiveForm() {
        return activeForm;
    }

    /**
     * 变身期间的左键技能：
     * <ul>
     *   <li>狼：向前扑击，定住被打到的玩家 2 秒；</li>
     *   <li>蝙蝠：立即隐身 2 秒；</li>
     *   <li>蜘蛛：吐出蛛丝禁锢被打到的玩家 3 秒。</li>
     * </ul>
     */
    public void onLeftClick(net.minecraft.world.entity.Entity victim) {
        if (bloodMoon || !transformed || !(player instanceof ServerPlayer sp)) {
            return;
        }
        if (now() < nextFormAbilityAt) {
            sp.displayClientMessage(Component.translatable("message.noellesroles.crimson_count.ability_cooldown")
                    .withStyle(ChatFormatting.RED), true);
            return;
        }
        nextFormAbilityAt = now() + FORM_ABILITY_COOLDOWN_TICKS;
        switch (activeForm) {
            case WOLF -> {
                pounce(sp);
                if (victim instanceof Player target && target != sp && GameUtils.isPlayerAliveAndSurvival(target)) {
                    target.addEffect(new MobEffectInstance(ModEffects.MOVE_BANED, 40, 0, false, false, true));
                    target.addEffect(new MobEffectInstance(ModEffects.USED_BANED, 40, 0, false, false, true));
                }
            }
            case BAT -> sp.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 40, 0, false, false, false));
            case SPIDER -> {
                if (victim instanceof Player target && target != sp && GameUtils.isPlayerAliveAndSurvival(target)) {
                    target.addEffect(new MobEffectInstance(ModEffects.MOVE_BANED, 60, 0, false, false, true));
                    target.addEffect(new MobEffectInstance(ModEffects.USED_BANED, 60, 0, false, false, true));
                    target.addEffect(new MobEffectInstance(ModEffects.SKILL_BANED, 60, 0, false, false, true));
                }
            }
            default -> {
            }
        }
    }

    /** 狼形态扑击：向视线方向冲刺。 */
    private void pounce(ServerPlayer sp) {
        Vec3 look = sp.getViewVector(1.0F);
        Vec3 dash = new Vec3(look.x, 0, look.z).normalize().scale(1.6D);
        sp.setDeltaMovement(dash.x, sp.getDeltaMovement().y, dash.z);
        sp.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(sp.getId(), dash));
    }

    // ===================== 吸血鬼猎人：Q 投掷洋葱 =====================

    /** 吸血鬼猎人按 Q 扔出洋葱：命中 16 格视线内的伯爵使其失明 4 秒。 */
    public static void throwGarlic(ServerPlayer sp) {
        ServerPlayer victim = raycastPlayer(sp, 16.0);
        boolean hit = victim != null && SREGameWorldComponent.KEY.get(sp.level()).isRole(victim, CrimsonCount.CRIMSON_COUNT);
        if (hit) {
            victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0, false, false, true));
            victim.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0, false, false, true));
            sp.displayClientMessage(Component.translatable("message.noellesroles.garlic.blinded")
                    .withStyle(ChatFormatting.GOLD), true);
        } else {
            sp.displayClientMessage(Component.translatable("message.noellesroles.garlic.missed")
                    .withStyle(ChatFormatting.GRAY), true);
        }
        playThrowSound(sp, 0.8F);
    }

    private static void playThrowSound(ServerPlayer sp, float pitch) {
        if (sp.level() instanceof ServerLevel level) {
            level.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS,
                    1.0F, pitch);
        }
    }

    /** 沿视线做一次射线：返回命中且最近的存活玩家（被方块遮挡则打不到）。 */
    @Nullable
    private static ServerPlayer raycastPlayer(ServerPlayer sp, double range) {
        Vec3 eye = sp.getEyePosition(1.0F);
        Vec3 end = eye.add(sp.getViewVector(1.0F).scale(range));
        double maxDist = range;
        var blockHit = sp.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, sp));
        if (blockHit.getType() == HitResult.Type.BLOCK) {
            maxDist = eye.distanceTo(blockHit.getLocation());
        }
        ServerPlayer best = null;
        double bestDist = maxDist;
        for (ServerPlayer p : sp.serverLevel().players()) {
            if (p == sp || !GameUtils.isPlayerAliveAndSurvival(p)) {
                continue;
            }
            var clip = p.getBoundingBox().inflate(0.3).clip(eye, end);
            if (clip.isEmpty()) {
                continue;
            }
            double d = eye.distanceTo(clip.get());
            if (d <= maxDist && d < bestDist) {
                bestDist = d;
                best = p;
            }
        }
        return best;
    }

    private void grantFlight(ServerPlayer sp) {
        var abilities = sp.getAbilities();
        abilities.mayfly = true;
        abilities.flying = true;
        abilities.setFlyingSpeed(0.018F);
        sp.onUpdateAbilities();
    }

    // ===================== 血月阵亡追踪与复活 =====================

    /** 血月期间阵亡的玩家（伯爵若在血月死去，这些人都将复活）。 */
    private final Set<UUID> bloodMoonDeaths = new HashSet<>();

    /** 记录一名血月期间阵亡的玩家（由统一死亡事件调用）。 */
    public void recordBloodMoonDeath(UUID uuid) {
        if (bloodMoon) {
            bloodMoonDeaths.add(uuid);
        }
    }

    /**
     * 伯爵在血月时刻阵亡时调用：让所有血月期间阵亡的玩家复活。
     */
    public void reviveBloodMoonDeaths(ServerPlayer vampire) {
        if (!(vampire.level() instanceof ServerLevel level)) {
            return;
        }
        for (UUID id : bloodMoonDeaths) {
            ServerPlayer dead = level.getServer().getPlayerList().getPlayer(id);
            if (dead != null && !GameUtils.isPlayerAliveAndSurvival(dead)) {
                GameUtils.revivePlayerToItsRoom(dead);
            }
        }
        bloodMoonDeaths.clear();
    }

    /** 结束血月：清理计时并通知客户端关闭红色滤镜。伯爵死亡、角色被移除时调用。 */
    public void endBloodMoon() {
        if (!bloodMoon) {
            return;
        }
        bloodMoon = false;
        bloodMoonDeathAt = 0;
        finalDuel = false;
        if (player.level() instanceof ServerLevel level) {
            CrimsonCount.sendBloodMoonState(level, false);
        }
    }

    /** 统一死亡事件：把血月期间的阵亡登记到当前伯爵的 data 上。只注册一次。 */
    public static void registerEvents() {
        io.wifi.starrailexpress.event.OnPlayerDeathWithKiller.EVENT.register((victim, killer, reason) -> {
            if (!(victim.level() instanceof ServerLevel level)) {
                return;
            }
            for (ServerPlayer p : level.players()) {
                CrimsonCountRoleData data = io.wifi.starrailexpress.api.data.RoleData
                        .getNullable(CrimsonCountRoleData.class, p);
                if (data != null && data.bloodMoon && p != victim) {
                    data.recordBloodMoonDeath(victim.getUUID());
                    if (killer != null && p.getUUID().equals(killer.getUUID())) {
                        data.recordBloodMoonKill();
                    }
                }
            }
        });
    }

    // ===================== 同步 =====================

    @Override
    public void writeToSyncNbt(@NotNull CompoundTag tag, HolderLookup.Provider provider) {
        tag.putString("form", selectedForm.name());
        tag.putInt("absorbCount", absorbCount);
        tag.putInt("threshold", bloodMoonThreshold);
        tag.putBoolean("bloodMoon", bloodMoon);
        tag.putBoolean("finalDuel", finalDuel);
        tag.putInt("bloodMoonKills", bloodMoonKills);
        tag.putBoolean("transformed", transformed);
        tag.putString("activeForm", activeForm.name());
        tag.putInt("absorbCd", absorbCooldownRemaining);
        tag.putInt("transformCd", transformCooldownRemaining);
        tag.putInt("abilityCd", formAbilityCooldownRemaining);
        tag.putInt("bloodLoss", bloodLossRemaining);
    }

    @Override
    public void readFromSyncNbt(@NotNull CompoundTag tag, HolderLookup.Provider provider) {
        try {
            selectedForm = Form.valueOf(tag.getString("form"));
        } catch (Exception ignored) {
            selectedForm = Form.ABSORB;
        }
        absorbCount = tag.getInt("absorbCount");
        bloodMoonThreshold = tag.getInt("threshold");
        bloodMoon = tag.getBoolean("bloodMoon");
        finalDuel = tag.getBoolean("finalDuel");
        bloodMoonKills = tag.getInt("bloodMoonKills");
        transformed = tag.getBoolean("transformed");
        try {
            activeForm = Form.valueOf(tag.getString("activeForm"));
        } catch (Exception ignored) {
            activeForm = Form.ABSORB;
        }
        absorbCooldownRemaining = tag.getInt("absorbCd");
        transformCooldownRemaining = tag.getInt("transformCd");
        formAbilityCooldownRemaining = tag.getInt("abilityCd");
        bloodLossRemaining = tag.getInt("bloodLoss");
    }

    @Override
    public void clear() {
        // 角色被移除/对局重置时也结束血月，避免红色滤镜残留
        endBloodMoon();
        if (transformed && player instanceof ServerPlayer sp) {
            EntityDisguise.clear(sp);
            sp.removeEffect(ModEffects.VOICE_SILENCE);
            sp.removeEffect(ModEffects.CHAT_BAN);
            GameUtils.releaseRoleFlight(sp);
            sp.getAbilities().mayfly = false;
            sp.getAbilities().flying = false;
            sp.onUpdateAbilities();
        }
    }

    /** 小工具：给伯爵发一把无耐久标记的刀（不会被耐久系统破坏）。 */
    private static final class SpawnItems {
        static void giveUnbreakableKnife(ServerPlayer sp) {
            ItemStack knife = TMMItems.KNIFE.getDefaultInstance();
            knife.set(net.minecraft.core.component.DataComponents.UNBREAKABLE,
                    new net.minecraft.world.item.component.Unbreakable(false));
            sp.getInventory().add(knife);
        }
    }
}
