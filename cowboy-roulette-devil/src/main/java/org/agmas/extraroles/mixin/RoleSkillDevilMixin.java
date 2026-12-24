package org.agmas.extraroles.mixin;

import io.wifi.starrailexpress.api.RoleSkill;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import org.agmas.extraroles.roulette.RouletteDevilRole;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 统一技能入口不允许把轮盘恶魔当作目标；释放阶段(toggle 关闭)不受影响。 */
@Mixin(RoleSkill.class)
public abstract class RoleSkillDevilMixin {
    @Inject(method = "beginUse(Lnet/minecraft/server/level/ServerPlayer;Ljava/util/UUID;"
            + "ILio/wifi/starrailexpress/api/RoleSkill$Phase;ZZ)Z", at = @At("HEAD"), cancellable = true)
    private static void extra$rejectDevilTarget(ServerPlayer player, UUID target, int requestedSlot,
            RoleSkill.Phase phase, boolean shifted, boolean ignoreEffect,
            CallbackInfoReturnable<Boolean> cir) {
        if (target == null || phase == RoleSkill.Phase.RELEASE || player.getServer() == null) {
            return;
        }
        ServerPlayer candidate = player.getServer().getPlayerList().getPlayer(target);
        if (candidate != null && !RouletteDevilRole.canTarget(candidate)) {
            cir.setReturnValue(false);
        }
    }
}
