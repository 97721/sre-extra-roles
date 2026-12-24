package org.agmas.extraroles.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.agmas.extraroles.roulette.RouletteDevilRole;
import org.agmas.extraroles.roulette.RouletteDevilSessions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pro.fazeclan.river.stupid_express.modifier.refugee.cca.RefugeeComponent;

/**
 * 亡命徒时刻与轮盘恶魔的交互：
 * 保存回溯快照前先关闭正在进行的赌局（避免把黑室位置和临时背包写进快照）；
 * 亡命徒复活触发后立即让恶魔进入暂停态，而不是等下一次角色 tick。
 */
@Mixin(RefugeeComponent.class)
public abstract class RefugeeDevilMixin {
    @Shadow
    private Level level;

    @Inject(method = "SavePlayersStats", at = @At("HEAD"))
    private void extra$cancelRouletteSessions(CallbackInfo ci) {
        if (level instanceof ServerLevel serverLevel && serverLevel.getServer() != null) {
            RouletteDevilSessions.cancelAllForRefugee(serverLevel.getServer());
        }
    }

    @Inject(method = "reviveLooseEnd", at = @At("RETURN"))
    private void extra$suspendDevilForRefugee(CallbackInfo ci) {
        if (level instanceof ServerLevel serverLevel) {
            for (ServerPlayer player : serverLevel.players()) {
                RouletteDevilRole.suspendForRefugee(player);
            }
        }
    }
}
