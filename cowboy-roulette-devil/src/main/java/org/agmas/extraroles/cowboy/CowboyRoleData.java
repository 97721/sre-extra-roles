package org.agmas.extraroles.cowboy;

import io.wifi.starrailexpress.api.data.RoleData;
import io.wifi.starrailexpress.api.data.RoleDataContext;
import io.wifi.starrailexpress.api.impl.SimpleRoleData;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * 西部牛仔的职业数据。
 *
 * <p>原来的版本使用独立 CCA 组件保存决斗冷却、雪茄冷却和当前对手；
 * 迁移时改用本体的 {@link org.agmas.noellesroles.role.ModRoles#setRoleData}
 * 角色数据 API，客户端只能同步到玩家本人。</p>
 */
public final class CowboyRoleData extends SimpleRoleData {

    /** 决斗冷却剩余 tick；> 0 期间不能再发起决斗。 */
    public int duelCooldownTicks = 0;

    /** 抽雪茄冷却剩余 tick；> 0 期间不能再抽。 */
    public int cigarCooldownTicks = 0;

    /** 抽雪茄的冷却时长（tick）：30 秒。 */
    public static final int CIGAR_COOLDOWN_TICKS = 20 * 30;

    /** 每秒同步一次冷却，让界面上的秒数能逐秒跳动（每 tick 同步太费包）。 */
    private static final int SYNC_EVERY_TICKS = 20;

    private UUID opponent;

    public CowboyRoleData(RoleDataContext context) {
        super(context);
    }

    @Nullable
    public static CowboyRoleData get(@Nullable Player player) {
        return player == null ? null : RoleData.getNullable(CowboyRoleData.class, player);
    }

    public void setOpponent(@Nullable UUID opponent) {
        this.opponent = opponent;
        sync();
    }

    public boolean isOpponent(@Nullable UUID id) {
        return id != null && id.equals(opponent);
    }

    public boolean hasOpponent() {
        return opponent != null;
    }

    public boolean isDuelReady() {
        return duelCooldownTicks <= 0;
    }

    public void setDuelCooldown(int ticks) {
        this.duelCooldownTicks = Math.max(0, ticks);
        sync();
    }

    public boolean isCigarReady() {
        return cigarCooldownTicks <= 0;
    }

    public void startCigarCooldown() {
        this.cigarCooldownTicks = CIGAR_COOLDOWN_TICKS;
        sync();
    }

    /**
     * 每 tick 递减冷却（由 {@code CowboyDuelManager.tickAll} 驱动）。
     * 同步节奏：每秒（20 tick）同步一次，归零时立刻再同步一次。
     */
    public void tickDuelCooldown() {
        boolean duelRunning = duelCooldownTicks > 0;
        boolean cigarRunning = cigarCooldownTicks > 0;
        if (!duelRunning && !cigarRunning) {
            return;
        }
        if (duelRunning) {
            duelCooldownTicks--;
        }
        if (cigarRunning) {
            cigarCooldownTicks--;
        }

        boolean onBoundary = (duelRunning && duelCooldownTicks % SYNC_EVERY_TICKS == 0)
                || (cigarRunning && cigarCooldownTicks % SYNC_EVERY_TICKS == 0);
        boolean justEnded = (duelRunning && duelCooldownTicks == 0)
                || (cigarRunning && cigarCooldownTicks == 0);
        if (onBoundary || justEnded) {
            sync();
        }
    }

    /** 新一局开始时清空状态（由角色 onInit / OnGameStarted 调用）。 */
    public void reset() {
        opponent = null;
        duelCooldownTicks = 0;
        cigarCooldownTicks = 0;
        sync();
    }

    @Override
    public boolean shouldSyncWith(ServerPlayer target) {
        return target == player;
    }

    @Override
    public void writeToSyncNbt(@NotNull CompoundTag tag, HolderLookup.Provider lookup) {
        if (opponent != null) {
            tag.putUUID("DuelOpponent", opponent);
        }
        tag.putInt("duelCooldownTicks", duelCooldownTicks);
        tag.putInt("cigarCooldownTicks", cigarCooldownTicks);
    }

    @Override
    public void readFromSyncNbt(@NotNull CompoundTag tag, HolderLookup.Provider lookup) {
        opponent = tag.hasUUID("DuelOpponent") ? tag.getUUID("DuelOpponent") : null;
        this.duelCooldownTicks = tag.getInt("duelCooldownTicks");
        this.cigarCooldownTicks = tag.getInt("cigarCooldownTicks");
    }
}
