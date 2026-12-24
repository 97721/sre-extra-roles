package org.agmas.extraroles;

import net.minecraft.world.entity.player.Player;
import org.agmas.noellesroles.utils.ReplayEventLog;

/**
 * 兼容本体 4.5.0 的回放事件记录辅助方法。
 *
 * <p>4.5.0 的 {@link ReplayEventLog} 只有 {@code record} / {@code player} / {@code name}，
 * 没有更高版本里按玩家自动取显示名的 {@code recordPlayers}。</p>
 */
public final class ExtraRolesReplay {

    private ExtraRolesReplay() {
    }

    public static void recordPlayers(String key, Player... players) {
        Object[] args = new Object[players.length];
        for (int i = 0; i < players.length; i++) {
            Player player = players[i];
            try {
                args[i] = ReplayEventLog.player(player);
            } catch (Throwable ignored) {
                args[i] = ReplayEventLog.name(player);
            }
        }
        ReplayEventLog.record(key, args);
    }
}
