package org.agmas.extraroles.mixin;

import java.util.List;
import net.exmo.sre.meeting.MeetingManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.agmas.extraroles.cowboy.CowboyDuelManager;
import org.agmas.extraroles.roulette.RouletteDevilSessions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 本体 4.5.0 没有 MeetingParticipantEvent。
 *
 * <p>牛仔：会议准备参会名单前先把决斗双方送回主地图；延迟处决中的败者不参会。
 * 轮盘恶魔：赌局进行中的双方留在黑室，不参会、不被传送，也不投票。</p>
 */
@Mixin(MeetingManager.class)
public abstract class MeetingManagerMixin {
    @Redirect(method = "startMeeting(Lnet/minecraft/server/level/ServerLevel;"
            + "Lnet/minecraft/server/level/ServerPlayer;Ljava/lang/String;Z)Z",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/server/players/PlayerList;getPlayers()Ljava/util/List;",
                    ordinal = 0))
    private static List<ServerPlayer> extra$prepareParticipants(PlayerList playerList) {
        CowboyDuelManager.onMeetingParticipantsRequested();
        return playerList.getPlayers().stream()
                .filter(player -> !RouletteDevilSessions.inDuel(player.getUUID()))
                .filter(player -> !CowboyDuelManager.isPendingLoser(player))
                .toList();
    }
}
